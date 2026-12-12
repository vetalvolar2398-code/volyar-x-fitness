package com.volyarx.fitness

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.lifecycleScope
import com.volyarx.fitness.ui.AppRoot
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val c = container
        // Keep the AppCompat per-app locale in sync with the language stored in settings.
        lifecycleScope.launch {
            c.settings.settings.map { it.language }.distinctUntilChanged().collect { lang ->
                val current = AppCompatDelegate.getApplicationLocales().toLanguageTags()
                if (!current.startsWith(lang.code)) AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(lang.code))
            }
        }
        lifecycleScope.launch { c.workoutController.restoreIfAny() }
        setContent { AppRoot(c) }
    }
}
