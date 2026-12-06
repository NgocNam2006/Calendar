package com.app.lichngansach

import android.content.Context
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class AppStorage(context: Context) {
    private val prefs = context.getSharedPreferences("lich_ngan_sach_prefs", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    fun load(): AppStateData {
        val raw = prefs.getString("state_json", null) ?: return AppStateData()
        return runCatching { json.decodeFromString<AppStateData>(raw) }.getOrDefault(AppStateData())
    }

    fun save(state: AppStateData) {
        prefs.edit().putString("state_json", json.encodeToString(state)).apply()
    }
}
