package com.example.timecard.ui.timesheet

import android.app.Application
import android.provider.Settings
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.timecard.data.model.DAYS
import com.example.timecard.data.model.TimecardData
import com.example.timecard.data.model.TimecardRow
import com.example.timecard.data.repository.FileRepository
import com.example.timecard.domain.DateUtils
import com.example.timecard.domain.JobValidator
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.Instant
import java.util.concurrent.atomic.AtomicLong

enum class SaveStatus { SAVED, SYNCING, ERROR }

data class TimesheetUiState(
    val employeeName: String = "",
    val currentWeekDate: String = "",
    val activeWeekDate: String = "",
    val isViewingPrevious: Boolean = false,
    val saveStatus: SaveStatus = SaveStatus.SAVED,
    val hasPreviousWeek: Boolean = false,
    val numRows: Int = 9,
    val isLockedByAnotherUser: Boolean = false,
    val triggerAutoLogout: Boolean = false,
    val jobs: List<String> = List(9) { if (it == 0) "SHOP" else "" },
    val hours: List<List<String>> = List(9) { List(DAYS.size) { "" } },
    /** Day indices (0=Mon…5=Sat) where the employee did NOT take lunch on the SHOP row. +0.5h added. */
    val noLunchDays: Set<Int> = setOf(4, 5), // Fri=4, Sat=5 default no-lunch
    val fillingCell: Pair<Int, Int>? = null,
    val fillingCellPrevValue: Double = 0.0,
    val isAnimatingWeekSwitch: Boolean = false,
    val previousHourValues: List<List<Double>> = emptyList(),
    val previousNumRows: Int = 9,
    val lastSavedData: TimecardData? = null,
    val previousWeekData: TimecardData? = null,
    val isDataLoaded: Boolean = false,
    /**
     * The week's file exists but couldn't be read or parsed. The grid is not the real card, so
     * nothing is saved (that would overwrite it); Save / Retry reloads instead.
     */
    val loadFailed: Boolean = false
)

class TimesheetViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        const val DEFAULT_ROW_COUNT = 9
    }

    private val _uiState = MutableStateFlow(TimesheetUiState())
    val uiState: StateFlow<TimesheetUiState> = _uiState.asStateFlow()

    val deviceId: String = Settings.Secure.getString(
        application.contentResolver,
        Settings.Secure.ANDROID_ID
    ) ?: java.util.UUID.randomUUID().toString()
    private var lastInteractionTimeMillis = System.currentTimeMillis()
    private var lockRenewJob: Job? = null


    private var repository: FileRepository? = null
    private var autosaveJob: Job? = null
    /** An edit is waiting in the 2 s autosave. A flag, not autosaveJob.isActive: Android cancels
     *  viewModelScope before onCleared(), so the job already looks finished there. */
    @Volatile private var autosavePending = false
    /** Outlives the ViewModel: pending edits flushed on logout / close still reach the disk. */
    private val flushScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.IO)
    private val saveMutex = Mutex()
    private val latestSaveSeq = AtomicLong(0)
    /** Newest save on disk per "employee/week"; only touched while holding [saveMutex]. */
    private val writtenSeq = HashMap<String, Long>()
    private val gson = Gson()
    private var isLunchOnlySave = false

    // Undo/Redo history
    private val history = mutableListOf<TimesheetUiState>()
    private var historyIndex = -1
    private val MAX_HISTORY = 100

    private fun pushHistory(state: TimesheetUiState) {
        if (historyIndex < history.size - 1) {
            history.subList(historyIndex + 1, history.size).clear()
        }
        history.add(state.copy(isAnimatingWeekSwitch = false, fillingCell = null))
        if (history.size > MAX_HISTORY) {
            history.removeAt(0)
        } else {
            historyIndex++
        }
    }

    fun canUndo(): Boolean = historyIndex > 0
    fun canRedo(): Boolean = historyIndex < history.size - 1

    fun undo() {
        if (canUndo()) {
            historyIndex--
            restoreGrid(history[historyIndex])
            scheduleAutosave()
        }
    }

    fun redo() {
        if (canRedo()) {
            historyIndex++
            restoreGrid(history[historyIndex])
            scheduleAutosave()
        }
    }

    /** Puts a history snapshot's grid back. Only grid data: the snapshot's load/save flags are stale. */
    private fun restoreGrid(snapshot: TimesheetUiState) {
        _uiState.update { it.copy(jobs = snapshot.jobs, hours = snapshot.hours, numRows = snapshot.numRows, noLunchDays = snapshot.noLunchDays) }
    }



    private var inUpdateState = false
    private var autosaveRequested = false

    /**
     * Applies an edit. Side effects (history, autosave) run after the state update, not inside it:
     * the update lambda can run more than once, which used to record the first edit twice.
     */
    private fun updateState(action: (TimesheetUiState) -> TimesheetUiState) {
        var before: TimesheetUiState? = null
        var after: TimesheetUiState? = null
        inUpdateState = true
        autosaveRequested = false
        try {
            _uiState.update { state ->
                val newState = action(state)
                before = state
                after = newState
                newState
            }
        } finally {
            inUpdateState = false
        }
        val old = before
        val new = after
        if (old != null && new != null && new != old) {
            // Only push history when the grid data changed.
            val dataChanged = new.jobs != old.jobs || new.hours != old.hours || new.noLunchDays != old.noLunchDays || new.numRows != old.numRows
            if (dataChanged) {
                if (history.isEmpty()) pushHistory(old) // Ensure initial state is saved
                pushHistory(new)
            }
        }
        if (autosaveRequested) {
            autosaveRequested = false
            scheduleAutosave()
        }
    }

    fun refreshInteraction() {
        lastInteractionTimeMillis = System.currentTimeMillis()
    }

    /** False when launched from KKC: no idle logout while the app is in front. */
    @Volatile var idleLogoutEnabled = true
    private var backgroundedAtMillis = 0L

    fun markBackgrounded() {
        backgroundedAtMillis = System.currentTimeMillis()
    }

    fun resetAutoLogout() {
        _uiState.update { it.copy(triggerAutoLogout = false) }
    }

    /** Called when the app comes back to foreground — catches the case where
     *  the inactivity timer was suspended while Android had the app backgrounded. */
    fun checkInactivityOnResume() {
        if (_uiState.value.employeeName.isEmpty()) return // not logged in
        val now = System.currentTimeMillis()
        // Idle logout applies to direct launches. Under KKC the user may sit on the timesheet as long
        // as they like; only being away from the app (home screen, another app) for 5+ minutes counts.
        val awayMs = if (idleLogoutEnabled) now - lastInteractionTimeMillis
                     else if (backgroundedAtMillis > 0L) now - backgroundedAtMillis
                     else 0L
        backgroundedAtMillis = 0L
        if (awayMs > 300_000L) {
            _uiState.update { it.copy(triggerAutoLogout = true) }
        }
    }


    suspend fun initialize(name: String, repo: FileRepository?) {
        repository = repo
        val startWeek = DateUtils.getWeekStartingMonday()

        _uiState.update { it.copy(
            employeeName = name,
            currentWeekDate = startWeek,
            activeWeekDate = startWeek,
            isViewingPrevious = false
        ) }

        loadWeekData(false)
        checkPreviousWeek()
    }

    fun setJob(rowIndex: Int, value: String) {
        updateState { state ->
            if (rowIndex < state.jobs.size) {
                val newJobs = state.jobs.toMutableList()
                newJobs[rowIndex] = value.uppercase()
                scheduleAutosave()
                state.copy(jobs = newJobs)
            } else state
        }
    }

    fun prefillJobEntry(jobNumber: String, elapsedHours: Double) {
        updateState { state ->
            val todayIndex = when (java.time.LocalDate.now().dayOfWeek) {
                java.time.DayOfWeek.MONDAY -> 0
                java.time.DayOfWeek.TUESDAY -> 1
                java.time.DayOfWeek.WEDNESDAY -> 2
                java.time.DayOfWeek.THURSDAY -> 3
                java.time.DayOfWeek.FRIDAY -> 4
                java.time.DayOfWeek.SATURDAY -> 5
                else -> return@updateState state
            }
            val normalizedJob = jobNumber.uppercase()
            val rowIndex = state.jobs.indexOfFirst { it.equals(normalizedJob, ignoreCase = true) }
                .takeIf { it >= 0 }
                ?: (1 until state.jobs.size).firstOrNull { i -> state.jobs[i].isBlank() }
                ?: return@updateState state

            val newJobs = state.jobs.toMutableList()
            newJobs[rowIndex] = normalizedJob
            val newHours = state.hours.map { it.toMutableList() }.toMutableList()
            if (elapsedHours > 0.0) {
                newHours[rowIndex][todayIndex] = "%.2f".format(elapsedHours)
            }
            scheduleAutosave()
            state.copy(jobs = newJobs, hours = newHours)
        }
    }

    fun setHours(rowIndex: Int, dayIndex: Int, value: String) {
        updateState { state ->
            if (rowIndex < state.hours.size && dayIndex < state.hours[rowIndex].size) {
                val newHours = state.hours.map { it.toMutableList() }.toMutableList()
                newHours[rowIndex][dayIndex] = value
                scheduleAutosave()
                state.copy(hours = newHours)
            } else state
        }
    }

    fun fillShopHours(dayIndex: Int) {
        val target = when (dayIndex) {
            in 0..3 -> 9.0   // Mon-Thu
            4 -> 4.0          // Fri
            else -> return    // Sat — no target
        }
        val state = _uiState.value
        val shopRowIdx = state.jobs.indexOfFirst { it.uppercase() == "SHOP" }
        val currentShopHrs = if (shopRowIdx >= 0) {
            state.hours.getOrNull(shopRowIdx)?.getOrElse(dayIndex) { "" }?.toDoubleOrNull() ?: 0.0
        } else 0.0
        // Filling SHOP will activate the 0.5h no-lunch bonus in getDayTotal; pre-subtract it
        // so we don't overshoot when SHOP transitions from empty to non-empty.
        val effectiveTarget = if (dayIndex in state.noLunchDays && currentShopHrs == 0.0) {
            target - 0.5
        } else {
            target
        }
        val dayTotal = state.getDayTotal(dayIndex)
        val remaining = Math.round((effectiveTarget - dayTotal) * 4.0) / 4.0
        if (remaining <= 0) return

        updateState { st ->
            var shopRow = st.jobs.indexOfFirst { it.uppercase() == "SHOP" }
            val newJobs = st.jobs.toMutableList()
            if (shopRow == -1) {
                shopRow = newJobs.indexOfFirst { it.isBlank() }
                if (shopRow == -1) return@updateState st
                newJobs[shopRow] = "SHOP"
            }

            val newHours = st.hours.map { it.toMutableList() }.toMutableList()
            val currentShop = newHours[shopRow][dayIndex].toDoubleOrNull() ?: 0.0
            newHours[shopRow][dayIndex] = String.format("%.2f", currentShop + remaining)

            scheduleAutosave()

            st.copy(
                jobs = newJobs,
                hours = newHours,
                fillingCellPrevValue = currentShop,
                fillingCell = Pair(shopRow, dayIndex)
            )
        }

        viewModelScope.launch {
            delay(550)
            _uiState.update { it.copy(fillingCell = null) }
        }
    }

    fun snapHours(rowIndex: Int, dayIndex: Int) {
        updateState { state ->
            if (rowIndex < state.hours.size && dayIndex < state.hours[rowIndex].size) {
                val raw = state.hours[rowIndex][dayIndex]
                if (raw.isNotBlank()) {
                    val newHours = state.hours.map { it.toMutableList() }.toMutableList()
                    newHours[rowIndex][dayIndex] = JobValidator.snapToQuarter(raw)
                    state.copy(hours = newHours)
                } else state
            } else state
        }
    }

    fun addRow() {
        updateState { state ->
            val newJobs = state.jobs.toMutableList().apply { add("") }
            val newHours = state.hours.map { it.toMutableList() }.toMutableList().apply { 
                add(DAYS.map { "" }.toMutableList()) 
            }
            state.copy(
                jobs = newJobs,
                hours = newHours,
                numRows = state.numRows + 1
            )
        }
    }







    /** Toggle the Delivery tag on a row — appends/removes the "D" suffix on the job text. */
    fun toggleDeliveryTag(rowIndex: Int) {
        updateState { state ->
            if (rowIndex >= state.jobs.size) return@updateState state
            val job = state.jobs[rowIndex]
            val newJob = if (JobValidator.isDeliveryJob(job)) {
                job.trim().dropLast(1)   // remove D suffix
            } else if (job.isNotBlank()) {
                job.trimEnd('D', 'd') + "D"   // add D suffix
            } else {
                job
            }
            val newJobs = state.jobs.toMutableList().also { it[rowIndex] = newJob }
            scheduleAutosave()
            state.copy(jobs = newJobs)
        }
    }

    /** Toggle the no-lunch flag for a day on the SHOP row (+0.5h when not taken). */
    fun toggleNoLunch(dayIndex: Int) {
        updateState { state ->
            val newSet = state.noLunchDays.toMutableSet()
            if (dayIndex in newSet) newSet.remove(dayIndex) else newSet.add(dayIndex)
            isLunchOnlySave = true
            scheduleAutosave()
            state.copy(noLunchDays = newSet)
        }
    }

    fun togglePrevWeek() {
        if (!_uiState.value.isDataLoaded || _uiState.value.saveStatus != SaveStatus.SAVED || _uiState.value.isAnimatingWeekSwitch) return
        _uiState.update { state ->
            val previousHourValues = state.hours.map { row ->
                row.map { cell ->
                    try { cell.toDouble() } catch (e: Exception) { 0.0 }
                }
            }
            state.copy(
                previousHourValues = previousHourValues,
                previousNumRows = state.numRows,
                isAnimatingWeekSwitch = true,
                isDataLoaded = false,
                isViewingPrevious = !state.isViewingPrevious
            )
        }
        
        viewModelScope.launch(Dispatchers.IO) {
            loadWeekData(_uiState.value.isViewingPrevious)
        }

        viewModelScope.launch {
            delay(550)
            _uiState.update { it.copy(isAnimatingWeekSwitch = false) }
        }
    }

    fun saveData() {
        autosaveJob?.cancel()
        if (_uiState.value.loadFailed) {
            // The grid isn't the real card: retry the load instead of saving over it.
            viewModelScope.launch { loadWeekData(_uiState.value.isViewingPrevious) }
            return
        }
        performSave()
    }

    /**
     * Saves an edit still waiting in the 2 s autosave right now (logout, app closing). Runs on a
     * scope that outlives this ViewModel so a finishing Activity can't cancel it.
     */
    fun flushPendingSave() {
        val pending = autosavePending
        autosavePending = false
        autosaveJob?.cancel()
        val state = _uiState.value
        if (!pending || state.employeeName.isEmpty() || !state.isDataLoaded || state.loadFailed || state.isLockedByAnotherUser) return
        val data = collectTimecardData()
        val seq = nextSaveSeq()
        flushScope.launch { writeCard(data, seq, withBackup = false) }
    }

    override fun onCleared() {
        flushPendingSave()
        super.onCleared()
    }

    fun collectTimecardData(): TimecardData {
        val state = _uiState.value
        val shopRowIdx = state.jobs.indexOfFirst { it.uppercase() == "SHOP" }
        val rows = (0 until state.numRows).map { i ->
            val job = if (i < state.jobs.size) state.jobs[i] else ""
            val dayValues = if (i < state.hours.size) state.hours[i] else DAYS.map { "" }
            fun dayVal(idx: Int): String {
                return snapValue(dayValues.getOrElse(idx) { "" })
            }
            TimecardRow(
                job = job,
                delivery = JobValidator.isDeliveryJob(job),
                mon = dayVal(0),
                tue = dayVal(1),
                wed = dayVal(2),
                thu = dayVal(3),
                fri = dayVal(4),
                sat = dayVal(5)
            )
        }
        return TimecardData(
            employeeName = state.employeeName,
            weekStarting = state.activeWeekDate,
            updatedAt = Instant.now().toString(),
            rows = rows
        )
    }

    fun loadFile(name: String, date: String): String? {
        return repository?.loadFile(name, date)
    }

    fun logout() {
        flushPendingSave() // an edit typed in the last 2 s must not be lost
        lockRenewJob?.cancel()
        val state = _uiState.value
        val empName = state.employeeName
        val activeWeek = state.activeWeekDate
        if (empName.isNotEmpty() && activeWeek.isNotEmpty()) {
            val repo = repository
            viewModelScope.launch(Dispatchers.IO) {
                repo?.releaseLock(empName, activeWeek, deviceId)
            }
        }

        _uiState.update {
            TimesheetUiState() // Reset to defaults
        }
    }

    private suspend fun loadWeekData(usePrevious: Boolean) {
        val state = _uiState.value
        val loadDate = if (usePrevious) {
            DateUtils.getPreviousMonday(state.currentWeekDate)
        } else {
            state.currentWeekDate
        }

        if (state.activeWeekDate.isNotEmpty() && state.employeeName.isNotEmpty()) {
            withContext(Dispatchers.IO) {
                repository?.releaseLock(state.employeeName, state.activeWeekDate, deviceId)
            }
            lockRenewJob?.cancel()
        }

        val lockAcquired = withContext(Dispatchers.IO) {
            repository?.acquireLock(state.employeeName, loadDate, deviceId) ?: true
        }

        _uiState.update { it.copy(
            activeWeekDate = loadDate,
            isLockedByAnotherUser = !lockAcquired
        ) }

        if (!lockAcquired) {
            clearGrid()
            _uiState.update { it.copy(isDataLoaded = true) }
            return
        }

        lockRenewJob = viewModelScope.launch {
            while (true) {
                delay(60_000L)
                val inactiveMs = System.currentTimeMillis() - lastInteractionTimeMillis
                if (idleLogoutEnabled && inactiveMs > 300_000L) {
                    // Only set the flag — TimecardApp's LaunchedEffect owns the actual logout
                    // so that the UI transition always runs, including on resume from background.
                    _uiState.update { it.copy(triggerAutoLogout = true) }
                    break
                } else {
                    withContext(Dispatchers.IO) {
                        repository?.renewLock(_uiState.value.employeeName, _uiState.value.activeWeekDate, deviceId)
                    }
                }
            }
        }

        val empName = _uiState.value.employeeName
        val json = withContext(Dispatchers.IO) { repository?.loadFile(empName, loadDate) }
        val parsed: TimecardData? = json?.let {
            try {
                gson.fromJson(it, TimecardData::class.java)
                    // Gson leaves "rows" null when it's missing or null: a broken card, not an empty week.
                    ?.takeIf { card -> (card.rows as List<*>?) != null }
            } catch (e: Exception) { Log.e("TimesheetVM", "Failed to parse timecard data", e); null }
        }
        val failed = when {
            parsed != null -> { loadGrid(parsed); false }
            json != null -> true // there but doesn't parse
            else -> when (withContext(Dispatchers.IO) { repository?.employeeFileExists(empName, "$loadDate.json") }) {
                false -> { clearGrid(); false } // no card yet this week
                else -> true // there but unreadable, or storage couldn't be checked
            }
        }
        if (failed) {
            clearGrid()
            Log.e("TimesheetVM", "Timecard $empName/$loadDate could not be read; saving is blocked until it loads")
        }
        _uiState.update { it.copy(isDataLoaded = true, loadFailed = failed, saveStatus = if (failed) SaveStatus.ERROR else SaveStatus.SAVED) }
    }

    private fun loadGrid(data: TimecardData) {
        val rowCount = maxOf(data.rows.size, DEFAULT_ROW_COUNT)
        
        val newJobs = mutableListOf<String>()
        val newHours = mutableListOf<List<String>>()

        for (i in 0 until rowCount) {
            val row = data.rows.getOrNull(i)
            newJobs.add(row?.job ?: if (i == 0 && row == null) "SHOP" else "")
            newHours.add(
                DAYS.mapIndexed { _, day ->
                    val raw = row?.getHours(day) ?: ""
                    if (raw.isNotBlank()) {
                        val num = raw.toDoubleOrNull()
                        if (num != null && num > 0) String.format("%.2f", num) else raw
                    } else raw
                }
            )
        }
        
        _uiState.update { it.copy(
            numRows = rowCount,
            jobs = newJobs,
            hours = newHours,
            noLunchDays = emptySet()
        ) }
        history.clear()
        historyIndex = -1
        pushHistory(_uiState.value)
    }

    private fun clearGrid() {
        _uiState.update { it.copy(
            numRows = DEFAULT_ROW_COUNT,
            jobs = List(DEFAULT_ROW_COUNT) { if (it == 0) "SHOP" else "" },
            hours = List(DEFAULT_ROW_COUNT) { List(DAYS.size) { "" } },
            noLunchDays = emptySet()
        ) }
        history.clear()
        historyIndex = -1
        pushHistory(_uiState.value)
    }

    private suspend fun checkPreviousWeek() {
        val prevDate = DateUtils.getPreviousMonday(_uiState.value.currentWeekDate)
        val prevJson = withContext(Dispatchers.IO) {
            repository?.loadFile(_uiState.value.employeeName, prevDate)
        }
        val prevData = if (prevJson != null) {
            try { gson.fromJson(prevJson, TimecardData::class.java) } catch (_: Exception) { null }
        } else null
        _uiState.update { it.copy(
            hasPreviousWeek = prevJson != null,
            previousWeekData = prevData
        ) }
    }

    private fun scheduleAutosave() {
        if (inUpdateState) { autosaveRequested = true; return } // run after the state update
        if (_uiState.value.loadFailed) return // never save over a card we couldn't read
        autosaveJob?.cancel()
        autosavePending = true
        _uiState.update { it.copy(saveStatus = SaveStatus.SYNCING) }
        autosaveJob = viewModelScope.launch {
            delay(2000)
            performSave()
        }
    }

    suspend fun getAvailableDates(): List<String> = withContext(Dispatchers.IO) {
        repository?.getAvailableDates(_uiState.value.employeeName) ?: emptyList()
    }

    private fun performSave() {
        autosavePending = false
        if (_uiState.value.loadFailed) return // the grid isn't the real card
        _uiState.update { it.copy(saveStatus = SaveStatus.SYNCING) }
        val lunchOnly = isLunchOnlySave
        isLunchOnlySave = false
        // The grid is captured here, not when the write starts: by then a logout may have cleared it.
        val data = collectTimecardData()
        val seq = nextSaveSeq()
        flushScope.launch {
            val saved = writeCard(data, seq, withBackup = true)
            _uiState.update {
                when {
                    // Logged out, or another employee logged in, while this was being written.
                    it.employeeName != data.employeeName -> it
                    !saved -> {
                        // Not on disk yet: logging out or closing the app tries once more.
                        if (seq == latestSaveSeq.get()) autosavePending = true
                        it.copy(saveStatus = SaveStatus.ERROR)
                    }
                    else -> it.copy(
                        // A newer edit is still waiting to be saved, so the card isn't "saved" yet.
                        saveStatus = if (seq == latestSaveSeq.get() && !autosavePending) SaveStatus.SAVED else it.saveStatus,
                        lastSavedData = if (lunchOnly) null else data
                    )
                }
            }
        }
    }

    private fun nextSaveSeq(): Long = latestSaveSeq.incrementAndGet()

    /**
     * Writes one captured card. One write at a time, and a write that was overtaken by a newer one
     * for the same card is skipped, so a slow older save can't put old hours back.
     */
    private suspend fun writeCard(data: TimecardData, seq: Long, withBackup: Boolean): Boolean = saveMutex.withLock {
        val repo = repository ?: return@withLock false
        val card = "${data.employeeName}/${data.weekStarting}"
        if (seq < (writtenSeq[card] ?: 0L)) return@withLock true
        try {
            val json = gson.toJson(data)
            if (repo.saveJSON(json, data.employeeName, data.weekStarting) != "SUCCESS") return@withLock false
            writtenSeq[card] = seq
            if (withBackup) {
                // Rolling copy of each edited week, next to the cards.
                try {
                    repo.saveInDir(data.employeeName, "backups", "${data.weekStarting}.json", json)
                } catch (e: Exception) {
                    Log.e("TimesheetVM", "Backup failed", e)
                }
            }
            true
        } catch (e: Exception) {
            Log.e("TimesheetVM", "Save failed", e)
            false
        }
    }

    private fun snapValue(value: String): String {
        if (value.isBlank()) return ""
        val num = try {
            value.toDouble()
        } catch (e: Exception) {
            return ""
        }
        val snapped = Math.round(num * 4.0) / 4.0
        return if (snapped > 0) String.format("%.2f", snapped) else ""
    }
}


fun TimesheetUiState.getRowTotal(rowIndex: Int): Double {
    if (rowIndex >= hours.size) return 0.0
    return hours[rowIndex].sumOf { cell ->
        val v = try { cell.toDouble() } catch (e: Exception) { 0.0 }
        Math.round(v * 4.0) / 4.0
    }
}

fun TimesheetUiState.getDayTotal(dayIndex: Int): Double {
    var total = hours.sumOf { row ->
        if (dayIndex < row.size) {
            val v = try { row[dayIndex].toDouble() } catch (e: Exception) { 0.0 }
            Math.round(v * 4.0) / 4.0
        } else 0.0
    }
    // Add 0.5h lunch bonus when the SHOP row has hours and no-lunch is flagged for this day
    if (dayIndex in noLunchDays) {
        val shopRowIdx = jobs.indexOfFirst { it.uppercase() == "SHOP" }
        if (shopRowIdx >= 0) {
            val shopHrs = hours.getOrNull(shopRowIdx)?.getOrElse(dayIndex) { "" }?.toDoubleOrNull() ?: 0.0
            if (shopHrs > 0) total += 0.5
        }
    }
    return total
}

fun TimesheetUiState.getGrandTotal(): Double {
    return (0 until numRows).sumOf { getRowTotal(it) }
}

fun TimesheetUiState.getPreviousHourValue(row: Int, day: Int): Double {
    return previousHourValues.getOrNull(row)?.getOrNull(day) ?: 0.0
}
