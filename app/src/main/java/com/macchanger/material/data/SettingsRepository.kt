package com.macchanger.material.data

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class SavedMac(
    val id: Long,
    val label: String,
    val address: String,
    val createdAt: Long
)

data class AppSettings(
    val language: String = "system",
    val theme: String = "system",
    val dynamicColor: Boolean = true,
    val interfaceName: String = "wlan0",
    val realMac: String = "",
    val autoApplyOnBoot: Boolean = false,
    val bootMac: String = "",
    val vendorPrefix: String = "",
    val savedMacs: List<SavedMac> = emptyList()
)

class SettingsRepository(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(load())
    val state: StateFlow<AppSettings> = _state.asStateFlow()

    private fun load(): AppSettings = AppSettings(
        language = prefs.getString(KEY_LANGUAGE, "system") ?: "system",
        theme = prefs.getString(KEY_THEME, "system") ?: "system",
        dynamicColor = prefs.getBoolean(KEY_DYNAMIC_COLOR, true),
        interfaceName = prefs.getString(KEY_INTERFACE, "wlan0") ?: "wlan0",
        realMac = prefs.getString(KEY_REAL_MAC, "") ?: "",
        autoApplyOnBoot = prefs.getBoolean(KEY_AUTO_BOOT, false),
        bootMac = prefs.getString(KEY_BOOT_MAC, "") ?: "",
        vendorPrefix = prefs.getString(KEY_VENDOR_PREFIX, "") ?: "",
        savedMacs = parseSavedMacs(prefs.getString(KEY_SAVED_MACS, "") ?: "")
    )

    fun save(settings: AppSettings) {
        prefs.edit(commit = true) {
            putString(KEY_LANGUAGE, settings.language)
            putString(KEY_THEME, settings.theme)
            putBoolean(KEY_DYNAMIC_COLOR, settings.dynamicColor)
            putString(KEY_INTERFACE, settings.interfaceName)
            putString(KEY_REAL_MAC, settings.realMac)
            putBoolean(KEY_AUTO_BOOT, settings.autoApplyOnBoot)
            putString(KEY_BOOT_MAC, settings.bootMac)
            putString(KEY_VENDOR_PREFIX, settings.vendorPrefix)
            putString(KEY_SAVED_MACS, formatSavedMacs(settings.savedMacs))
        }
        _state.value = settings
    }

    private fun formatSavedMacs(list: List<SavedMac>): String {
        val array = JSONArray()
        list.forEach { item ->
            array.put(
                JSONObject()
                    .put("id", item.id)
                    .put("label", item.label)
                    .put("address", item.address)
                    .put("createdAt", item.createdAt)
            )
        }
        return array.toString()
    }

    private fun parseSavedMacs(raw: String): List<SavedMac> {
        if (raw.isBlank()) return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { i ->
                val obj = array.optJSONObject(i) ?: return@mapNotNull null
                SavedMac(
                    id = obj.optLong("id", System.currentTimeMillis()),
                    label = obj.optString("label", ""),
                    address = obj.optString("address", ""),
                    createdAt = obj.optLong("createdAt", 0L)
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    companion object {
        private const val PREFS_NAME = "macchanger_settings"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_THEME = "theme"
        private const val KEY_DYNAMIC_COLOR = "dynamic_color"
        private const val KEY_INTERFACE = "interface"
        private const val KEY_REAL_MAC = "real_mac"
        private const val KEY_AUTO_BOOT = "auto_boot"
        private const val KEY_BOOT_MAC = "boot_mac"
        private const val KEY_VENDOR_PREFIX = "vendor_prefix"
        private const val KEY_SAVED_MACS = "saved_macs"
    }
}
