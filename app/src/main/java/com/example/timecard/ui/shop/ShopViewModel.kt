package com.example.timecard.ui.shop

import android.os.Build
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.timecard.data.model.Employee
import com.example.timecard.data.model.LimitedPurchaseClaim
import com.example.timecard.data.model.ShopItem
import com.example.timecard.data.repository.FileRepository
import com.example.timecard.data.repository.loadSnowballOffer
import com.example.timecard.ui.profile.ProfileViewModel
import com.example.timecard.data.model.PlayerProfile
import com.example.timecard.data.model.Alert
import com.google.gson.Gson
import com.example.timecard.domain.snowball.Snowball
import com.example.timecard.domain.snowball.SnowballIconCode
import com.example.timecard.domain.snowball.SnowballRules
import com.example.timecard.ui.snowball.RepositorySnowballStore
import java.io.File
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock


data class EmployeeRecipient(val folderName: String, val displayName: String?)

class ShopViewModel : ViewModel() {

    private fun parseName(fullName: String): String {
        val parts = fullName.split(",").map { it.trim() }
        return if (parts.size == 2) {
            "${parts[1]} ${parts[0]}"
        } else {
            fullName
        }
    }

    var items by mutableStateOf<List<ShopItem>>(emptyList())
        private set

    /** Special items the current user hasn't seen yet — drives the timesheet banner. */
    var newSpecialItems by mutableStateOf<List<ShopItem>>(emptyList())
        private set

    /** Image bytes for items that have an imageFile set: itemId → PNG/JPG bytes. */
    var itemImages by mutableStateOf<Map<String, ByteArray>>(emptyMap())
        private set

    /** Accent key being previewed (null = no active preview). Drives live theme override. */
    var previewAccentKey: String? by mutableStateOf(null)
        private set

    /** Item ID whose trial is currently active. */
    var previewItemId: String? by mutableStateOf(null)
        private set

    /** Wall-clock ms when the current preview expires (for countdown UI). */
    var previewExpiresAtMs: Long? by mutableStateOf(null)
        private set

    var recipients by mutableStateOf<List<EmployeeRecipient>>(emptyList())
        private set

    /** Coworkers a snowball can be thrown at: folderName is their PIN (profiles live in PIN folders). */
    var snowballTargets by mutableStateOf<List<EmployeeRecipient>>(emptyList())
        private set

    /** Live shop availability for the timesheet shortcut, including for full-catalog admins. */
    var snowballShortcut by mutableStateOf<ShopItem?>(null)
        private set

    private var catalogRefresh = CatalogRefresh()
    private val shortcutMutex = Mutex()
    private var catalogJob: Job? = null

    suspend fun refreshSnowballShortcut(force: Boolean = true) = shortcutMutex.withLock {
        val repo = repository ?: return@withLock
        val refresh = catalogRefresh
        val stamp = withContext(Dispatchers.IO) { repo.shopCatalogStamp() }
        if (!force && !refresh.needsRead(stamp)) return@withLock
        val catalog = withContext(Dispatchers.IO) { repo.loadFullShopCatalog() }
        if (refresh !== catalogRefresh) return@withLock
        refresh.loaded(stamp.takeIf { catalog.isNotEmpty() })
        snowballShortcut = availableSnowball(catalog)
        items = items.filterNot { it.id == SnowballRules.ITEM_ID } + listOfNotNull(snowballShortcut)
    }

    /** Pending limited purchase claims: itemId → claim. */
    var pendingLimitedClaims by mutableStateOf<Map<String, LimitedPurchaseClaim>>(emptyMap())
        private set

    /** Message shown when a limited claim is approved or denied. */
    var limitedClaimResult by mutableStateOf<String?>(null)
        private set

    private var profileViewModel: ProfileViewModel? = null
    private var repository: FileRepository? = null
    private var claimPollJob: Job? = null

    val userCoins: Int
        get() = profileViewModel?.profile?.coins ?: 0

    fun initialize(repo: FileRepository?, profileVM: ProfileViewModel) {
        catalogJob?.cancel()
        catalogRefresh = CatalogRefresh()
        recipients = emptyList()
        snowballTargets = emptyList()
        itemImages = emptyMap()
        snowballShortcut = null
        this.repository = repo
        this.profileViewModel = profileVM
        loadCatalog(markSeenOnLoad = false)
    }

    /**
     * Reloads the catalog from disk (no cache) and marks all special items as seen.
     * Called when the user opens the shop modal — they are now seeing the featured items.
     */
    fun reloadAndMarkSeen() {
        loadCatalog(markSeenOnLoad = true)
    }

    /**
     * Starts a 30-second live theme preview for the given item.
     * Marks the trial as used immediately (one-time only, persisted to profile.json).
     * After 30s the preview is automatically cleared and the user's real theme restores.
     */
    fun tryTheme(itemId: String, accentKey: String) {
        profileViewModel?.markThemeTried(itemId)
        val expiresAt = System.currentTimeMillis() + 30_000L
        previewAccentKey   = accentKey
        previewItemId      = itemId
        previewExpiresAtMs = expiresAt
        viewModelScope.launch {
            delay(30_000L)
            previewAccentKey   = null
            previewItemId      = null
            previewExpiresAtMs = null
        }
    }

    private fun loadCatalog(markSeenOnLoad: Boolean) {
        val repo = repository ?: return
        val currentEmployeeId = profileViewModel?.employeeName ?: ""

        val isWinston = currentEmployeeId == "389" // Winston's PIN — full unfiltered shop catalog

        catalogJob?.cancel()
        catalogJob = viewModelScope.launch {
            val stamp = withContext(Dispatchers.IO) { repo.shopCatalogStamp() }
            val loadedItems = withContext(Dispatchers.IO) {
                if (isWinston) repo.loadFullShopCatalog() else repo.loadShopCatalog()
            }

            // Sort: special (featured) items first, then alphabetical within each group
            val currentSnowball = availableSnowball(loadedItems)
            items = loadedItems.filter { it.id != SnowballRules.ITEM_ID || currentSnowball != null }.sortedWith(
                compareByDescending<ShopItem> { it.isSpecial }
                    .thenBy { it.category }
                    .thenBy { it.title }
            )
            snowballShortcut = currentSnowball
            catalogRefresh.loaded(stamp.takeIf { loadedItems.isNotEmpty() })

            // Compute which special items the user hasn't seen yet
            val seenIds = profileViewModel?.profile?.seenSpecialItems ?: emptyList()
            newSpecialItems = items.filter { it.isSpecial && !seenIds.contains(it.id) }

            if (markSeenOnLoad) {
                val specialIds = items.filter { it.isSpecial }.map { it.id }
                if (specialIds.isNotEmpty()) {
                    profileViewModel?.markSpecialItemsSeen(specialIds)
                    newSpecialItems = emptyList()
                }
            }

            // The shortcut is available outside the shop. Artwork and note recipients
            // are only needed when a shop opens.
            snowballTargets = withContext(Dispatchers.IO) {
                try {
                    val json = repo.loadEmployeeList() ?: return@withContext emptyList()
                    val type = object : com.google.gson.reflect.TypeToken<List<Employee>>() {}.type
                    val employees: List<Employee> = Gson().fromJson(json, type) ?: emptyList()
                    snowballTargetsFrom(employees, currentEmployeeId) { parseName(it) }
                } catch (e: Exception) {
                    Log.e("ShopVM", "Couldn't load coworkers for snowballs", e)
                    emptyList()
                }
            }
            if (!markSeenOnLoad) return@launch

            // Load images for items that have an imageFile path set
            val loadedImages = withContext(Dispatchers.IO) {
                items.mapNotNull { item ->
                    val imagePath = item.imageFile ?: return@mapNotNull null
                    async {
                        try {
                            repo.loadGlobalBinaryFile(imagePath)?.let { item.id to it }
                        } catch (e: Exception) {
                            Log.e("ShopVM", "Failed to load image for ${item.id} at $imagePath", e)
                            null
                        }
                    }
                }.awaitAll().filterNotNull().toMap()
            }
            itemImages = loadedImages

            val loadedRecipients = withContext(Dispatchers.IO) {
                val list = mutableListOf<EmployeeRecipient>()
                val gson = Gson()
                try {
                    // Load valid employee folders from employees.json, filtering out excluded entries.
                    // Also resolves the current employee's own folder name (for self-exclusion below)
                    // from this SAME parsed list, rather than re-reading/re-parsing the file a second
                    // time — one file read, one parse, both derived values.
                    val employeeJson = repo.loadEmployeeList()
                    var validFolders: Set<String> = emptySet()
                    var currentEmployeeFolder = ""
                    if (employeeJson != null) {
                        try {
                            val type = object : com.google.gson.reflect.TypeToken<List<Employee>>() {}.type
                            var employees: List<Employee> = gson.fromJson(employeeJson, type)
                            employees = employees.map { it.copy(name = parseName(it.name)) }
                            validFolders = employees.filter { !it.timeclockInactive && (!it.excluded || it.id == "389") }.map { it.name }.toSet()
                            currentEmployeeFolder = employees.firstOrNull { it.id == currentEmployeeId }?.name ?: ""
                        } catch (e: Exception) {
                            // Same failure mode as before: if employees.json is unreadable/malformed,
                            // validFolders falls back to emptySet() (permissive — no folder filtering),
                            // and currentEmployeeFolder falls back to "" for consistency with that same
                            // philosophy, rather than being an independent point of failure.
                        }
                    }

                    // NOTE: this comparison intentionally stays name-based — employee folders on disk
                    // are still keyed by display name, not PIN, even though the rest of this file has
                    // moved to PIN-based (id) comparison. Whoever runs the not-yet-executed employee
                    // directory PIN-migration script needs to come back here and switch this to an
                    // id-based comparison once folders are renamed to PINs.
                    val targetFolders = repo.listEmployeeFolders().filter { folder ->
                        !folder.equals(currentEmployeeFolder, ignoreCase = true) &&
                        (validFolders.isEmpty() || validFolders.any { it.equals(folder, ignoreCase = true) })
                    }

                    val recipientsList = kotlinx.coroutines.supervisorScope {
                        targetFolders.map { folder ->
                            async {
                                val profileJson = repo.loadGenericJSON(folder, "profile.json", useCache = true)
                                var dName: String? = null
                                if (profileJson != null) {
                                    try {
                                        val prof = gson.fromJson(profileJson, PlayerProfile::class.java)
                                        dName = prof.displayName
                                    } catch (e: Exception) {}
                                }
                                EmployeeRecipient(folderName = folder, displayName = dName)
                            }
                        }.awaitAll()
                    }
                    list.addAll(recipientsList)
                } catch(e: Exception) {}
                list.sortedBy { it.displayName?.lowercase() ?: it.folderName.lowercase() }
            }
            recipients = loadedRecipients
        }
    }

    fun purchaseItem(id: String) {
        val item = items.find { it.id == id } ?: return
        profileViewModel?.processPurchase(item.id, item.title, item.price)
    }

    /**
     * Submits a limited purchase claim without deducting coins.
     * Writes a claim JSON to limited_purchases/ and sets file read-only.
     * Coins are only deducted after admin approval.
     */
    fun purchaseLimitedItem(id: String) {
        val item = items.find { it.id == id } ?: return
        val vm = profileViewModel ?: return
        val repo = repository ?: return
        if (vm.profile.coins < item.price) return
        if (vm.profile.inventory.contains(item.id)) return
        if (pendingLimitedClaims.containsKey(item.id)) return

        val claim = LimitedPurchaseClaim(
            claimId = UUID.randomUUID().toString(),
            itemId = item.id,
            itemTitle = item.title,
            price = item.price,
            employeeName = vm.employeeName,
            displayName = vm.profile.displayName,
            claimedAt = Instant.now().toString(),
            deviceId = "${Build.MANUFACTURER} ${Build.MODEL}"
        )

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val filename = "${claim.claimId}.json"
                val json = Gson().toJson(claim)
                val result = repo.saveGlobalDir("limited_purchases", filename, json)
                if (result == "SUCCESS") {
                    Log.d("ShopVM", "Limited claim written: limited_purchases/$filename")
                    withContext(Dispatchers.Main) {
                        pendingLimitedClaims = pendingLimitedClaims + (item.id to claim)
                    }
                    // Start polling if not already running
                    startClaimPolling()
                } else {
                    Log.e("ShopVM", "Failed to write limited claim: $result")
                }
            } catch (e: Exception) {
                Log.e("ShopVM", "Error writing limited purchase claim", e)
            }
        }
    }

    fun dismissLimitedClaimResult() { limitedClaimResult = null }

    /** Start polling for claim approvals/denials every 10 seconds. */
    private fun startClaimPolling() {
        if (claimPollJob?.isActive == true) return
        claimPollJob = viewModelScope.launch {
            while (pendingLimitedClaims.isNotEmpty()) {
                delay(10_000L)
                checkPendingClaims()
            }
            claimPollJob = null
        }
    }

    private suspend fun checkPendingClaims() {
        val repo = repository ?: return
        val vm = profileViewModel ?: return
        val current = pendingLimitedClaims.toMap()
        if (current.isEmpty()) return

        val filenames = current.values.map { "${it.claimId}.json" }
        val loadedFiles = withContext(Dispatchers.IO) {
            repo.loadGlobalDirFiles("limited_purchases", filenames)
        }

        for ((itemId, claim) in current) {
            // A claim only ever resolves for the employee who made it, once their profile is loaded.
            // Otherwise an approval landing while someone else is logged in charged THEM and gave
            // them the item. Other employees' claims stay pending until they're back.
            if (!claimBelongsToCurrentUser(claim, vm.employeeName, vm.loadedProfileFor)) continue
            try {
                val json = loadedFiles["${claim.claimId}.json"] ?: continue

                val updated = Gson().fromJson(json, LimitedPurchaseClaim::class.java)
                when (updated.approved) {
                    true -> {
                        // Approved! Deduct coins and add to inventory
                        val success = vm.processPurchase(claim.itemId, claim.itemTitle, claim.price)
                        pendingLimitedClaims = pendingLimitedClaims - itemId
                        if (success) {
                            limitedClaimResult = "✅ Purchase approved: ${claim.itemTitle}"
                        } else {
                            limitedClaimResult = "❌ Purchase failed (insufficient coins or item already owned): ${claim.itemTitle}"
                        }
                        Log.d("ShopVM", "Limited claim approved: ${claim.claimId}, success=$success")
                    }
                    false -> {
                        // Denied — no coins lost
                        pendingLimitedClaims = pendingLimitedClaims - itemId
                        limitedClaimResult = "❌ Purchase denied: ${claim.itemTitle}"
                        Log.d("ShopVM", "Limited claim denied: ${claim.claimId}")
                    }
                    null -> { /* Still pending, no action */ }
                }
            } catch (e: Exception) {
                Log.e("ShopVM", "Error checking claim ${claim.claimId}", e)
            }
        }
    }

    fun sendNote(recipientFolder: String, message: String, cost: Int) = deliverNote(recipientFolder, message, cost, anonymous = false)

    fun sendAnonymousNote(recipientFolder: String, message: String, cost: Int) = deliverNote(recipientFolder, message, cost, anonymous = true)

    /**
     * Writes the note first and charges only when it was delivered (it used to charge, then silently
     * keep the coins if the write failed). Coins change on the main thread, like every other profile
     * change, so this can't overwrite coins a timecard save just added.
     */
    private fun deliverNote(recipientFolder: String, message: String, cost: Int, anonymous: Boolean) {
        val vm = profileViewModel ?: return
        val repo = repository ?: return
        if (vm.loadedProfileFor != vm.employeeName || vm.profile.coins < cost) return
        val myName = vm.employeeName
        val myDisplayName = vm.profile.displayName ?: vm.employeeDisplayName
        val sender = if (anonymous) "Anonymous" else myDisplayName
        viewModelScope.launch {
            val noteId = UUID.randomUUID().toString()
            val newNote = Alert(
                id = noteId,
                message = message,
                sentAt = Instant.now().toString(),
                sentBy = sender,
                senderDisplayName = sender,
                senderFolder = myName,
                isAnonymous = anonymous
            )
            val result = try {
                withContext(Dispatchers.IO) { repo.saveInDir(recipientFolder, "notes", "$noteId.json", Gson().toJson(newNote)) }
            } catch (e: Exception) {
                Log.e("ShopVM", "Error sending note", e)
                "ERROR"
            }
            Log.d("ShopVM", "Note to $recipientFolder/notes/$noteId.json: $result")
            if (result == "SUCCESS" && vm.employeeName == myName) {
                vm.spendCoins(cost)
                limitedClaimResult = "✅ Note sent." // shown (and auto-hidden) by every shop layout
            } else {
                limitedClaimResult = "❌ Couldn't send the note. No KK was taken; try again."
            }
        }
    }

    fun snowballPrice(): Int? = snowballShortcut?.price

    /** Recheck the shop before delivery; never charge a newly changed price without confirmation. */
    fun throwSnowball(target: EmployeeRecipient, look: SnowballIconCode = SnowballIconCode.Classic, expectedPrice: Int? = snowballPrice()) {
        val vm = profileViewModel ?: return
        val repo = repository ?: return
        if (vm.loadedProfileFor != vm.employeeName) return
        val myPin = vm.employeeName
        val myName = (vm.profile.displayName ?: vm.employeeDisplayName).ifBlank { myPin }
        val targetName = target.displayName ?: target.folderName
        viewModelScope.launch {
            val offer = withContext(Dispatchers.IO) { runCatching { repo.loadSnowballOffer() }.getOrNull() }
            if (offer == null) {
                snowballShortcut = null
                limitedClaimResult = "❌ Snowballs are no longer available, or the shop couldn't be read. Check the shop and try again."
                return@launch
            }
            if (offer.price != expectedPrice) {
                snowballShortcut = snowballShortcut?.copy(price = offer.price)
                limitedClaimResult = "❌ The snowball price changed. Open the throw dialog again to confirm the new price."
                return@launch
            }
            if (vm.employeeName != myPin || vm.loadedProfileFor != myPin) return@launch
            if (!offer.canAfford(vm.profile.coins)) {
                limitedClaimResult = "❌ You need ${offer.price} KK to throw a snowball."
                return@launch
            }
            val snowball = Snowball(
                id = UUID.randomUUID().toString(),
                fromPin = myPin,
                fromName = myName,
                thrownAt = Instant.now().toString(),
                seed = kotlin.random.Random.nextLong(),
                icon = look.encode()
            )
            val ok = try {
                withContext(Dispatchers.IO) {
                    RepositorySnowballStore(repo).writeInbox(target.folderName, SnowballRules.inboxFileName(snowball.id), Gson().toJson(snowball))
                }
            } catch (e: Exception) {
                Log.e("ShopVM", "Error throwing snowball", e)
                false
            }
            if (ok && vm.employeeName == myPin) {
                if (offer.price > 0) vm.spendCoinsOnConsumable(SnowballRules.ITEM_ID, "Snowball", offer.price)
                limitedClaimResult = "✅ Snowball on its way to $targetName."
            } else {
                limitedClaimResult = "❌ Couldn't throw the snowball. Try again."
            }
        }
    }
}

internal fun availableSnowball(items: List<ShopItem>): ShopItem? =
    items.singleOrNull { it.id == SnowballRules.ITEM_ID }
        ?.takeIf { it.inShop && it.price >= 0 && (it.quantity == null || it.quantity > 0) }

/**
 * Active coworkers other than [myPin], by PIN, named by their display name (or "First Last").
 * Same people the leaderboard shows: not deactivated on the time clock, not excluded (Winston's PIN
 * is never excluded).
 */
internal fun snowballTargetsFrom(employees: List<Employee>, myPin: String, parseName: (String) -> String): List<EmployeeRecipient> =
    employees
        // Gson can leave fields null when employees.json has nulls, whatever the Kotlin types say.
        .map { Triple((it.id as String?).orEmpty(), (it.displayName as String?).orEmpty(), (it.name as String?).orEmpty()) to it }
        .filter { (f, e) -> f.first.isNotBlank() && f.first != myPin && !e.timeclockInactive && (!e.excluded || f.first == "389") }
        .distinctBy { it.first.first }
        .map { (f, _) -> EmployeeRecipient(folderName = f.first, displayName = f.second.ifBlank { parseName(f.third) }.ifBlank { f.first }) }
        .sortedBy { it.displayName?.lowercase() }

/** True when [claim] was made by the logged-in employee and their profile has loaded. */
internal fun claimBelongsToCurrentUser(claim: LimitedPurchaseClaim, currentEmployee: String, loadedProfileFor: String?): Boolean =
    currentEmployee.isNotEmpty() && claim.employeeName == currentEmployee && loadedProfileFor == currentEmployee
