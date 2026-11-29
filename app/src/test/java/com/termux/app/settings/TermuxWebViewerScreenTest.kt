package com.termux.app.settings

import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.termux.app.settings.screens.TermuxWebViewerScreen
import com.termux.app.settings.theme.ModernTermuxTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows

@RunWith(RobolectricTestRunner::class)
class TermuxWebViewerScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun findWebView(view: View): WebView? {
        if (view is WebView) return view
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                findWebView(view.getChildAt(i))?.let { return it }
            }
        }
        return null
    }

    @Test
    fun webViewerReusesClientsAndUpdatesStateWhenInitialUrlChangesWhileComposed() {
        var title by mutableStateOf("Docs")
        var url by mutableStateOf("https://termux.dev/docs")
        val firstOpens = mutableListOf<String>()
        val secondOpens = mutableListOf<String>()
        var openCallback by mutableStateOf<(String) -> Unit>({ firstOpens += it })
        var rootView: View? = null

        composeRule.setContent {
            rootView = LocalView.current
            ModernTermuxTheme {
                TermuxWebViewerScreen(
                    initialTitle = title,
                    initialUrl = url,
                    onBack = {},
                    onOpenInBrowser = openCallback,
                )
            }
        }

        val webView = rootView?.let(::findWebView)
        assertNotNull(webView)
        val shadowWebView = Shadows.shadowOf(webView!!)
        val initialWebViewClient = shadowWebView.webViewClient
        val initialWebChromeClient = shadowWebView.webChromeClient
        assertNotNull(initialWebViewClient)
        assertNotNull(initialWebChromeClient)
        assertEquals("https://termux.dev/docs", shadowWebView.lastLoadedUrl)
        composeRule.onNodeWithText("Docs").assertIsDisplayed()
        composeRule.onNodeWithText("termux.dev").assertIsDisplayed()

        // Drive progress mid-load and verify progress indicator appears
        composeRule.runOnIdle {
            initialWebChromeClient.onProgressChanged(webView, 45)
        }
        composeRule.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo(0.45f, 0f..1f)))
            .assertIsDisplayed()

        // Recompose with updated initialTitle, initialUrl, and onOpenInBrowser lambda
        composeRule.runOnIdle {
            title = "Modern Termux"
            url = "https://github.com/Furkan00487/modern-termux"
            openCallback = { secondOpens += it }
        }
        composeRule.waitForIdle()

        assertSame(initialWebViewClient, shadowWebView.webViewClient)
        assertSame(initialWebChromeClient, shadowWebView.webChromeClient)
        assertEquals("https://github.com/Furkan00487/modern-termux", shadowWebView.lastLoadedUrl)
        composeRule.onNodeWithText("Modern Termux").assertIsDisplayed()
        composeRule.onNodeWithText("github.com").assertIsDisplayed()
        composeRule.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo(0.45f, 0f..1f)))
            .assertDoesNotExist()

        // Callback updates propagate to latest Compose state & latest onOpenInBrowser lambda
        val navigatedUrl = "https://github.com/Furkan00487/modern-termux/issues"
        composeRule.runOnIdle {
            initialWebChromeClient.onReceivedTitle(webView, "GitHub Repo")
            initialWebViewClient.onPageStarted(webView, navigatedUrl, null)
            initialWebViewClient.onPageFinished(webView, navigatedUrl)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("GitHub Repo").assertIsDisplayed()
        composeRule.onNodeWithTag("web_open_in_browser").performClick()

        assertTrue(firstOpens.isEmpty())
        assertEquals(listOf(navigatedUrl), secondOpens)
    }
}
