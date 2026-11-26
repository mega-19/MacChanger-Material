package com.macchanger.material.ui

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.macchanger.material.BuildConfig
import com.macchanger.material.R
import com.macchanger.material.data.AppSettings
import com.macchanger.material.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    settings: AppSettings,
    onLocaleChanged: () -> Unit,
    onAbout: () -> Unit
) {
    val context = LocalContext.current
    var interfaceText by remember(settings.interfaceName) { mutableStateOf(settings.interfaceName) }
    var bootMacText by remember(settings.bootMac) { mutableStateOf(settings.bootMac) }
    var realMacText by remember(settings.realMac) { mutableStateOf(settings.realMac) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        TopAppBar(title = { Text(stringResource(R.string.settings_title)) })

        SettingsSection(stringResource(R.string.language)) {
            ChoiceChips(
                options = listOf(
                    "system" to stringResource(R.string.system),
                    "ar" to stringResource(R.string.arabic),
                    "en" to stringResource(R.string.english)
                ),
                selected = settings.language
            ) { value ->
                viewModel.setLanguage(value)
                onLocaleChanged()
            }
        }

        SettingsSection(stringResource(R.string.appearance)) {
            Text(stringResource(R.string.theme), style = MaterialTheme.typography.labelMedium)
            ChoiceChips(
                options = listOf(
                    "system" to stringResource(R.string.system),
                    "light" to stringResource(R.string.light),
                    "dark" to stringResource(R.string.dark)
                ),
                selected = settings.theme
            ) { viewModel.setTheme(it) }
            SwitchRow(
                label = stringResource(R.string.dynamic_color),
                checked = settings.dynamicColor,
                onCheckedChange = { viewModel.setDynamicColor(it) }
            )
        }

        SettingsSection(stringResource(R.string.network_interface)) {
            OutlinedTextField(
                value = interfaceText,
                onValueChange = {
                    interfaceText = it
                    if (it.isNotBlank()) viewModel.setInterface(it)
                },
                label = { Text(stringResource(R.string.interface_hint)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Button(onClick = { viewModel.detectInterface() }) {
                Text(stringResource(R.string.detect))
            }
        }

        SettingsSection(stringResource(R.string.auto_boot)) {
            SwitchRow(
                label = stringResource(R.string.auto_boot),
                checked = settings.autoApplyOnBoot,
                onCheckedChange = { viewModel.setAutoApplyOnBoot(it) }
            )
            OutlinedTextField(
                value = bootMacText,
                onValueChange = { bootMacText = it },
                label = { Text(stringResource(R.string.boot_mac)) },
                placeholder = { Text(stringResource(R.string.mac_hint)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { viewModel.setBootMac(bootMacText) }) {
                    Text(stringResource(R.string.save))
                }
                Button(onClick = { viewModel.setBootMac(viewModel.currentMac) }) {
                    Text(stringResource(R.string.use_current))
                }
            }
        }

        SettingsSection(stringResource(R.string.real_mac)) {
            OutlinedTextField(
                value = realMacText,
                onValueChange = { realMacText = it },
                label = { Text(stringResource(R.string.real_mac)) },
                placeholder = { Text(stringResource(R.string.mac_hint)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { viewModel.setRealMac(realMacText) }) {
                    Text(stringResource(R.string.save))
                }
                Button(onClick = { viewModel.setRealMac(viewModel.currentMac) }) {
                    Text(stringResource(R.string.use_current))
                }
            }
        }

        SettingsSection(stringResource(R.string.xposed_title)) {
            Text(
                text = stringResource(R.string.xposed_instructions),
                style = MaterialTheme.typography.bodyMedium
            )
            Button(onClick = { openLsposed(context) }) {
                Text(stringResource(R.string.open_lsposed))
            }
        }

        SettingsSection(stringResource(R.string.about)) {
            Card(onClick = onAbout, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Filled.Info, contentDescription = null)
                    Text(stringResource(R.string.about_title), style = MaterialTheme.typography.bodyLarge)
                }
            }
            Text(
                text = "${stringResource(R.string.version)} ${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun openLsposed(context: Context) {
    val intent = context.packageManager.getLaunchIntentForPackage("org.lsposed.manager")
    if (intent != null) {
        context.startActivity(intent)
    } else {
        Toast.makeText(context, R.string.lsposed_not_installed, Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary
        )
        content()
    }
}

@Composable
private fun ChoiceChips(
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (value, label) ->
            FilterChip(
                selected = value == selected,
                onClick = { onSelect(value) },
                label = { Text(label) }
            )
        }
    }
}

@Composable
private fun SwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
