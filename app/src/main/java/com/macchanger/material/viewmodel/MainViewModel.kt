package com.macchanger.material.viewmodel

import android.Manifest
import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.wifi.WifiManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.StateFlow
import com.macchanger.material.core.MacController
import com.macchanger.material.core.normalizeMac
import com.macchanger.material.core.randomMac
import com.macchanger.material.data.AppSettings
import com.macchanger.material.data.SavedMac
import com.macchanger.material.data.SettingsRepository
import com.macchanger.material.data.VendorOui
import com.macchanger.material.data.VendorRepository
import com.macchanger.material.data.WifiNetwork
import java.security.SecureRandom
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class MessageKind {
    MAC_CHANGED, FAILED, RESTORED, ROOT_MISSING, INVALID_MAC, SAVED, DELETED,
    SCAN_FAILED, LOCATION_REQUIRED, SAVED_AS_BOOT, INTERFACE_NOT_FOUND,
    MAC_COPIED, DETECTED, ORIGINAL_UNKNOWN, ROOT_GRANTED, ROOT_DENIED
}

data class UiMessage(
    val kind: MessageKind,
    val detail: String? = null,
    val id: Long = System.currentTimeMillis()
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = SettingsRepository(application)
    private val macController = MacController(application)
    private val wifiManager = application.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    private var scanReceiver: BroadcastReceiver? = null

    val settings: StateFlow<AppSettings> = settingsRepository.state

    var currentMac by mutableStateOf("")
        private set
    var macInput by mutableStateOf("")
    var isRoot by mutableStateOf(false)
        private set
    var busy by mutableStateOf(false)
        private set
    var message by mutableStateOf<UiMessage?>(null)
        private set
    var scanResults by mutableStateOf<List<WifiNetwork>>(emptyList())
        private set
    var scanning by mutableStateOf(false)
        private set
    var vendors by mutableStateOf<List<VendorOui>>(emptyList())
        private set
    var vendorQuery by mutableStateOf("")

    val filteredVendors: List<VendorOui>
        get() {
            val query = vendorQuery.trim()
            if (query.isBlank()) return vendors.take(300)
            return vendors.filter {
                it.name.contains(query, ignoreCase = true) || it.prefix.contains(query, ignoreCase = true)
            }.take(300)
        }

    init {
        refreshStatus()
        viewModelScope.launch(Dispatchers.IO) {
            val list = VendorRepository.load(getApplication())
            withContext(Dispatchers.Main) {
                vendors = list.sortedBy { it.name }
            }
        }
    }

    fun refreshStatus() {
        viewModelScope.launch(Dispatchers.IO) {
            val mac = macController.readCurrentMac(settings.value.interfaceName)
            val root = macController.isRootAvailable()
            withContext(Dispatchers.Main) {
                currentMac = mac
                isRoot = root
                if (macInput.isBlank() && mac.isNotBlank()) macInput = mac
                val savedReal = settings.value.realMac
                val looksLikePlaceholder = savedReal.isBlank() || savedReal == "02:00:00:00:00:00"
                // Android can report a placeholder MAC before root is granted. Once
                // we can read the real interface, replace that placeholder so that
                // "Restore original" actually works.
                if (looksLikePlaceholder && mac.isNotBlank() && mac != "02:00:00:00:00:00") {
                    updateSettings { copy(realMac = mac) }
                }
            }
        }
    }

    fun requestRoot() {
        viewModelScope.launch(Dispatchers.IO) {
            val check = macController.checkRoot()
            withContext(Dispatchers.Main) {
                isRoot = check.granted
                if (check.granted) {
                    emit(MessageKind.ROOT_GRANTED)
                    refreshStatus()
                } else {
                    emit(MessageKind.ROOT_DENIED, "${check.suPath}: ${check.detail}")
                }
            }
        }
    }

    fun applyMac(value: String) {
        val mac = normalizeMac(value)
        if (mac == null) {
            emit(MessageKind.INVALID_MAC)
            return
        }
        if (!isRoot) {
            emit(MessageKind.ROOT_MISSING)
            return
        }
        busy = true
        viewModelScope.launch(Dispatchers.IO) {
            val result = macController.applyMac(settings.value.interfaceName, mac)
            withContext(Dispatchers.Main) {
                busy = false
                if (result.success) {
                    currentMac = result.address
                    macInput = result.address
                    emit(MessageKind.MAC_CHANGED)
                } else {
                    if (result.error == "root_missing") {
                        emit(MessageKind.ROOT_MISSING)
                    } else {
                        val detail = result.error.takeIf {
                            it != "invalid_mac" && it.isNotBlank()
                        }
                        emit(MessageKind.FAILED, detail)
                    }
                }
            }
        }
    }

    fun restoreOriginal() {
        val original = normalizeMac(settings.value.realMac)
        if (original == null) {
            emit(MessageKind.ORIGINAL_UNKNOWN)
            return
        }
        applyMac(original)
    }

    fun generateRandomMac() {
        val prefix = settings.value.vendorPrefix
        macInput = if (prefix.isNotBlank()) macWithPrefix(prefix) else randomMac()
    }

    fun selectVendor(vendor: VendorOui?) {
        updateSettings { copy(vendorPrefix = vendor?.prefix ?: "") }
        macInput = if (vendor != null) macWithPrefix(vendor.prefix) else randomMac()
    }

    fun vendorName(bssid: String): String = VendorRepository.nameFor(bssid)

    private fun macWithPrefix(prefix: String): String {
        val bytes = ByteArray(3)
        SecureRandom().nextBytes(bytes)
        return "$prefix:" + bytes.joinToString(":") { "%02x".format(it) }
    }

    fun notifyCopied() {
        emit(MessageKind.MAC_COPIED)
    }

    fun saveMac(label: String, address: String) {
        val mac = normalizeMac(address)
        if (mac == null) {
            emit(MessageKind.INVALID_MAC)
            return
        }
        val item = SavedMac(
            id = System.currentTimeMillis(),
            label = label.trim(),
            address = mac,
            createdAt = System.currentTimeMillis()
        )
        updateSettings { copy(savedMacs = listOf(item) + savedMacs) }
        emit(MessageKind.SAVED)
    }

    fun deleteMac(id: Long) {
        updateSettings { copy(savedMacs = savedMacs.filterNot { it.id == id }) }
        emit(MessageKind.DELETED)
    }

    fun setBootMac(address: String) {
        val mac = normalizeMac(address)
        if (mac == null) {
            emit(MessageKind.INVALID_MAC)
            return
        }
        updateSettings { copy(bootMac = mac, autoApplyOnBoot = true) }
        emit(MessageKind.SAVED_AS_BOOT)
    }

    fun detectInterface() {
        viewModelScope.launch(Dispatchers.IO) {
            val interfaces = macController.listInterfaces()
            val detected = interfaces.firstOrNull { it.startsWith("wlan") }
                ?: interfaces.firstOrNull()
            withContext(Dispatchers.Main) {
                if (detected.isNullOrBlank()) {
                    emit(MessageKind.INTERFACE_NOT_FOUND)
                } else {
                    updateSettings { copy(interfaceName = detected) }
                    emit(MessageKind.DETECTED)
                    refreshStatus()
                }
            }
        }
    }

    fun startScan() {
        val granted = ContextCompat.checkSelfPermission(
            getApplication(),
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            emit(MessageKind.LOCATION_REQUIRED)
            return
        }
        if (scanning) return
        scanning = true

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                val updated = intent.getBooleanExtra(WifiManager.EXTRA_RESULTS_UPDATED, false)
                if (updated) loadScanResults() else {
                    scanning = false
                    emit(MessageKind.SCAN_FAILED)
                }
                unregisterScanReceiver()
            }
        }
        scanReceiver = receiver
        ContextCompat.registerReceiver(
            getApplication(),
            receiver,
            IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        val started = try {
            wifiManager?.startScan() ?: false
        } catch (e: Exception) {
            false
        }
        if (!started) {
            scanning = false
            unregisterScanReceiver()
            emit(MessageKind.SCAN_FAILED)
        }
    }

    private fun loadScanResults() {
        viewModelScope.launch(Dispatchers.IO) {
            val networks = try {
                wifiManager?.scanResults?.orEmpty()?.map { result ->
                    WifiNetwork(
                        ssid = result.SSID?.takeIf { it.isNotBlank() } ?: "Hidden",
                        bssid = result.BSSID ?: "",
                        level = result.level,
                        frequency = result.frequency,
                        capabilities = result.capabilities ?: ""
                    )
                }?.sortedByDescending { it.level } ?: emptyList()
            } catch (e: Exception) {
                emptyList()
            }
            withContext(Dispatchers.Main) {
                scanResults = networks
                scanning = false
            }
        }
    }

    private fun unregisterScanReceiver() {
        scanReceiver?.let { receiver ->
            try {
                getApplication<Application>().unregisterReceiver(receiver)
            } catch (e: Exception) {
                // Already unregistered.
            }
        }
        scanReceiver = null
    }

    fun setLanguage(value: String) = updateSettings { copy(language = value) }
    fun setTheme(value: String) = updateSettings { copy(theme = value) }
    fun setDynamicColor(value: Boolean) = updateSettings { copy(dynamicColor = value) }
    fun setInterface(value: String) = updateSettings { copy(interfaceName = value.trim().ifBlank { "wlan0" }) }
    fun setRealMac(value: String) = updateSettings { copy(realMac = normalizeMac(value) ?: "") }
    fun setAutoApplyOnBoot(value: Boolean) = updateSettings { copy(autoApplyOnBoot = value) }

    private fun updateSettings(block: AppSettings.() -> AppSettings) {
        settingsRepository.save(settings.value.block())
    }

    private fun emit(kind: MessageKind, detail: String? = null) {
        message = UiMessage(kind, detail)
    }

    override fun onCleared() {
        unregisterScanReceiver()
        super.onCleared()
    }
}
