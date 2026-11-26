package com.macchanger.material.core

import android.content.Context
import java.net.NetworkInterface
import android.net.wifi.WifiManager
import java.io.File
import java.io.IOException
import java.util.Collections
import java.util.concurrent.TimeUnit

private val MAC_PATTERN = Regex("^([0-9a-fA-F]{2}:){5}[0-9a-fA-F]{2}$")

// Different root solutions expose su in different places. Samsung/Magisk devices
// commonly place it in /vendor/bin, which is not always on an app's PATH.
private val SU_CANDIDATES = listOf(
    "/system/bin/su",
    "/system/xbin/su",
    "/sbin/su",
    "/vendor/bin/su",
    "/system/sbin/su",
    "/su/bin/su"
)

data class ShellResult(val success: Boolean, val stdout: String, val stderr: String) {
    val errorText: String get() = stderr.ifBlank { stdout }.ifBlank { "unknown error" }
}

data class MacChangeResult(val success: Boolean, val address: String, val error: String)

data class RootCheck(val granted: Boolean, val suPath: String, val detail: String)

fun normalizeMac(input: String): String? {
    val normalized = input.trim().lowercase().replace('-', ':')
    return if (MAC_PATTERN.matches(normalized)) normalized else null
}

fun randomMac(): String {
    val bytes = ByteArray(6)
    java.security.SecureRandom().nextBytes(bytes)
    // Locally administered, unicast address (bit 1 of the first byte set, bit 0 clear).
    bytes[0] = ((bytes[0].toInt() or 0x02) and 0xfe).toByte()
    return bytes.joinToString(":") { "%02x".format(it) }
}

class MacController(context: Context) {

    private val appContext = context.applicationContext
    private val wifiManager = appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager

    fun isRootAvailable(): Boolean = checkRoot().granted

    fun checkRoot(): RootCheck {
        val su = findSu()
        if (su == null) {
            return RootCheck(false, "not found", "su binary not found")
        }
        // Give Magisk enough time to show its Grant/Deny prompt to the user.
        val result = runRoot("id", su, 30)
        val detail = result.errorText.ifBlank { result.stdout }
        return RootCheck(
            granted = result.success && result.stdout.contains("uid=0"),
            suPath = su,
            detail = detail
        )
    }

    private fun findSu(): String? =
        SU_CANDIDATES.firstOrNull { File(it).exists() } ?: "su"

    fun listInterfaces(): List<String> {
        val fromSys = runRoot("ls /sys/class/net")
        if (fromSys.success && fromSys.stdout.isNotBlank()) {
            val found = fromSys.stdout.lines().map { it.trim() }.filter { it.isNotBlank() && it != "lo" }
            if (found.isNotEmpty()) return found
        }
        return try {
            Collections.list(NetworkInterface.getNetworkInterfaces())
                .filter { it.name != "lo" }
                .map { it.name }
        } catch (e: Exception) {
            listOf("wlan0")
        }
    }

    fun readCurrentMac(interfaceName: String): String {
        val fromSys = runRoot("cat /sys/class/net/$interfaceName/address")
        if (fromSys.success) {
            normalizeMac(fromSys.stdout)?.let { return it }
        }
        try {
            NetworkInterface.getByName(interfaceName)?.hardwareAddress?.let { bytes ->
                if (bytes.size == 6) return bytes.joinToString(":") { "%02x".format(it) }
            }
        } catch (e: Exception) {
            // Fall through to the Wi-Fi manager.
        }
        @Suppress("DEPRECATION")
        val wifiMac = wifiManager?.connectionInfo?.macAddress
        return normalizeMac(wifiMac ?: "") ?: ""
    }

    fun applyMac(interfaceName: String, address: String): MacChangeResult {
        val mac = normalizeMac(address)
            ?: return MacChangeResult(false, "", "invalid_mac")
        if (!isRootAvailable()) return MacChangeResult(false, "", "root_missing")

        // Do not bring the interface down: on Samsung/Magisk that can leave Wi-Fi
        // disabled and is unnecessary when the LSPosed MAC lock is active.
        var result = runRoot("ip link set dev $interfaceName address $mac")
        if (!result.success) {
            // Older kernels / ROMs may only provide the legacy ifconfig utility.
            result = runRoot("ifconfig $interfaceName down && ifconfig $interfaceName hw ether $mac && ifconfig $interfaceName up")
        }
        if (!result.success) return MacChangeResult(false, "", result.errorText)

        val actual = readCurrentMac(interfaceName)
        if (actual.isBlank() || actual != mac) {
            return MacChangeResult(false, actual, "verify_failed")
        }
        return MacChangeResult(true, actual, "")
    }

    private fun runRoot(
        command: String,
        su: String = findSu() ?: "su",
        timeoutSeconds: Long = 10
    ): ShellResult {
        return try {
            val process = ProcessBuilder(su, "-c", command)
                .redirectErrorStream(false)
                .start()
            val stdout = process.inputStream.bufferedReader().use { it.readText() }.trim()
            val stderr = process.errorStream.bufferedReader().use { it.readText() }.trim()
            if (!process.waitFor(timeoutSeconds, TimeUnit.SECONDS)) {
                process.destroyForcibly()
                ShellResult(false, stdout, "timeout")
            } else {
                ShellResult(process.exitValue() == 0, stdout, stderr)
            }
        } catch (e: IOException) {
            ShellResult(false, "", e.message ?: "su unavailable")
        } catch (e: Exception) {
            ShellResult(false, "", e.message ?: "shell error")
        }
    }
}
