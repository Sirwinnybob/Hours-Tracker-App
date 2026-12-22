package com.example.timecard.ui.snowball

import android.util.Log
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.timecard.data.repository.FileRepository
import com.example.timecard.data.repository.loadSnowballOffer
import com.example.timecard.domain.snowball.Snowball
import com.example.timecard.domain.snowball.SnowballDecision
import com.example.timecard.domain.snowball.SnowballInbox
import com.example.timecard.domain.snowball.SnowballRules
import com.example.timecard.domain.snowball.SnowballIconCode
import com.example.timecard.domain.snowball.SnowballStore
import com.example.timecard.ui.profile.ProfileViewModel
import com.example.timecard.ui.theme.rememberRetroMotion
import com.google.gson.Gson
import java.time.Instant
import java.util.UUID
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Snowball files through Hours Tracker's repository (direct file access or SAF). */
class RepositorySnowballStore(private val repo: FileRepository) : SnowballStore {
    override fun listInbox(pin: String) = repo.listFilesInDir(pin, SnowballRules.INBOX_DIR)
    override fun readInbox(pin: String, fileName: String) = repo.loadFromDir(pin, SnowballRules.INBOX_DIR, fileName)
    override fun listHits(pin: String) = repo.listFilesInDir(pin, SnowballRules.HITS_DIR)
    override fun writeHit(pin: String, fileName: String, json: String) =
        repo.saveInDir(pin, SnowballRules.HITS_DIR, fileName, json) == "SUCCESS"
    override fun writeInbox(pin: String, fileName: String, json: String) =
        repo.saveInDir(pin, SnowballRules.INBOX_DIR, fileName, json) == "SUCCESS"
}

/** How often an open app looks for a waiting snowball to get ready. */
private const val PEEK_MS = 60_000L

/** Snowballs wait for a touch and remain until the recipient wipes or shakes them away. */
@Composable
fun SnowballHost(
    pin: String?,
    repo: FileRepository?,
    profileViewModel: ProfileViewModel? = null,
    onFlying: (Boolean) -> Unit = {},
    content: @Composable () -> Unit
) {
    val store = remember(repo) { repo?.let { RepositorySnowballStore(it) } }
    val inbox = remember(store) { store?.let { SnowballInbox(it) } }
    val motion = rememberRetroMotion()
    val scope = rememberCoroutineScope()
    val lock = remember { Mutex() }
    var showing by remember(pin) { mutableStateOf<SnowballHitUi?>(null) }
    var showingVolley by remember(pin) { mutableStateOf<List<Snowball>?>(null) }
    var returnPrompt by remember(pin) { mutableStateOf<SnowballReturnPromptUi?>(null) }
    val myLook = LocalSnowballIcon.current

    // Waiting for the next touch; its pictures are made now, so the flight starts smoothly.
    var upcoming by remember(pin) { mutableStateOf<SnowballHitUi?>(null) }

    fun hitFor(volley: List<Snowball>, who: String): SnowballHitUi {
        val target = SnowballRules.returnTarget(volley, who)
        return SnowballHitUi(
            key = volley.first().id,
            seeds = volley.take(SnowballRules.MAX_SPLATS).map { it.seed },
            whoGotYou = SnowballRules.whoGotYou(volley),
            returnTargetPin = target?.pin,
            returnTargetName = target?.name,
            icons = SnowballIconCode.forVolley(volley.map { it.icon }),
            looks = volley.take(SnowballRules.MAX_SPLATS).map { SnowballIconCode.decode(it.icon) }
        )
    }

    fun land(volley: List<Snowball>) {
        val who = pin ?: return
        if (showing != null) return
        returnPrompt = null
        showingVolley = volley
        showing = hitFor(volley, who)
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    val currentPin by rememberUpdatedState(pin)

    // Looks for a waiting snowball while the app is open, only to get its pictures ready. It still
    // lands on the next touch.
    val nothingShowing = showing == null
    LaunchedEffect(pin, inbox, nothingShowing, lifecycleOwner) {
        val who = pin ?: return@LaunchedEffect
        val box = inbox ?: return@LaunchedEffect
        if (!nothingShowing) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            try {
                while (true) {
                    val now = System.currentTimeMillis()
                    val decision = lock.withLock {
                        withContext(Dispatchers.IO) { runCatching { box.check(who, now) }.getOrDefault(SnowballDecision.Nothing) }
                    }
                    upcoming = (decision as? SnowballDecision.Land)?.let { hitFor(it.volley, who) }
                    delay(if (decision is SnowballDecision.WaitUntil) (decision.atMs - now).coerceIn(1_000L, PEEK_MS) else PEEK_MS)
                }
            } finally {
                // Closed or moved on: give the memory back. A hit that is showing keeps its own.
                upcoming = null
            }
        }
    }

    // Hide an already-open return prompt when the synced shop listing is withdrawn.
    LaunchedEffect(pin, repo, returnPrompt?.key) {
        val key = returnPrompt?.key ?: return@LaunchedEffect
        while (returnPrompt?.key == key) {
            val offer = withContext(Dispatchers.IO) { runCatching { repo?.loadSnowballOffer() }.getOrNull() }
            val prompt = returnPrompt?.takeIf { it.key == key } ?: break
            if (offer == null) {
                returnPrompt = null
                break
            }
            if (prompt.status == SnowballReturnStatus.Ready) {
                returnPrompt = prompt.copy(price = offer.price,
                    canAfford = profileViewModel != null && profileViewModel.loadedProfileFor == pin &&
                        offer.canAfford(profileViewModel.profile.coins))
            }
            delay(2_000)
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            // Watches for the next touch without taking it, so the tap still reaches the app.
            .pointerInput(pin) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val who = pin
                    val box = inbox
                    if (who != null && box != null && showing == null) {
                        scope.launch {
                            val decision = lock.withLock {
                                withContext(Dispatchers.IO) {
                                    runCatching { box.check(who, System.currentTimeMillis()) }.getOrDefault(SnowballDecision.Nothing)
                                }
                            }
                            if (currentPin == who && lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) && decision is SnowballDecision.Land) {
                                land(decision.volley)
                            }
                        }
                    }
                }
            }
    ) {
        SnowballLayer(
            hit = showing,
            reduceMotion = !motion,
            onCleared = { cleared, wipedOrShaken ->
                val volley = showingVolley
                showingVolley = null
                val who = pin
                val box = inbox
                if (who != null && box != null && volley != null) {
                    scope.launch {
                        lock.withLock {
                            val ok = withContext(Dispatchers.IO) {
                                runCatching { box.markLanded(who, volley, System.currentTimeMillis()) }.getOrDefault(false)
                            }
                            if (!ok) Log.w("Snowball", "Couldn't record the cleared hit for ${volley.size} snowball(s)")
                        }
                        if (currentPin == who) showing = null
                    }
                } else {
                    showing = null
                }
                val targetPin = cleared.returnTargetPin
                val vm = profileViewModel
                if (wipedOrShaken && who != null && targetPin != null && vm != null) {
                    scope.launch {
                        val offer = withContext(Dispatchers.IO) { runCatching { repo?.loadSnowballOffer() }.getOrNull() }
                        if (offer != null && currentPin == who && vm.loadedProfileFor == who) {
                            returnPrompt = SnowballReturnPromptUi(
                                key = cleared.key, targetPin = targetPin,
                                targetName = cleared.returnTargetName ?: "them",
                                price = offer.price, canAfford = offer.canAfford(vm.profile.coins)
                            )
                        }
                    }
                }
            },
            returnPrompt = returnPrompt,
            onThrowBack = {
                val prompt = returnPrompt ?: return@SnowballLayer
                val who = pin ?: return@SnowballLayer
                val vm = profileViewModel ?: return@SnowballLayer
                val snowStore = store ?: return@SnowballLayer
                if (prompt.status != SnowballReturnStatus.Ready || vm.loadedProfileFor != who) return@SnowballLayer
                returnPrompt = prompt.copy(status = SnowballReturnStatus.Throwing)
                val myName = (vm.profile.displayName ?: vm.employeeDisplayName).ifBlank { who }
                val icon = myLook.encode()
                scope.launch {
                    val offer = withContext(Dispatchers.IO) { runCatching { repo?.loadSnowballOffer() }.getOrNull() }
                    if (offer == null) {
                        returnPrompt = null
                        return@launch
                    }
                    if (currentPin != who || vm.loadedProfileFor != who) return@launch
                    if (offer.price != prompt.price || !offer.canAfford(vm.profile.coins)) {
                        returnPrompt = prompt.copy(price = offer.price,
                            canAfford = offer.canAfford(vm.profile.coins),
                            message = "The shop price changed. Check the price before throwing back.")
                        return@launch
                    }
                    val snowball = Snowball(
                        id = UUID.randomUUID().toString(),
                        fromPin = who,
                        fromName = myName,
                        thrownAt = Instant.now().toString(),
                        seed = Random.nextLong(),
                        icon = icon
                    )
                    val ok = lock.withLock {
                        withContext(Dispatchers.IO) {
                            runCatching {
                                snowStore.writeInbox(prompt.targetPin, SnowballRules.inboxFileName(snowball.id), Gson().toJson(snowball))
                            }.getOrDefault(false)
                        }
                    }
                    if (ok && offer.price > 0 && vm.employeeName == who) {
                        vm.spendCoinsOnConsumable(SnowballRules.RETURN_ITEM_ID, "Snowball (Throw Back)", offer.price)
                    }
                    returnPrompt = returnPrompt?.takeIf { it.key == prompt.key }?.copy(
                        status = if (ok) SnowballReturnStatus.Sent else SnowballReturnStatus.Failed
                    )
                }
            },
            onDismissReturn = { returnPrompt = null },
            upcoming = upcoming,
            onFlying = onFlying,
            content = content
        )
    }
}
