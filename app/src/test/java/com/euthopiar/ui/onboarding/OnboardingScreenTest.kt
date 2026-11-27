package com.euthopiar.ui.onboarding

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import com.euthopiar.data.profile.UserProfile
import com.euthopiar.data.profile.hashPin
import com.euthopiar.ui.profile.DetroitProfileUnlockDialog
import com.euthopiar.ui.profile.PinCreatorDialog
import com.euthopiar.ui.theme.EuthopiarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-television-notouch")
class OnboardingScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun tvOnboarding_fullThreeStepFlow_dpadFocusAndLiveAppearance() {
        var completed = false
        composeTestRule.setContent {
            EuthopiarTheme {
                OnboardingScreen(onComplete = { completed = true })
            }
        }
        composeTestRule.waitForIdle()

        // Step 1: Welcome TV hero split screen, primary white CTA focused for D-pad Enter
        composeTestRule.onNodeWithText("Your private\ncinema.").assertIsDisplayed()
        composeTestRule.onNodeWithText("Sign in with Google").assertIsDisplayed()
        composeTestRule.onNodeWithText("Continue as Guest")
            .assertIsDisplayed()
            .assertIsFocused()

        // Activate primary pill with D-pad Center
        composeTestRule.onNodeWithText("Continue as Guest").performKeyInput {
            pressKey(Key.DirectionCenter)
        }
        composeTestRule.waitForIdle()

        // Step 2: Profile Studio with Back, Name validation, inline Role pills (default Master), PIN lock
        composeTestRule.onNodeWithText("Back").assertIsDisplayed().assertIsNotFocused()
        composeTestRule.onNodeWithContentDescription("Edit profile name").assertIsFocused()
        composeTestRule.onNodeWithText("Your profile.").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Master").assertCountEquals(2)
        composeTestRule.onNode(hasText("Master") and hasClickAction()).assertIsDisplayed()
        composeTestRule.onNodeWithText("Kids profile").assertDoesNotExist()
        composeTestRule.onNodeWithText("PIN lock").assertIsDisplayed()

        // Trying Continue without a name displays inline validation error cleanly
        composeTestRule.onNodeWithText("Continue").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Enter a profile name to continue").assertIsDisplayed()

        // Enter profile name (click TV edit wrapper first so D-pad doesn't trap Gboard) and advance to Step 3
        composeTestRule.onNodeWithContentDescription("Edit profile name").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNode(hasSetTextAction()).performTextInput("Alex")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Continue").performClick()
        composeTestRule.waitForIdle()

        // Step 3: Customize TV Studio with live OLED Pure Black <-> Ambient Dark toggle & Enter Euthopiar
        composeTestRule.onNodeWithText("Back").assertIsNotFocused()
        composeTestRule.onNode(hasText("OLED Pure Black") and hasClickAction()).assertIsFocused()
        composeTestRule.onNodeWithText("Make it yours.").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("OLED Pure Black").assertCountEquals(2)

        composeTestRule.onNode(hasText("Ambient Dark") and hasClickAction()).assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithText("Ambient Dark").assertCountEquals(2)

        composeTestRule.onNode(hasText("OLED Pure Black") and hasClickAction()).assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithText("OLED Pure Black").assertCountEquals(2)

        composeTestRule.onNodeWithText("Balanced").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Enter Euthopiar").assertIsDisplayed().performClick()
        composeTestRule.waitUntil(timeoutMillis = 5000L) { completed }
        assertTrue("Onboarding completion callback should be invoked", completed)
    }

    @Test
    fun pinCreatorDialog_supportsTvRemoteDigitsAndConfirmation() {
        var confirmedPin: String? = null
        composeTestRule.setContent {
            EuthopiarTheme {
                PinCreatorDialog(
                    onDismissRequest = {},
                    onPinConfirmed = { confirmedPin = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Set 4-Digit PIN").assertIsDisplayed()
        composeTestRule.onNodeWithText("1").assertIsFocused().performKeyInput {
            pressKey(Key.One)
            pressKey(Key.Two)
            pressKey(Key.Three)
            pressKey(Key.Four)
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Confirm PIN").assertIsDisplayed()
        composeTestRule.onNodeWithText("1").performKeyInput {
            pressKey(Key.One)
            pressKey(Key.Two)
            pressKey(Key.Three)
            pressKey(Key.Four)
        }
        composeTestRule.waitForIdle()

        assertEquals("1234", confirmedPin)
    }

    @Test
    fun profileUnlockDialog_focusesDigitOneImmediately_andUnlocksViaRemoteKeys() {
        var unlocked = false
        val profile = UserProfile(
            name = "Alex",
            isLocked = true,
            pinHash = hashPin("1234"),
        )
        composeTestRule.setContent {
            EuthopiarTheme {
                DetroitProfileUnlockDialog(
                    profile = profile,
                    onDismissRequest = {},
                    onUnlocked = { unlocked = true },
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Alex").assertIsDisplayed()
        composeTestRule.onNodeWithText("1").assertIsFocused().performKeyInput {
            pressKey(Key.One)
            pressKey(Key.Two)
            pressKey(Key.Three)
            pressKey(Key.Four)
        }
        composeTestRule.waitForIdle()

        assertTrue("Profile should unlock immediately on 4 remote digit presses", unlocked)
    }

    @Test
    fun profileUnlockDialog_switchProfileAndCancelPills_remainDpadReachable() {
        var switched = false
        var dismissed = false
        val profile = UserProfile(
            name = "Alex",
            isLocked = true,
            pinHash = hashPin("1234"),
        )
        composeTestRule.setContent {
            EuthopiarTheme {
                DetroitProfileUnlockDialog(
                    profile = profile,
                    onDismissRequest = { dismissed = true },
                    onUnlocked = {},
                    onSwitchProfileClick = { switched = true },
                )
            }
        }
        composeTestRule.waitForIdle()

        val switchProfilePill = composeTestRule.onNode(hasText("Switch Profile") and hasClickAction())
        switchProfilePill
            .assertIsDisplayed()
            .performSemanticsAction(SemanticsActions.RequestFocus)
        composeTestRule.waitForIdle()
        switchProfilePill
            .assertIsFocused()
            .performKeyInput {
                pressKey(Key.DirectionCenter)
            }
        composeTestRule.waitForIdle()
        assertTrue("Switch Profile glass-to-white pill should trigger callback", switched)

        val cancelPill = composeTestRule.onNode(hasText("Cancel") and hasClickAction())
        cancelPill
            .assertIsDisplayed()
            .performSemanticsAction(SemanticsActions.RequestFocus)
        composeTestRule.waitForIdle()
        cancelPill
            .assertIsFocused()
            .performKeyInput {
                pressKey(Key.DirectionCenter)
            }
        composeTestRule.waitUntil(timeoutMillis = 3000L) { dismissed }
        assertTrue("Cancel glass-to-white pill should dismiss dialog", dismissed)
    }

    @Test
    fun tvOnboarding_step2_clearNameAndBackFocusMemory_neverDropFocus() {
        composeTestRule.setContent {
            EuthopiarTheme {
                OnboardingScreen(onComplete = {})
            }
        }
        composeTestRule.waitForIdle()

        // Advance to Step 2 (Profile Studio)
        composeTestRule.onNodeWithText("Continue as Guest").performKeyInput {
            pressKey(Key.DirectionCenter)
        }
        composeTestRule.waitForIdle()

        // Up from Profile name reaches Header Back; Down returns to Profile name
        composeTestRule.onNodeWithContentDescription("Edit profile name")
            .assertIsFocused()
            .performKeyInput { pressKey(Key.DirectionUp) }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Back")
            .assertIsFocused()
            .performKeyInput { pressKey(Key.DirectionDown) }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Edit profile name").assertIsFocused()

        // Enter text, exit editing, click Clear button -> focus must return cleanly to Profile name
        composeTestRule.onNodeWithContentDescription("Edit profile name").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNode(hasSetTextAction()).performTextInput("Alex")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Clear name").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Edit profile name").assertIsFocused()
    }

    @Test
    fun pinCreatorDialog_clearTileAndFooterRouting_preserveFocusMemory() {
        composeTestRule.setContent {
            EuthopiarTheme {
                PinCreatorDialog(
                    onDismissRequest = {},
                    onPinConfirmed = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Step 1 of 2").assertIsDisplayed()
        // Left from "1" jumps to Cancel; Right from Cancel returns to "1"
        composeTestRule.onNodeWithText("1")
            .assertIsFocused()
            .performKeyInput { pressKey(Key.DirectionLeft) }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Cancel")
            .assertIsFocused()
            .performKeyInput { pressKey(Key.DirectionRight) }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("1").assertIsFocused()

        // Enter a digit so Clear appears, click Clear -> focus stays cleanly on "1" (no focus drop)
        composeTestRule.onNodeWithText("1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Clear").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("1").assertIsFocused()
    }
}
