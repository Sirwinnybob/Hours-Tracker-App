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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.timecard.data.repository.FileRepository
import com.example.timecard.domain.snowball.Snowball
import com.example.timecard.domain.snowball.SnowballDecision
import com.example.timecard.domain.snowball.SnowballInbox
import com.example.timecard.domain.snowball.SnowballRules
import com.example.timecard.domain.snowball.SnowballStore
import com.example.timecard.ui.profile.ProfileViewModel
import com.example.timecard.ui.theme.rememberRetroMotion
import com.google.gson.Gson
import java.time.Instant
import java.util.UUID
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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

private const val CHECK_EVERY_MS = 30_000L
/** On open, let the timesheet finish fading in before the snowball arrives. */
private const val ON_OPEN_DELAY_MS = 1_500L

/**
 * Lands snowballs thrown at [pin] on top of [content]. It looks when the app opens or comes back,
 * then every 30 s while it's in front. Snowballs found when the app opens land right away; ones
 * that arrive while it's in use land on the next touch, so they never cut into typing mid-stroke.
 * [pin] null (logged out) shows nothing.
 */
@Composable
fun SnowballHost(
    pin: String?,
    repo: FileRepository?,
    profileViewModel: ProfileViewModel? = null,
    content: @Composable () -> Unit
) {
    val store = remember(repo) { repo?.let { RepositorySnowballStore(it) } }
    val inbox = remember(store) { store?.let { SnowballInbox(it) } }
    val motion = rememberRetroMotion()
    val scope = rememberCoroutineScope()
    val lock = remember { Mutex() }
    var waiting by remember(pin) { mutableStateOf<List<Snowball>?>(null) }
    var showing by remember(pin) { mutableStateOf<SnowballHitUi?>(null) }
    var returnPrompt by remember(pin) { mutableStateOf<SnowballReturnPromptUi?>(null) }

    fun land(volley: List<Snowball>) {
        val who = pin ?: return
        val box = inbox ?: return
        if (showing != null) return
        waiting = null
        returnPrompt = null
        val target = SnowballRules.returnTarget(volley, who)
        showing = SnowballHitUi(
            key = volley.first().id,
            seeds = volley.take(SnowballRules.MAX_SPLATS).map { it.seed },
            whoGotYou = SnowballRules.whoGotYou(volley),
            returnTargetPin = target?.pin,
            returnTargetName = target?.name
        )
        // Recorded as it lands, so neither app shows these again (and the 5 minute gap starts now).
        scope.launch {
            lock.withLock {
                val ok = withContext(Dispatchers.IO) { runCatching { box.markLanded(who, volley, System.currentTimeMillis()) }.getOrDefault(false) }
                if (!ok) Log.w("Snowball", "Couldn't record the hit for ${volley.size} snowball(s)")
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(pin, inbox) {
        val who = pin ?: return@LaunchedEffect
        val box = inbox ?: return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var justOpened = true
            delay(ON_OPEN_DELAY_MS)
            while (true) {
                val decision = lock.withLock {
                    withContext(Dispatchers.IO) {
                        runCatching { box.check(who, System.currentTimeMillis()) }.getOrDefault(SnowballDecision.Nothing)
                    }
                }
                var next = CHECK_EVERY_MS
                when (decision) {
                    is SnowballDecision.Land -> if (showing == null) {
                        if (justOpened) land(decision.volley) else waiting = decision.volley
                    }
                    is SnowballDecision.WaitUntil -> {
                        waiting = null
                        next = (decision.atMs - System.currentTimeMillis()).coerceIn(1_000L, CHECK_EVERY_MS)
                    }
                    // Another tablet may have shown them already.
                    SnowballDecision.Nothing -> waiting = null
                }
                justOpened = false
                delay(next)
            }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            // Watches for the next touch without taking it, so the tap still reaches the app.
            .pointerInput(pin) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    waiting?.let { land(it) }
                }
            }
    ) {
        SnowballLayer(
            hit = showing,
            reduceMotion = !motion,
            onCleared = { cleared, wipedOrShaken ->
                showing = null
                val who = pin
                val targetPin = cleared.returnTargetPin
                val vm = profileViewModel
                if (wipedOrShaken && who != null && targetPin != null && vm != null) {
                    val canAfford = vm.loadedProfileFor == who && vm.profile.coins >= SnowballRules.RETURN_PRICE
                    returnPrompt = SnowballReturnPromptUi(
                        key = cleared.key,
                        targetPin = targetPin,
                        targetName = cleared.returnTargetName ?: "them",
                        canAfford = canAfford
                    )
                }
            },
            returnPrompt = returnPrompt,
            onThrowBack = {
                val prompt = returnPrompt ?: return@SnowballLayer
                val who = pin ?: return@SnowballLayer
                val vm = profileViewModel ?: return@SnowballLayer
                val snowStore = store ?: return@SnowballLayer
                if (!prompt.canAfford || prompt.status != SnowballReturnStatus.Ready) return@SnowballLayer
                if (vm.loadedProfileFor != who || vm.profile.coins < SnowballRules.RETURN_PRICE) {
                    returnPrompt = prompt.copy(canAfford = false)
                    return@SnowballLayer
                }
                returnPrompt = prompt.copy(status = SnowballReturnStatus.Throwing)
                val myName = (vm.profile.displayName ?: vm.employeeDisplayName).ifBlank { who }
                scope.launch {
                    val snowball = Snowball(
                        id = UUID.randomUUID().toString(),
                        fromPin = who,
                        fromName = myName,
                        thrownAt = Instant.now().toString(),
                        seed = Random.nextLong()
                    )
                    val ok = lock.withLock {
                        withContext(Dispatchers.IO) {
                            runCatching {
                                snowStore.writeInbox(prompt.targetPin, SnowballRules.inboxFileName(snowball.id), Gson().toJson(snowball))
                            }.getOrDefault(false)
                        }
                    }
                    val charged = ok && vm.employeeName == who &&
                        vm.spendCoinsOnConsumable(SnowballRules.RETURN_ITEM_ID, "Snowball (Throw Back)", SnowballRules.RETURN_PRICE)
                    returnPrompt = returnPrompt?.takeIf { it.key == prompt.key }?.copy(
                        status = if (charged) SnowballReturnStatus.Sent else SnowballReturnStatus.Failed
                    )
                }
            },
            onDismissReturn = { returnPrompt = null },
            content = content
        )
    }
}
