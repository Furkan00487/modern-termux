package com.termux.app.settings

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import com.termux.app.settings.components.ExtraKeysConfigDialog
import com.termux.app.settings.components.buildExtraKeysConfigDescription
import com.termux.app.settings.theme.ModernTermuxTheme
import com.termux.shared.termux.TermuxConstants
import com.termux.x11.R as X11R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class SettingsDialogsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun buildExtraKeysConfigDescriptionPreservesEnglishSpansNewlinesAndDocsUrl() {
        val context = RuntimeEnvironment.getApplication()
        val rawText = context.resources.getText(X11R.string.extra_keys_config_desc)
        val annotated = buildExtraKeysConfigDescription(rawText)

        assertTrue(annotated.text.lines().size >= 10)
        assertTrue(annotated.text.contains("Modern Termux"))

        val links = annotated.getLinkAnnotations(0, annotated.length)
        assertEquals(1, links.size)
        assertEquals(
            TermuxConstants.TERMUX_LEGACY_WIKI_TOUCH_KEYBOARD_URL,
            (links.first().item as? LinkAnnotation.Url)?.url,
        )
        assertTrue(annotated.spanStyles.any { it.item.fontWeight == FontWeight.Bold })
        assertTrue(annotated.spanStyles.any { it.item.fontStyle == FontStyle.Italic })
    }

    @Test
    @Config(qualifiers = "tr")
    fun buildExtraKeysConfigDescriptionPreservesTurkishSpansNewlinesAndDocsUrl() {
        val context = RuntimeEnvironment.getApplication()
        val rawText = context.resources.getText(X11R.string.extra_keys_config_desc)
        val annotated = buildExtraKeysConfigDescription(rawText)

        assertTrue(annotated.text.lines().size >= 10)
        assertTrue(annotated.text.contains("Modern Termux"))

        val links = annotated.getLinkAnnotations(0, annotated.length)
        assertEquals(1, links.size)
        assertEquals(
            TermuxConstants.TERMUX_LEGACY_WIKI_TOUCH_KEYBOARD_URL,
            (links.first().item as? LinkAnnotation.Url)?.url,
        )
        assertTrue(annotated.spanStyles.any { it.item.fontWeight == FontWeight.Bold })
        assertTrue(annotated.spanStyles.any { it.item.fontStyle == FontStyle.Italic })
    }

    @Test
    fun buildExtraKeysConfigDescriptionConvertsRawHtmlNewlinesToLineBreaks() {
        val rawHtml = "Line 1\nLine 2 <b>META</b> <i>key</i> <a href=\"${TermuxConstants.TERMUX_DOCS_URL}\">here</a>"
        val annotated = buildExtraKeysConfigDescription(rawHtml)

        assertTrue(annotated.text.contains("Line 1\nLine 2"))
        val links = annotated.getLinkAnnotations(0, annotated.length)
        assertEquals(1, links.size)
        assertEquals(
            TermuxConstants.TERMUX_DOCS_URL,
            (links.first().item as? LinkAnnotation.Url)?.url,
        )
        assertTrue(annotated.spanStyles.any { it.item.fontWeight == FontWeight.Bold })
        assertTrue(annotated.spanStyles.any { it.item.fontStyle == FontStyle.Italic })
    }

    @Test
    fun extraKeysConfigDialogLinkClickUsesLocalUriHandlerByDefault() {
        val openedUris = mutableListOf<String>()
        val fakeUriHandler = object : UriHandler {
            override fun openUri(uri: String) {
                openedUris += uri
            }
        }

        composeRule.setContent {
            ModernTermuxTheme {
                CompositionLocalProvider(LocalUriHandler provides fakeUriHandler) {
                    ExtraKeysConfigDialog(
                        initialConfig = "[['ESC']]",
                        onSave = {},
                        onReset = {},
                        onDismiss = {},
                    )
                }
            }
        }

        composeRule.onNodeWithTag("extra_keys_config_desc")
            .performScrollTo()
            .assertIsDisplayed()
            .performFirstLinkClick {
                (it.item as? LinkAnnotation.Url)?.url == TermuxConstants.TERMUX_LEGACY_WIKI_TOUCH_KEYBOARD_URL
            }

        assertEquals(listOf(TermuxConstants.TERMUX_LEGACY_WIKI_TOUCH_KEYBOARD_URL), openedUris)
    }

    @Test
    fun extraKeysConfigDialogLinkClickPrefersOnOpenUrlWhenProvided() {
        val uriHandlerOpened = mutableListOf<String>()
        val callbackOpened = mutableListOf<String>()
        val fakeUriHandler = object : UriHandler {
            override fun openUri(uri: String) {
                uriHandlerOpened += uri
            }
        }

        composeRule.setContent {
            ModernTermuxTheme {
                CompositionLocalProvider(LocalUriHandler provides fakeUriHandler) {
                    ExtraKeysConfigDialog(
                        initialConfig = "[['ESC']]",
                        onSave = {},
                        onReset = {},
                        onDismiss = {},
                        onOpenUrl = { callbackOpened += it },
                    )
                }
            }
        }

        composeRule.onNodeWithTag("extra_keys_config_desc")
            .performScrollTo()
            .assertIsDisplayed()
            .performFirstLinkClick {
                (it.item as? LinkAnnotation.Url)?.url == TermuxConstants.TERMUX_LEGACY_WIKI_TOUCH_KEYBOARD_URL
            }

        assertEquals(listOf(TermuxConstants.TERMUX_LEGACY_WIKI_TOUCH_KEYBOARD_URL), callbackOpened)
        assertTrue(uriHandlerOpened.isEmpty())
    }
}
