package com.example.timecard.ui.profile

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.timecard.data.model.ActivityEvent
import com.example.timecard.data.model.DAYS
import com.example.timecard.data.model.Employee
import com.example.timecard.data.model.PlayerProfile
import com.example.timecard.data.model.PurchaseRecord
import com.example.timecard.data.model.TimecardData
import com.example.timecard.data.repository.FileRepository
import com.google.gson.Gson
import com.example.timecard.domain.StatsDateRange
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class LeaderboardEntry(
    val id: String,
    val name: String,
    val displayName: String?,
    val weekHours: Double,
    val monthHours: Double,
    val allTimeCoins: Int,
    val currentStreak: Int,
    val avatarBytes: ByteArray?,
    val bestDailyStreak: Int,
    val currentWeeklyStreak: Int,
    val bestWeeklyStreak: Int,
    val bestWeekHours: Double,
    val bestDayHours: Double,
    val badges: Map<String, Int>,
    val inventory: List<String>,
    val purchaseHistory: List<PurchaseRecord>,
    val coins: Int
)

class LeaderboardViewModel : ViewModel() {

    var entries by mutableStateOf<List<LeaderboardEntry>>(emptyList())
        private set
    var isLoading by mutableStateOf(false)
        private set
    var lastLoadedWeek by mutableStateOf("")
        private set

    var feedEvents by mutableStateOf<List<ActivityEvent>>(emptyList())
        private set
    var isFeedLoading by mutableStateOf(false)
        private set

    fun loadFeed(employees: List<Employee>, repository: FileRepository?) {
        if (repository == null || isFeedLoading) return
        viewModelScope.launch {
            isFeedLoading = true
            try {
                val sortedEvents = withContext(Dispatchers.IO) {
                    val allEvents = mutableListOf<ActivityEvent>()
                    for (emp in employees) {
                        try {
                            allEvents += repository.loadEmployeeActivityEvents(emp.id)
                        } catch (_: Exception) {}
                    }
                    allEvents.sortedByDescending { it.timestamp }.take(100)
                }
                feedEvents = sortedEvents
            } finally {
                isFeedLoading = false
            }
        }
    }

    private val gson = Gson()

    /** The real date, not the week's Monday: on January 1 "this month" is January. */
    internal var today: () -> LocalDate = LocalDate::now

    fun load(
        employees: List<Employee>,
        currentWeekDate: String,
        repository: FileRepository?
    ) {
        if (repository == null || isLoading) return
        viewModelScope.launch {
            isLoading = true
            try {
                val result = withContext(Dispatchers.IO) {
                    val list = mutableListOf<LeaderboardEntry>()
                    val currentMonth = YearMonth.from(today())
                    val monthDates = StatsDateRange.of(currentMonth)

                    for (emp in employees) {
                        try {
                            // Load profile for level / displayName / XP
                            val profileJson = repository.loadGenericJSON(emp.id, "profile.json")
                            val profile = if (profileJson != null) {
                                try { gson.fromJson(profileJson, PlayerProfile::class.java) ?: PlayerProfile() }
                                catch (_: Exception) { PlayerProfile() }
                            } else PlayerProfile()

                            // Load avatar (try wildcard first, then explicit extensions)
                            val avatarBytes = repository.loadEmployeeBinaryFile(emp.id, ".avatar.jpg")
                                ?: repository.loadEmployeeBinaryFile(emp.id, ".avatar.png")
                                ?: repository.loadEmployeeBinaryFile(emp.id, ".avatar.jpeg")

                            // Current week hours
                            val weekJson = repository.loadFile(emp.id, currentWeekDate)
                            val weekData = weekJson?.let {
                                try { gson.fromJson(it, TimecardData::class.java) } catch (_: Exception) { null }
                            }
                            val weekHours = weekData?.rows?.sumOf { row ->
                                DAYS.sumOf { day -> row.getHours(day).toDoubleOrNull() ?: 0.0 }
                            } ?: 0.0

                            // Hours worked on this month's days, from every card with a day in it
                            var monthHours = 0.0
                            for (date in (repository.getAvailableDates(emp.id) + currentWeekDate).distinct()) {
                                if (!monthDates.touches(date)) continue
                                try {
                                    val data = if (date == currentWeekDate) weekData
                                        else repository.loadFile(emp.id, date)?.let { gson.fromJson(it, TimecardData::class.java) }
                                    if (data != null) monthHours += StatsDateRange.hoursIn(currentMonth, listOf(data.copy(weekStarting = date)))
                                } catch (_: Exception) {}
                            }

                            list.add(
                                LeaderboardEntry(
                                    id = emp.id,
                                    name = emp.name,
                                    displayName = profile.displayName ?: emp.displayName.ifBlank { null },
                                    weekHours = weekHours,
                                    monthHours = monthHours,
                                    allTimeCoins = profile.allTimeCoinsEarned,
                                    currentStreak = profile.streaks.currentDaily,
                                    avatarBytes = avatarBytes,
                                    bestDailyStreak = profile.streaks.bestDaily,
                                    currentWeeklyStreak = profile.streaks.currentWeekly,
                                    bestWeeklyStreak = profile.streaks.bestWeekly,
                                    bestWeekHours = profile.records.bestWeekHours,
                                    bestDayHours = profile.records.busiestDay,
                                    badges = profile.badges,
                                    inventory = profile.inventory,
                                    purchaseHistory = profile.purchaseHistory,
                                    coins = profile.coins
                                )
                            )
                        } catch (e: Exception) {
                            Log.e("LeaderboardVM", "Error for ${emp.name} (${emp.id})", e)
                        }
                    }
                    list
                }
                entries = result
                lastLoadedWeek = currentWeekDate
            } finally {
                isLoading = false
            }
        }
    }
}
