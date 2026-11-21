package com.euthopiar.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import com.euthopiar.ui.theme.EuthopiarTheme
import com.euthopiar.ui.theme.GlassDefaults
import com.euthopiar.ui.theme.ShapeFull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-television-notouch")
class HeroCategoryBarTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun tvCategoryBar_dpadUpFromPlayEntersSelectedPill_rightAndCenterSwitchCategory_downReturnsPlay() {
        var latestSelected = 0
        composeTestRule.setContent {
            EuthopiarTheme {
                val categoryEntryRequester = remember { FocusRequester() }
                val playRequester = remember { FocusRequester() }
                var selectedIndex by remember { mutableIntStateOf(0) }

                LaunchedEffect(Unit) {
                    withFrameNanos { }
                    runCatching { playRequester.requestFocus() }
                }

                Column {
                    HeroCategoryBar(
                        options = listOf("All", "Movies", "TV Shows", "Trending"),
                        selectedIndex = selectedIndex,
                        onSelected = {
                            selectedIndex = it
                            latestSelected = it
                        },
                        hazeState = null,
                        entryFocusRequester = categoryEntryRequester,
                        downFocusRequester = playRequester
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier
                            .size(width = 120.dp, height = 44.dp)
                            .focusRequester(playRequester)
                            .focusProperties { up = categoryEntryRequester }
                            .tvClickable(
                                shape = ShapeFull,
                                onClick = {}
                            )
                    ) {
                        Text("Play")
                    }
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("All").assertIsDisplayed().assertIsSelected()
        composeTestRule.onNodeWithText("Movies").assertIsDisplayed().assertIsNotSelected()
        composeTestRule.onNodeWithText("Play").assertIsFocused()

        // Press Up from Play -> enters active category ("All")
        composeTestRule.onNodeWithText("Play").performKeyInput {
            pressKey(Key.DirectionUp)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("All").assertIsFocused()

        // Press Right -> focuses "Movies" without immediately thrashing selection
        composeTestRule.onNodeWithText("All").performKeyInput {
            pressKey(Key.DirectionRight)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Movies").assertIsFocused().assertIsNotSelected()

        // Press Center -> selects "Movies" while keeping focus on "Movies"
        composeTestRule.onNodeWithText("Movies").performKeyInput {
            pressKey(Key.DirectionCenter)
        }
        composeTestRule.waitForIdle()
        assertEquals(1, latestSelected)
        composeTestRule.onNodeWithText("Movies").assertIsSelected().assertIsFocused()

        // Press Down from "Movies" -> returns straight to Hero "Play"
        composeTestRule.onNodeWithText("Movies").performKeyInput {
            pressKey(Key.DirectionDown)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Play").assertIsFocused()
    }

    @Test
    fun tvCategoryBar_topNotchMode_anchorsTopCenterAndSwitchesSelection() {
        var latestSelected = 0
        composeTestRule.setContent {
            EuthopiarTheme {
                val entryRequester = remember { FocusRequester() }
                var selectedIndex by remember { mutableIntStateOf(0) }
                LaunchedEffect(Unit) {
                    withFrameNanos { }
                    runCatching { entryRequester.requestFocus() }
                }
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier.size(width = 960.dp, height = 120.dp)
                ) {
                    HeroCategoryBar(
                        options = listOf("All", "Movies", "TV Shows", "Trending"),
                        selectedIndex = selectedIndex,
                        onSelected = {
                            selectedIndex = it
                            latestSelected = it
                        },
                        hazeState = null,
                        isTopNotch = true,
                        entryFocusRequester = entryRequester,
                        modifier = Modifier.align(androidx.compose.ui.Alignment.TopCenter)
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        val allBounds = composeTestRule.onNodeWithText("All").fetchSemanticsNode().boundsInRoot
        assertEquals(0f, allBounds.top, 2f)
        composeTestRule.onNodeWithText("Trending").assertIsDisplayed()
        composeTestRule.onNodeWithText("All").assertIsFocused()

        // Left on first pill in top-notch mode stays clamped inside notch instead of warping
        composeTestRule.onNodeWithText("All").performKeyInput { pressKey(Key.DirectionLeft) }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("All").assertIsFocused()

        composeTestRule.onNodeWithText("All").performKeyInput { pressKey(Key.DirectionRight) }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Movies").performKeyInput { pressKey(Key.DirectionCenter) }
        composeTestRule.waitForIdle()
        assertEquals(1, latestSelected)
        composeTestRule.onNodeWithText("Movies").assertIsSelected()
    }

    @Test
    fun heroMoodGlassTint_preservesDarkObsidianContrastAcrossWarmAndCoolSwatches() {
        val baseObsidian = Color(0xFF090B12)
        val warmGoldMood = Color(0xFFE5A93B)
        val coolTealMood = Color(0xFF2CB8C7)

        val warmTint = GlassDefaults.resolveHeroMoodObsidianTint(
            moodColor = warmGoldMood,
            baseObsidian = baseObsidian,
            isAmoled = false,
            blendAmount = 0.56f
        )
        val coolTint = GlassDefaults.resolveHeroMoodObsidianTint(
            moodColor = coolTealMood,
            baseObsidian = baseObsidian,
            isAmoled = false,
            blendAmount = 0.56f
        )
        val amoledTint = GlassDefaults.resolveHeroMoodObsidianTint(
            moodColor = warmGoldMood,
            baseObsidian = Color(0xFF040507),
            isAmoled = true,
            blendAmount = 0.56f
        )

        assertNotEquals(baseObsidian, warmTint)
        assertNotEquals(warmTint, coolTint)

        val warmHsl = FloatArray(3)
        ColorUtils.colorToHSL(warmTint.toArgb(), warmHsl)
        val amoledHsl = FloatArray(3)
        ColorUtils.colorToHSL(amoledTint.toArgb(), amoledHsl)
        assertTrue("Standard mood obsidian lightness must stay dark", warmHsl[2] <= 0.25f)
        assertTrue("AMOLED mood obsidian must remain darker than standard", amoledHsl[2] < warmHsl[2])
        assertEquals(
            baseObsidian,
            GlassDefaults.resolveHeroMoodObsidianTint(Color.Unspecified, baseObsidian, false, 0.56f)
        )
    }
}
