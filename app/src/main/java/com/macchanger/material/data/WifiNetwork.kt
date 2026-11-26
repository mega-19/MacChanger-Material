package com.macchanger.material.data

data class WifiNetwork(
    val ssid: String,
    val bssid: String,
    val level: Int,
    val frequency: Int,
    val capabilities: String
) {
    val security: String
        get() = when {
            capabilities.contains("WPA3", ignoreCase = true) -> "WPA3"
            capabilities.contains("WPA2", ignoreCase = true) -> "WPA2"
            capabilities.contains("WPA", ignoreCase = true) -> "WPA"
            capabilities.contains("WEP", ignoreCase = true) -> "WEP"
            else -> "Open"
        }

    val band: String get() = if (frequency >= 5000) "5 GHz" else "2.4 GHz"

    val vendor: String
        get() = VENDORS[bssid.take(8).uppercase()] ?: ""

    val signalPercent: Int get() = ((level + 100) / 30).coerceIn(0, 100)

    companion object {
        private val VENDORS = mapOf(
            "00:1A:2B" to "Cisco", "00:23:69" to "Cisco", "00:40:96" to "Cisco",
            "00:0C:29" to "VMware", "00:50:56" to "VMware",
            "00:1B:63" to "Apple", "00:25:00" to "Apple", "3C:22:FB" to "Apple",
            "00:1D:7E" to "Samsung", "00:12:FB" to "Samsung", "44:80:EB" to "Samsung",
            "00:24:FE" to "Samsung", "4C:49:E3" to "Samsung",
            "00:19:5B" to "D-Link", "00:1B:11" to "D-Link",
            "00:1C:F0" to "TP-Link", "00:23:F8" to "TP-Link", "50:C7:BF" to "TP-Link",
            "00:18:0A" to "Huawei", "00:22:FB" to "Huawei", "48:46:FB" to "Huawei",
            "00:1F:3F" to "Netgear", "00:26:F2" to "Netgear",
            "00:15:6D" to "Motorola", "00:0D:93" to "Motorola",
            "00:1E:10" to "ZTE", "00:19:C6" to "ZTE",
            "00:09:DD" to "Siemens", "00:1E:58" to "Sony", "00:1A:E8" to "Sony"
        )
    }
}
