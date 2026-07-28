package com.arena.wacompanion

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.arena.wacompanion.ui.AppViewModel
import com.arena.wacompanion.ui.CompanionRoot
import com.arena.wacompanion.ui.theme.CompanionTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val appViewModel: AppViewModel = viewModel()
            val settings by appViewModel.settings.collectAsStateWithLifecycle()
            LaunchedEffect(settings.blockScreenshots, settings.hideRecents) {
                // Android 13+ can suppress only the Recents snapshot. Older releases fall back to FLAG_SECURE.
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    setRecentsScreenshotEnabled(!settings.hideRecents)
                }
                val secureScreen = settings.blockScreenshots || (settings.hideRecents && Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU)
                if (secureScreen) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
            CompanionTheme(settings.themeMode, settings.dynamicColor) {
                CompanionRoot(appViewModel = appViewModel, activity = this@MainActivity)
            }
        }
    }
}
