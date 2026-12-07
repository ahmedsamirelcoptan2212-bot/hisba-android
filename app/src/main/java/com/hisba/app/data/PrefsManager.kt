package com.hisba.app.data

import android.content.Context

class PrefsManager(context: Context) {
    private val prefs = context.getSharedPreferences("hisba_prefs", Context.MODE_PRIVATE)

    var salary: Double
        get() = prefs.getFloat("salary", 0f).toDouble()
        set(value) = prefs.edit().putFloat("salary", value.toFloat()).apply()

    var payday: Int
        get() = prefs.getInt("payday", 1)
        set(value) = prefs.edit().putInt("payday", value.coerceIn(1, 31)).apply()

    var separateBillsInDailyAvg: Boolean
        get() = prefs.getBoolean("separate_bills", false)
        set(value) = prefs.edit().putBoolean("separate_bills", value).apply()

    fun isConfigured(): Boolean = salary > 0.0
}
