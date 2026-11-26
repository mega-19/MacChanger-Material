package com.macchanger.material

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.macchanger.material.data.SettingsRepository
import com.macchanger.material.ui.App
import com.macchanger.material.ui.theme.MacChangerTheme
import com.macchanger.material.viewmodel.MainViewModel
import java.util.Locale

class MainActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        val base = newBase.applicationContext ?: newBase
        val language = SettingsRepository(base).state.value.language
        val context = if (language == "system") {
            newBase
        } else {
            val locale = Locale.forLanguageTag(language)
            Locale.setDefault(locale)
            val config = android.content.res.Configuration(newBase.resources.configuration)
            config.setLocale(locale)
            newBase.createConfigurationContext(config)
        }
        super.attachBaseContext(context)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val viewModel: MainViewModel = viewModel(
                factory = ViewModelProvider.AndroidViewModelFactory.getInstance(application)
            )
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            MacChangerTheme(settings) {
                App(viewModel, onLocaleChanged = { recreate() })
            }
        }
    }
}
