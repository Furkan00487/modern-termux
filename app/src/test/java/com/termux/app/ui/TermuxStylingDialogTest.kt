package com.termux.app.ui

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.termux.R
import com.termux.app.settings.theme.ModernTermuxTheme
import com.termux.shared.termux.TermuxConstants
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], application = Application::class)
class TermuxStylingDialogTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun stylingNotInstalledDialogShowsDetailsAndInvokesInstallAndDismiss() {
        val context = RuntimeEnvironment.getApplication()
        var installed = false
        var dismissed = false

        composeRule.setContent {
            ModernTermuxTheme {
                StylingNotInstalledDialog(
                    onInstall = { installed = true },
                    onDismiss = { dismissed = true },
                )
            }
        }

        composeRule.onNodeWithTag("styling_not_installed_dialog").assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.action_style_terminal)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.error_styling_not_installed)).assertIsDisplayed()
        composeRule.onNodeWithText("f-droid.org • ${TermuxConstants.TERMUX_STYLING_PACKAGE_NAME}").assertIsDisplayed()

        composeRule.onNodeWithTag("styling_install_button").performClick()
        composeRule.waitForIdle()
        assertTrue(installed)

        composeRule.onNodeWithTag("styling_cancel_button").performClick()
        composeRule.waitForIdle()
        assertTrue(dismissed)
    }
}
