package com.brewquest.app.data.local

import android.content.SharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Test

class TastePrefsManagerTest {

    private class FakeSharedPreferences : SharedPreferences {
        private val data = mutableMapOf<String, Any?>()

        override fun getAll(): MutableMap<String, *> = data.toMutableMap()
        override fun getString(key: String?, defValue: String?): String? = data[key] as? String ?: defValue
        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
            (data[key] as? Set<String>)?.toMutableSet() ?: defValues
        override fun getInt(key: String?, defValue: Int): Int = data[key] as? Int ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = data[key] as? Long ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = data[key] as? Float ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = data[key] as? Boolean ?: defValue
        override fun contains(key: String?): Boolean = data.containsKey(key)
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}

        override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
            private val pending = mutableMapOf<String, Any?>()
            private var clearAll = false

            override fun putString(key: String?, value: String?) = apply { if (key != null) pending[key] = value }
            override fun putStringSet(key: String?, values: MutableSet<String>?) = apply {
                if (key != null) pending[key] = values?.toSet()
            }
            override fun putInt(key: String?, value: Int) = apply { if (key != null) pending[key] = value }
            override fun putLong(key: String?, value: Long) = apply { if (key != null) pending[key] = value }
            override fun putFloat(key: String?, value: Float) = apply { if (key != null) pending[key] = value }
            override fun putBoolean(key: String?, value: Boolean) = apply { if (key != null) pending[key] = value }
            override fun remove(key: String?) = apply { if (key != null) pending[key] = null }
            override fun clear() = apply { clearAll = true }
            override fun commit(): Boolean {
                apply()
                return true
            }
            override fun apply() {
                if (clearAll) data.clear()
                pending.forEach { (k, v) -> if (v == null) data.remove(k) else data[k] = v }
            }
        }
    }

    @Test
    fun streakIncrementsConsecutivelyExpiresAfterGapAndResetsOnNewCheckIn() {
        val manager = TastePrefsManager(FakeSharedPreferences())
        val day1 = 1_765_700_000_000L
        val oneDayMs = 86_400_000L

        assertEquals(0, manager.getStreakDays(day1))

        assertEquals(1, manager.recordCheckInToday(day1))
        assertEquals(1, manager.recordCheckInToday(day1 + 60_000L))
        assertEquals(1, manager.getStreakDays(day1))

        val day2 = day1 + oneDayMs
        assertEquals(2, manager.recordCheckInToday(day2))
        assertEquals(2, manager.getStreakDays(day2))

        // Still valid on day 3 (yesterday was day 2)
        val day3 = day2 + oneDayMs
        assertEquals(2, manager.getStreakDays(day3))

        // Missed day 3 -> expired on day 4
        val day4 = day3 + oneDayMs
        assertEquals(0, manager.getStreakDays(day4))

        // Checking in after a gap resets streak to 1
        assertEquals(1, manager.recordCheckInToday(day4))
        assertEquals(1, manager.getStreakDays(day4))
    }
}
