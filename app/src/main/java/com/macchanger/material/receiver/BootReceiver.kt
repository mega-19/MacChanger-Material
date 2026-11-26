package com.macchanger.material.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.macchanger.material.core.MacController
import com.macchanger.material.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != "android.intent.action.QUICKBOOT_POWERON"
        ) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = SettingsRepository(context.applicationContext).state.value
                if (settings.autoApplyOnBoot && settings.bootMac.isNotBlank()) {
                    MacController(context.applicationContext)
                        .applyMac(settings.interfaceName, settings.bootMac)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
