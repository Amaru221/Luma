package com.floatingisland.app.ui.island

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.floatingisland.core.motion.IslandMotionTokens
import com.floatingisland.core.motion.SpringTokens
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * Owns every animated channel of the island. Nothing here knows about state-machine semantics: the stage
 * tells it where to go (expand / collapse / hide / pulse) and the renderer reads delayed travel values.
 *
 * All channels are Compose [Animatable]s driven by the same spring tokens the design doc specifies:
 * expand 380 / 0.80, collapse width 300 / 0.72, collapse height + radius 300 / 1.00.
 */
@Stable
class IslandStageController(
    initialCompactWidthDp: Float = 100f,
    initialExpandedHeightDp: Float = 204f,
    initialVisible: Boolean = false,
) {
    val widthTravel = Animatable(0f, 0.0005f)
    val heightTravel = Animatable(0f, 0.0005f)
    val radiusTravel = Animatable(0f, 0.0005f)
    val compactWidth = Animatable(initialCompactWidthDp, 0.05f)
    val expandedHeight = Animatable(initialExpandedHeightDp, 0.05f)
    /** Extra height of the stacked mini-cards shown under the active expanded card. */
    val stackExtra = Animatable(0f, 0.05f)
    val appear = Animatable(if (initialVisible) 1f else 0f, 0.0005f)
    val alertScale = Animatable(1f, 0.0005f)

    /** Lab scrub: when true, [scrubProgress] (0..1) overrides the live springs so every frame can be inspected. */
    var scrubbing by mutableStateOf(false)
    var scrubProgress by mutableFloatStateOf(0f)

    /** Travel override while the finger pulls the expanded card up (null when not dragging). */
    var dragTravel by mutableStateOf<Float?>(null)

    /** 1 = real time, 0.35 = slow motion (keeps damping ratio, scales stiffness). */
    var motionSpeed by mutableFloatStateOf(1f)

    /** Live-tunable springs used by the Lab. Defaults come straight from the shared motion tokens. */
    var expandSpring by mutableStateOf(IslandMotionTokens.Expand)
    var collapseWidthSpring by mutableStateOf(IslandMotionTokens.CollapseWidth)
    var collapseHeightSpring by mutableStateOf(IslandMotionTokens.CollapseHeight)

    fun effectiveTravel(): Float = when {
        scrubbing -> scrubProgress
        dragTravel != null -> dragTravel!!
        else -> heightTravel.value
    }

    fun effectiveWidthTravel(): Float = when {
        scrubbing -> scrubProgress
        dragTravel != null -> dragTravel!!
        else -> widthTravel.value
    }

    fun effectiveRadiusTravel(): Float = when {
        scrubbing -> scrubProgress
        dragTravel != null -> dragTravel!!
        else -> radiusTravel.value
    }

    /** Stacked mini-cards collapse out of the picture in scrub mode so the single-card morph stays readable. */
    fun effectiveStackExtra(): Float = if (scrubbing) 0f else stackExtra.value

    private fun spec(tokens: SpringTokens): SpringSpec<Float> {
        val speed = motionSpeed.coerceIn(0.2f, 2f)
        // Slower motion = lower natural frequency; damping ratio (and therefore overshoot) is preserved.
        return spring(
            dampingRatio = tokens.dampingRatio,
            stiffness = (tokens.stiffness / (speed * speed)).coerceAtLeast(1f),
        )
    }

    suspend fun animateExpand() = coroutineScope {
        val spec = spec(expandSpring)
        launch { widthTravel.animateTo(1f, spec) }
        launch { heightTravel.animateTo(1f, spec) }
        launch { radiusTravel.animateTo(1f, spec) }
    }

    suspend fun animateCollapse(
        widthTokens: SpringTokens = collapseWidthSpring,
        heightTokens: SpringTokens = collapseHeightSpring,
        target: Float = 0f,
    ) = coroutineScope {
        val widthSpec = spec(widthTokens)
        val heightSpec = spec(heightTokens)
        launch { widthTravel.animateTo(target, widthSpec) }
        launch { heightTravel.animateTo(target, heightSpec) }
        launch { radiusTravel.animateTo(target, heightSpec) }
    }

    suspend fun animateCompactWidth(targetDp: Float) {
        compactWidth.animateTo(targetDp, spec(IslandMotionTokens.ContentSwap))
    }

    suspend fun snapCompactWidth(targetDp: Float) {
        compactWidth.snapTo(targetDp)
    }

    suspend fun snapExpandedHeight(targetDp: Float) {
        expandedHeight.snapTo(targetDp)
    }

    suspend fun animateExpandedHeight(targetDp: Float) {
        expandedHeight.animateTo(targetDp, spec(expandSpring))
    }

    suspend fun animateStackExtra(targetDp: Float) {
        stackExtra.animateTo(targetDp, spec(expandSpring))
    }

    suspend fun snapStackExtra(targetDp: Float) {
        stackExtra.snapTo(targetDp)
    }

    suspend fun animateAppear(target: Float, tokens: SpringTokens = IslandMotionTokens.Appear) {
        appear.animateTo(target, spec(tokens))
    }

    suspend fun snapTravel(target: Float) {
        widthTravel.snapTo(target)
        heightTravel.snapTo(target)
        radiusTravel.snapTo(target)
    }

    suspend fun syncFromScrub(progress: Float) = snapTravel(progress.coerceIn(0f, 1f))

    suspend fun bounceAlert() {
        alertScale.snapTo(0.80f)
        alertScale.animateTo(1f, spec(IslandMotionTokens.AlertPulse))
    }

    suspend fun resetAlertScale() {
        alertScale.snapTo(1f)
    }

    /** Finger released before the dismiss threshold: settle back to expanded with a lively spring. */
    suspend fun releaseDragBackToExpanded() = coroutineScope {
        val current = dragTravel ?: return@coroutineScope
        widthTravel.snapTo(current)
        heightTravel.snapTo(current)
        radiusTravel.snapTo(current)
        dragTravel = null
        val spec = spec(IslandMotionTokens.DragCancel)
        launch { widthTravel.animateTo(1f, spec) }
        launch { heightTravel.animateTo(1f, spec) }
        launch { radiusTravel.animateTo(1f, spec) }
    }

    /** Finger released past the dismiss threshold: hand the current travel to the animatables before the intent. */
    suspend fun absorbDrag() {
        val current = dragTravel ?: return
        widthTravel.snapTo(current)
        heightTravel.snapTo(current)
        radiusTravel.snapTo(current)
        dragTravel = null
    }
}
