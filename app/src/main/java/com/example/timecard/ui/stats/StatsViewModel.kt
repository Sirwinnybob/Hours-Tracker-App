package com.example.timecard.ui.stats

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.timecard.data.model.TimecardData
import com.example.timecard.data.repository.FileRepository
import com.example.timecard.domain.DateUtils
import com.example.timecard.domain.JobSearchResult
import com.example.timecard.domain.StatsCalculator
import com.example.timecard.domain.StatsDateRange
import com.example.timecard.domain.StatsResult
import com.example.timecard.ui.timesheet.TimesheetViewModel

import com.example.timecard.domain.StatsPeriod
import java.time.LocalDate

class StatsViewModel : ViewModel() {

    var stats by mutableStateOf<StatsResult?>(null)
        private set
    var selectedPeriod by mutableStateOf<StatsPeriod>(StatsPeriod.ThisWeek)
        private set
    var searchQuery by mutableStateOf("")
    var searchResults by mutableStateOf<List<JobSearchResult>>(emptyList())
        private set
    var searchTotalHours by mutableStateOf(0.0)
        private set

    /** The real date, not the week's Monday: on January 1 "This Month" is January. */
    internal var today: () -> LocalDate = LocalDate::now

    private var employeeName = ""
    private var repository: FileRepository? = null
    private var timesheetViewModel: TimesheetViewModel? = null
    private var decoder = com.example.timecard.domain.WeekDecoder()
    private var searchJob: kotlinx.coroutines.Job? = null

    fun initialize(
        name: String,
        repo: FileRepository?,
        timesheetVm: TimesheetViewModel
    ) {
        if (employeeName != name || repository !== repo) {
            searchJob?.cancel()
            decoder = com.example.timecard.domain.WeekDecoder()
        }
        employeeName = name
        repository = repo
        timesheetViewModel = timesheetVm
    }

    fun logout() {
        searchJob?.cancel()
        decoder = com.example.timecard.domain.WeekDecoder()
        stats = null
        selectedPeriod = StatsPeriod.ThisWeek
        searchQuery = ""
        searchResults = emptyList()
        searchTotalHours = 0.0
        employeeName = ""
        repository = null
        timesheetViewModel = null
    }

    fun loadStats(period: StatsPeriod) {
        selectedPeriod = period
        viewModelScope.launch {
            val range = StatsDateRange.of(period, today())
            val weeks = withContext(Dispatchers.IO) { loadStatsData(period, range) }
            stats = StatsCalculator.calculateStats(weeks, range)
        }
    }

    fun searchJob() {
        val query = searchQuery.trim()
        if (query.isEmpty()) return

        val tsVm = timesheetViewModel ?: return
        // Snapshot UI state on the calling (main) thread before switching to IO
        val activeWeekDate = tsVm.uiState.value.activeWeekDate
        val isViewingPrevious = tsVm.uiState.value.isViewingPrevious
        val currentData = if (!isViewingPrevious) tsVm.collectTimecardData() else null
        searchJob?.cancel()
        val weekDecoder = decoder
        val repo = repository
        val employee = employeeName
        searchJob = viewModelScope.launch {
            val (results, total) = withContext(Dispatchers.IO) {
                StatsCalculator.searchJob(
                    query = query,
                    employeeName = employee,
                    activeWeekDate = activeWeekDate,
                    isViewingPrevious = isViewingPrevious,
                    currentData = currentData,
                    decoder = weekDecoder,
                    loadFile = { name, date -> repo?.loadFile(name, date) }
                )
            }
            searchResults = results
            searchTotalHours = total
        }
    }

    private fun loadStatsData(period: StatsPeriod, range: StatsDateRange?): List<TimecardData> {
        val tsVm = timesheetViewModel ?: return emptyList()
        val weeks = mutableListOf<TimecardData>()

        val validDates = mutableListOf<String>()

        when (period) {
            is StatsPeriod.ThisWeek -> {
                validDates.add(tsVm.uiState.value.activeWeekDate)
            }
            is StatsPeriod.LastWeek -> {
                validDates.add(DateUtils.getPreviousMonday(tsVm.uiState.value.activeWeekDate))
            }
            is StatsPeriod.TwoWeeks -> {
                validDates.add(tsVm.uiState.value.activeWeekDate)
                validDates.add(DateUtils.getPreviousMonday(tsVm.uiState.value.activeWeekDate))
            }
            is StatsPeriod.ThisMonth, is StatsPeriod.LastMonth, is StatsPeriod.Custom -> {
                val available = repository?.getAvailableDates(employeeName) ?: emptyList()
                validDates.addAll((available + tsVm.uiState.value.activeWeekDate).filter { range?.touches(it) == true })
            }
            is StatsPeriod.AllTime -> {
                val available = repository?.getAvailableDates(employeeName) ?: emptyList()
                validDates.addAll(available)
                if (!validDates.contains(tsVm.uiState.value.activeWeekDate)) {
                    validDates.add(tsVm.uiState.value.activeWeekDate)
                }
            }
        }

        // Distinct them just in case
        val finalDatesToLoad = validDates.distinct()

        for (date in finalDatesToLoad) {
            // Optimization: if it's the date currently active in the viewmodel AND we aren't viewing past data, just pull from memory
            if (date == tsVm.uiState.value.activeWeekDate && !tsVm.uiState.value.isViewingPrevious) {
                weeks.add(tsVm.collectTimecardData())
            } else {
                val json = repository?.loadFile(employeeName, date)
                if (json != null) {
                    // The file's name says which week it is; the days are counted from it.
                    try { decoder.decode(date, json)?.let { weeks.add(it.copy(weekStarting = date)) } } catch (_: Exception) {}
                }
            }
        }
        
        return weeks
    }
}
