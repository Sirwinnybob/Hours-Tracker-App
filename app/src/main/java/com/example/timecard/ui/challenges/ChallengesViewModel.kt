package com.example.timecard.ui.challenges

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.timecard.data.model.Challenge
import com.example.timecard.data.model.PlayerProfile
import com.example.timecard.data.model.TimecardData
import com.example.timecard.data.repository.FileRepository
import com.example.timecard.domain.ChallengeEngine
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ChallengeProgress(
    val challenge: Challenge,
    val progress: Double,       // 0.0–1.0
    val isComplete: Boolean
)

class ChallengesViewModel : ViewModel() {

    var challengeProgress by mutableStateOf<List<ChallengeProgress>>(emptyList())
        private set
    var isLoading by mutableStateOf(false)
        private set

    private val gson = Gson()

    fun load(
        employeeName: String,
        weekDate: String,
        profile: PlayerProfile,
        repository: FileRepository?
    ) {
        if (repository == null || isLoading) return
        viewModelScope.launch {
            isLoading = true
            try {
                challengeProgress = withContext(Dispatchers.IO) {
                    val challenges = repository.loadChallenges()
                    if (challenges.isEmpty()) return@withContext emptyList()
                    val timecard = repository.loadFile(employeeName, weekDate)?.let {
                        try { gson.fromJson(it, TimecardData::class.java) } catch (_: Exception) { null }
                    }
                    challenges.map { ch ->
                        val progress = timecard?.let { ChallengeEngine.computeProgress(ch, it) } ?: 0.0
                        val done = profile.challengeLog.containsKey("${ch.id}_$weekDate") || progress >= 1.0
                        ChallengeProgress(ch, progress, done)
                    }
                }
            } finally {
                isLoading = false
            }
        }
    }
}
