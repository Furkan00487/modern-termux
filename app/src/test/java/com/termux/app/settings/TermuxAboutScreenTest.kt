package com.termux.app.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.termux.BuildConfig
import com.termux.R
import com.termux.app.activities.SettingsActivity
import com.termux.app.activities.SettingsSection
import com.termux.app.settings.data.SearchControlType
import com.termux.app.settings.data.SettingsSearchIndex
import com.termux.app.settings.data.TermuxSettingsRepository
import com.termux.app.settings.data.TermuxSettingsUiState
import com.termux.app.settings.data.X11SettingsUiState
import com.termux.app.settings.navigation.SettingsNavHost
import com.termux.app.settings.navigation.SettingsRoute
import com.termux.app.settings.screens.TermuxAboutScreen
import com.termux.app.settings.screens.TermuxWebViewerScreen
import com.termux.app.settings.theme.ModernTermuxTheme
import com.termux.shared.termux.TermuxConstants
import com.termux.shared.termux.TermuxUtils
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class TermuxAboutScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun searchIndexRoutesAboutToComposeScreen() {
        val context = RuntimeEnvironment.getApplication()
        val entry = SettingsSearchIndex.search(
            query = "about",
            context = context,
            termux = TermuxSettingsUiState(showDonate = false),
            x11 = X11SettingsUiState(),
        ).firstOrNull { it.key == "about" }

        assertNotNull(entry)
        assertEquals(SettingsRoute.TermuxAbout, entry?.targetRoute)
        assertEquals(SearchControlType.NAVIGATION, entry?.controlType)
    }

    @Test
    fun aboutScreenShowsHeroSystemReportDialogAndClearUpstreamLabels() {
        val context = RuntimeEnvironment.getApplication()
        composeRule.setContent {
            ModernTermuxTheme {
                SettingsNavHost(
                    launchTarget = SettingsActivity.SettingsLaunchTarget(
                        section = SettingsSection.TERMUX,
                        subscreen = null,
                        displayId = 0,
                    ),
                    onNavigateUp = {},
                )
            }
        }

        composeRule.onNodeWithTag("cat_termux_about")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()

        composeRule.onNodeWithTag("about_hero_card").assertIsDisplayed()
        composeRule.onNodeWithTag("about_hero_logo", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("about_screen_list")
            .performScrollToNode(hasTestTag("about_view_system_report"))
        composeRule.onNodeWithTag("about_view_system_report").assertIsDisplayed()

        composeRule.onNodeWithTag("about_screen_list")
            .performScrollToNode(hasTestTag("about_report_issue"))
        composeRule.onNodeWithTag("about_report_issue").assertIsDisplayed()
        composeRule.onNodeWithText(
            context.getString(R.string.settings_about_report_issue, TermuxConstants.MODERN_TERMUX_VARIANT_NAME),
        ).assertIsDisplayed()

        composeRule.onNodeWithTag("about_screen_list")
            .performScrollToNode(hasTestTag("about_docs_link"))
        composeRule.onNodeWithTag("about_docs_link").assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.settings_about_docs_title))
            .assertIsDisplayed()

        composeRule.onNodeWithTag("about_screen_list")
            .performScrollToNode(hasTestTag("about_legacy_wiki_link"))
        composeRule.onNodeWithTag("about_legacy_wiki_link").assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.settings_about_legacy_wiki_title))
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.settings_about_legacy_wiki_summary))
            .assertIsDisplayed()

        composeRule.onNodeWithTag("about_screen_list")
            .performScrollToNode(hasTestTag("about_packages_wiki_link"))
        composeRule.onNodeWithTag("about_packages_wiki_link").assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.settings_about_packages_wiki_title))
            .assertIsDisplayed()

        composeRule.onNodeWithTag("about_screen_list")
            .performScrollToNode(hasTestTag("about_upstream_issues_link"))
        composeRule.onNodeWithTag("about_upstream_issues_link").assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.settings_about_upstream_issues_title))
            .assertIsDisplayed()

        composeRule.onNodeWithTag("about_screen_list")
            .performScrollToNode(hasTestTag("about_view_system_report"))
        composeRule.onNodeWithTag("about_view_system_report").performClick()
        composeRule.onNodeWithTag("about_system_report_dialog").assertIsDisplayed()
    }

    @Test
    fun webViewerDisplaysTopRightOpenInBrowserAction() {
        val targetUrl = TermuxConstants.TERMUX_GITHUB_ISSUES_REPO_URL
        var openedExternally: String? = null

        composeRule.setContent {
            ModernTermuxTheme {
                TermuxWebViewerScreen(
                    initialTitle = "Termux Issues (Upstream)",
                    initialUrl = targetUrl,
                    onBack = {},
                    onOpenInBrowser = { openedExternally = it },
                )
            }
        }

        composeRule.onNodeWithTag("web_viewer_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("web_back_button").assertIsDisplayed()
        composeRule.onNodeWithTag("web_open_in_browser")
            .assertIsDisplayed()
            .performClick()

        assertEquals(targetUrl, openedExternally)
    }

    @Test
    fun aboutScreenResolvesActiveIssueAndSiblingProjectLinksWithoutPlaceholders() {
        val context = RuntimeEnvironment.getApplication()
        val repo = TermuxSettingsRepository(context)
        val openedLinks = mutableListOf<Pair<String, String>>()

        composeRule.setContent {
            ModernTermuxTheme {
                TermuxAboutScreen(
                    termuxState = TermuxSettingsUiState(),
                    showBackButton = true,
                    onBack = {},
                    onLoadAboutInfo = { repo.loadAboutInfo(context) },
                    onOpenUrl = { title, url -> openedLinks += title to url },
                    onNavigateToDetail = {},
                    onCopyText = {},
                    onShareReport = {},
                )
            }
        }

        val activeShortPath = TermuxConstants.MODERN_TERMUX_GITHUB_REPO_URL.removePrefix("https://")
        val activeSummary = context.getString(R.string.settings_about_active_repo_summary, activeShortPath)
        val issueTitle = context.getString(R.string.settings_about_report_issue, TermuxConstants.MODERN_TERMUX_VARIANT_NAME)
        val issueShortPath = TermuxConstants.MODERN_TERMUX_GITHUB_ISSUES_REPO_URL.removePrefix("https://")
        val issueSummary = context.getString(R.string.settings_about_report_issue_summary, issueShortPath)

        assertTrue(activeSummary.isNotBlank())
        assertTrue(issueTitle.isNotBlank())
        assertTrue(issueSummary.isNotBlank())

        composeRule.onNodeWithTag("about_screen_list")
            .performScrollToNode(hasTestTag("about_active_repo"))
        composeRule.onNodeWithTag("about_active_repo")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeRule.onNodeWithText(activeSummary).assertIsDisplayed()

        composeRule.onNodeWithTag("about_report_issue")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeRule.onNodeWithText(issueSummary).assertIsDisplayed()

        val siblings = TermuxUtils.getSiblingModernTermuxRepos()
        assertEquals(3, siblings.size)
        val expectedPairs = mutableListOf(
            TermuxConstants.MODERN_TERMUX_VARIANT_NAME to TermuxConstants.MODERN_TERMUX_GITHUB_REPO_URL,
            issueTitle to TermuxConstants.MODERN_TERMUX_GITHUB_ISSUES_REPO_URL,
        )
        siblings.forEach { sibling ->
            val siblingShortPath = sibling.url.removePrefix("https://")
            val siblingSummary = context.getString(R.string.settings_about_sibling_repo_summary, siblingShortPath)
            assertTrue(sibling.name.isNotBlank())
            assertTrue(siblingSummary.isNotBlank())
            composeRule.onNode(hasText(sibling.name) and hasText(siblingSummary))
                .performScrollTo()
                .assertIsDisplayed()
                .performClick()
            expectedPairs += sibling.name to sibling.url
        }

        assertEquals(expectedPairs, openedLinks)
        assertFalse(openedLinks.any { (title, url) -> title.isBlank() || url.isBlank() })
    }

    @Test
    fun settingsRepositoryLoadAboutInfoDelegatesToSharedHelper() {
        val context = RuntimeEnvironment.getApplication()
        val info = runBlocking { TermuxSettingsRepository(context).loadAboutInfo(context) }

        assertEquals(TermuxConstants.MODERN_TERMUX_VARIANT_NAME, info.variantName)
        assertEquals(context.packageName, info.packageName)
        assertTrue(info.versionName.isNotBlank())
        assertTrue(info.versionCode.isNotBlank())
        assertTrue(BuildConfig.VERSION_NAME.isNotBlank())
        assertTrue(info.markdownReport.contains(TermuxConstants.MODERN_TERMUX_VARIANT_NAME))
    }
}
