package com.example.timecard.domain

import com.example.timecard.data.model.TimecardData
import com.google.gson.Gson

/** One rolling year per stats session. A save or a changed file replaces its parsed week. */
class WeekDecoder {
    private val gson = Gson()
    private val weeks = object : LinkedHashMap<String, Pair<String, TimecardData>>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Pair<String, TimecardData>>?) =
            size > 52
    }

    @Synchronized
    fun decode(date: String, json: String): TimecardData? {
        weeks[date]?.let { if (it.first == json) return it.second }
        val data = gson.fromJson(json, TimecardData::class.java) ?: return null
        weeks[date] = json to data
        return data
    }
}
