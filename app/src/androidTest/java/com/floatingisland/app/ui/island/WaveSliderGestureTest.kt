package com.floatingisland.app.ui.island

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Gesture checks for the shared WaveSlider (used by the music seek bar, brightness and volume). */
@RunWith(AndroidJUnit4::class)
class WaveSliderGestureTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun seekModeCommitsOnlyTheFinalFractionOnRelease() {
        val live = mutableStateListOf<Float>()
        val commits = mutableStateListOf<Float>()
        composeRule.setContent {
            Box(Modifier.size(300.dp)) {
                WaveSlider(
                    progress = 0.1f,
                    onProgressChange = { live.add(it) },
                    onProgressCommit = { commits.add(it) },
                    activeBrush = Brush.horizontalGradient(listOf(Color.White, Color.White)),
                    active = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("waveSlider"),
                )
            }
        }
        composeRule.onNodeWithTag("waveSlider").performTouchInput {
            swipe(
                start = Offset(width * 0.1f, center.y),
                end = Offset(width * 0.9f, center.y),
                durationMillis = 250L,
            )
        }
        composeRule.waitForIdle()
        assertTrue("live callback must stay silent while committing on release", live.isEmpty())
        assertEquals(1, commits.size)
        assertTrue("final fraction should follow the release position", commits.single() > 0.85f)
    }

    @Test
    fun liveModeStillReportsDuringDrag() {
        val live = mutableStateListOf<Float>()
        composeRule.setContent {
            Box(Modifier.size(300.dp)) {
                WaveSlider(
                    progress = 0.1f,
                    onProgressChange = { live.add(it) },
                    activeBrush = Brush.horizontalGradient(listOf(Color.White, Color.White)),
                    active = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("waveSlider"),
                )
            }
        }
        composeRule.onNodeWithTag("waveSlider").performTouchInput {
            swipe(
                start = Offset(width * 0.1f, center.y),
                end = Offset(width * 0.6f, center.y),
                durationMillis = 250L,
            )
        }
        composeRule.waitForIdle()
        assertTrue("live sliders update while dragging", live.size >= 2)
        assertTrue("final live sample follows the release position", live.last() > 0.5f)
    }
}
