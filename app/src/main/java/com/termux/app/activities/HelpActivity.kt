package com.termux.app.activities

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.termux.R
import com.termux.app.settings.screens.TermuxWebViewerScreen
import com.termux.app.settings.theme.ModernTermuxTheme
import com.termux.shared.interact.ShareUtils
import com.termux.shared.termux.TermuxConstants

/**
 * Material 3 Expressive Compose Help viewer displaying upstream Termux documentation.
 */
class HelpActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        super.onCreate(savedInstanceState)

        val helpTitle = getString(R.string.settings_about_docs_title)

        setContent {
            ModernTermuxTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    TermuxWebViewerScreen(
                        initialTitle = helpTitle,
                        initialUrl = TermuxConstants.TERMUX_DOCS_URL,
                        onBack = { finish() },
                        onOpenInBrowser = { targetUrl -> ShareUtils.openUrl(this, targetUrl) },
                    )
                }
            }
        }
    }
}
