package com.macchanger.material.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.macchanger.material.R
import com.macchanger.material.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App(viewModel: MainViewModel, onLocaleChanged: () -> Unit) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showAbout by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    val message = viewModel.message
    val messageTextValue = message?.let { messageText(it) }
    LaunchedEffect(message?.id) {
        messageTextValue?.let { snackbarHostState.showSnackbar(it) }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0 && !showAbout,
                    onClick = { selectedTab = 0; showAbout = false },
                    icon = { Icon(Icons.Filled.Home, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_home)) }
                )
                NavigationBarItem(
                    selected = selectedTab == 1 && !showAbout,
                    onClick = { selectedTab = 1; showAbout = false },
                    icon = { Icon(Icons.Filled.List, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_saved)) }
                )
                NavigationBarItem(
                    selected = selectedTab == 2 && !showAbout,
                    onClick = { selectedTab = 2; showAbout = false },
                    icon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_scan)) }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_settings)) }
                )
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            when {
                showAbout -> AboutScreen(onBack = { showAbout = false })
                selectedTab == 0 -> HomeScreen(viewModel, settings)
                selectedTab == 1 -> SavedMacsScreen(
                    viewModel = viewModel,
                    settings = settings,
                    onUseMac = { address ->
                        viewModel.macInput = address
                        selectedTab = 0
                    }
                )
                selectedTab == 2 -> ScanScreen(
                    viewModel = viewModel,
                    onUseMac = { address ->
                        viewModel.macInput = address
                        viewModel.notifyCopied()
                        selectedTab = 0
                    }
                )
                else -> SettingsScreen(
                    viewModel = viewModel,
                    settings = settings,
                    onLocaleChanged = onLocaleChanged,
                    onAbout = { showAbout = true }
                )
            }
        }
    }
}
