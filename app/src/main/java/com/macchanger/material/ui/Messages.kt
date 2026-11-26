package com.macchanger.material.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.macchanger.material.R
import com.macchanger.material.viewmodel.MessageKind
import com.macchanger.material.viewmodel.UiMessage

@Composable
fun messageText(message: UiMessage): String {
    val base = when (message.kind) {
        MessageKind.MAC_CHANGED -> stringResource(R.string.message_mac_changed)
        MessageKind.FAILED -> stringResource(R.string.message_failed)
        MessageKind.RESTORED -> stringResource(R.string.message_restored)
        MessageKind.ROOT_MISSING -> stringResource(R.string.message_root_missing)
        MessageKind.INVALID_MAC -> stringResource(R.string.message_invalid_mac)
        MessageKind.SAVED -> stringResource(R.string.message_saved)
        MessageKind.DELETED -> stringResource(R.string.message_deleted)
        MessageKind.SCAN_FAILED -> stringResource(R.string.message_scan_failed)
        MessageKind.LOCATION_REQUIRED -> stringResource(R.string.message_location_required)
        MessageKind.SAVED_AS_BOOT -> stringResource(R.string.message_saved_as_default)
        MessageKind.INTERFACE_NOT_FOUND -> stringResource(R.string.message_interface_not_found)
        MessageKind.MAC_COPIED -> stringResource(R.string.message_mac_copied)
        MessageKind.DETECTED -> stringResource(R.string.message_detected)
        MessageKind.ORIGINAL_UNKNOWN -> stringResource(R.string.original_not_set)
        MessageKind.ROOT_GRANTED -> stringResource(R.string.message_root_granted)
        MessageKind.ROOT_DENIED -> stringResource(R.string.message_root_denied)
    }
    return if (message.detail.isNullOrBlank()) base else "$base (${message.detail})"
}
