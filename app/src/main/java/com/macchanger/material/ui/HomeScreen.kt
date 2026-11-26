package com.macchanger.material.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.macchanger.material.R
import com.macchanger.material.data.AppSettings
import com.macchanger.material.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(viewModel: MainViewModel, settings: AppSettings) {
    val clipboard = LocalClipboardManager.current
    var showSaveDialog by remember { mutableStateOf(false) }
    var showVendorDialog by remember { mutableStateOf(false) }
    var saveLabel by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.home_title)) },
            actions = {
                IconButton(onClick = { viewModel.refreshStatus() }) {
                    Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.refresh))
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.home_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Icon(Icons.Filled.Wifi, contentDescription = null)
                        Column {
                            Text(
                                text = stringResource(R.string.current_mac),
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = viewModel.currentMac.ifBlank { "—" },
                                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = FontFamily.Monospace)
                            )
                        }
                    }
                    HorizontalDivider()
                    InfoLine(stringResource(R.string.real_mac), settings.realMac.ifBlank { stringResource(R.string.original_not_set) })
                    InfoLine(stringResource(R.string.interface_label), settings.interfaceName)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (viewModel.isRoot) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                            contentDescription = null
                        )
                        Text(
                            text = stringResource(
                                if (viewModel.isRoot) R.string.root_ok else R.string.root_missing
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                    if (!viewModel.isRoot) {
                        FilledTonalButton(
                            onClick = { viewModel.requestRoot() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.request_root))
                        }
                        Text(
                            text = stringResource(R.string.root_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        stringResource(R.string.vendor_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    val selectedVendor = viewModel.vendors.firstOrNull {
                        it.prefix == settings.vendorPrefix
                    }
                    FilledTonalButton(
                        onClick = { showVendorDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            selectedVendor?.name ?: stringResource(R.string.vendor_any),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (settings.vendorPrefix.isNotBlank()) {
                        Text(
                            settings.vendorPrefix,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            OutlinedTextField(
                value = viewModel.macInput,
                onValueChange = { viewModel.macInput = it },
                label = { Text(stringResource(R.string.mac_address_label)) },
                placeholder = { Text(stringResource(R.string.mac_hint)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace),
                trailingIcon = {
                    Row {
                        IconButton(onClick = { viewModel.generateRandomMac() }) {
                            Icon(Icons.Filled.Shuffle, contentDescription = stringResource(R.string.random))
                        }
                        IconButton(onClick = {
                            if (viewModel.currentMac.isNotBlank()) {
                                clipboard.setText(AnnotatedString(viewModel.currentMac))
                                viewModel.notifyCopied()
                            }
                        }) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = stringResource(R.string.copy_current))
                        }
                    }
                }
            )

            if (viewModel.busy) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            Button(
                onClick = { viewModel.applyMac(viewModel.macInput) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !viewModel.busy
            ) {
                Text(
                    stringResource(if (viewModel.busy) R.string.busy_applying else R.string.apply)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = { viewModel.restoreOriginal() },
                    modifier = Modifier.weight(1f),
                    enabled = !viewModel.busy
                ) {
                    Text(stringResource(R.string.restore))
                }
                OutlinedButton(
                    onClick = { showSaveDialog = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null)
                    Text(stringResource(R.string.save), modifier = Modifier.padding(start = 6.dp))
                }
            }

            NoteCard()
        }
    }

    if (showSaveDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text(stringResource(R.string.add_mac)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = saveLabel,
                        onValueChange = { saveLabel = it },
                        label = { Text(stringResource(R.string.label_hint)) },
                        singleLine = true
                    )
                    Text(
                        text = viewModel.macInput,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace)
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveMac(saveLabel, viewModel.macInput)
                    saveLabel = ""
                    showSaveDialog = false
                }) { Text(stringResource(R.string.add)) }
            },
            dismissButton = {
                OutlinedButton(onClick = { showSaveDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (showVendorDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showVendorDialog = false },
            title = { Text(stringResource(R.string.vendor_title)) },
            text = {
                Column(modifier = Modifier.heightIn(max = 440.dp)) {
                    OutlinedTextField(
                        value = viewModel.vendorQuery,
                        onValueChange = { viewModel.vendorQuery = it },
                        label = { Text(stringResource(R.string.vendor_search)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(modifier = Modifier.fillMaxWidth()) {
                        item {
                            TextButton(
                                onClick = {
                                    viewModel.selectVendor(null)
                                    showVendorDialog = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(stringResource(R.string.vendor_any))
                            }
                        }
                        items(viewModel.filteredVendors, key = { it.prefix }) { vendor ->
                            TextButton(
                                onClick = {
                                    viewModel.selectVendor(vendor)
                                    showVendorDialog = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "${vendor.name}  (${vendor.prefix})",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showVendorDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelSmall)
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace)
        )
    }
}

@Composable
private fun NoteCard() {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.note_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.note_body), style = MaterialTheme.typography.bodyMedium)
        }
    }
}
