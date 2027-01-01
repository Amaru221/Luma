package com.floatingisland.app.ui.island

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import com.floatingisland.app.ui.rememberThrottledPhase
import com.floatingisland.app.ui.theme.LocalIslandSettings
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.withTimeoutOrNull
import com.floatingisland.app.data.PillStyle
import com.floatingisland.app.data.cameraHoleActive
import com.floatingisland.app.data.pillCustomKey
import com.floatingisland.app.data.resolvedEntranceColor
import com.floatingisland.app.data.resolvedEntranceEffect
import com.floatingisland.app.ui.theme.IslandColors
import com.floatingisland.app.ui.theme.LocalIslandPalette
import com.floatingisland.core.machine.DismissTarget
import com.floatingisland.core.machine.IslandIntent
import com.floatingisland.core.machine.IslandState
import com.floatingisland.core.machine.SwipeDirection
import com.floatingisland.core.model.AlertIcon
import com.floatingisland.core.model.AppDrawerItem
import com.floatingisland.core.model.CallItem
import com.floatingisland.core.model.ChargingItem
import com.floatingisland.core.model.IdleItem
import com.floatingisland.core.model.IslandAlert
import com.floatingisland.core.model.IslandItem
import com.floatingisland.core.model.NoticeItem
import com.floatingisland.core.model.NotificationItem
import com.floatingisland.core.model.TailscaleItem
import com.floatingisland.core.motion.IslandDimens
import com.floatingisland.core.motion.IslandMotionTokens
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Stateless renderer of the island. It knows nothing about services or data sources: it receives an
 * [IslandState], animates through [IslandStageController] and reports user intent back through [onIntent].
 *
 * Layout contract:
 *  - the shell is a single clipped rounded box whose width/height/radius are read inside layout/draw lambdas
 *    (zero recomposition per frame);
 *  - the compact pill and the expanded card are laid out once at their final size and clipped by the shell,
 *    so text never reflows while morphing;
 *  - the Lab can override the travel (0 = compact, 1 = expanded) for frame-by-frame inspection.
 */
@Composable
fun IslandStage(
    state: IslandState,
    controller: IslandStageController,
    screenWidthDp: Float,
    onIntent: (IslandIntent) -> Unit,
    modifier: Modifier = Modifier,
    topMarginDp: Float = IslandDimens.TOP_MARGIN,
    interactive: Boolean = true,
    callbacks: IslandCallbacks = IslandCallbacks(),
    hapticsEnabled: Boolean = true,
    /**
     * Only one stage may drive the shared motion controller at a time. In the dual-window overlay the
     * fullscreen window animates while the card/alert/morph is on stage and the compact window animates
     * only for the steady compact pill; otherwise two LaunchedEffects fight over the same Animatable
     * channels (width/height out of sync -> a tall dark square during the collapse).
     */
    drivesMotion: Boolean = true,
    /**
     * Shade-close unfold. [revealGeneration] is bumped by the overlay session when the compact pill comes
     * back after the notification shade (or hidden system bars) goes away; the first stage composition
     * that sees the new generation and is allowed by [claimReveal] plays the pill deploying from the
     * centre (front camera) to both sides. The animation value is read only inside the shell
     * graphicsLayer (layer phase: zero recomposition / relayout per frame). The defaults (generation 0,
     * never claimed) keep every other caller — Demo, Lab, goldens — completely unchanged.
     */
    revealGeneration: Int = 0,
    claimReveal: (Int) -> Boolean = { false },
    /**
     * Compact overlay window: the window itself is already positioned on screen, so the stage always
     * draws the capsule centred/top inside it instead of applying the user's screen anchors again.
     */
    ignoreAnchors: Boolean = false,
) {
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val expandedWidthDp = IslandDimens.expandedWidth(screenWidthDp)
    val fallback = remember { IdleItem() }
    val scrubbing = controller.scrubbing

    // Shade-close unfold of the compact pill (0 = thin slit at the camera, 1 = full capsule). Runs here
    // because the composition's frame clock drives the Animatable; the value is only read in the shell
    // graphicsLayer, so the animation never recomposes. The reveal generation is claimed synchronously on
    // the first composition so a freshly attached window already starts as the centre slit (no single
    // full-pill frame before LaunchedEffect gets to run).
    val claimedOnEnter = remember { revealGeneration > 0 && claimReveal(revealGeneration) }
    val shadeReveal = remember { Animatable(if (claimedOnEnter) 0f else 1f) }
    var animatedRevealGeneration by remember { mutableIntStateOf(if (claimedOnEnter) revealGeneration else 0) }
    LaunchedEffect(revealGeneration) {
        val animate = when {
            revealGeneration <= 0 -> false
            revealGeneration == animatedRevealGeneration -> true
            else -> claimReveal(revealGeneration).also { if (it) animatedRevealGeneration = revealGeneration }
        }
        if (animate) {
            if (shadeReveal.value > 0f) shadeReveal.snapTo(0f)
            shadeReveal.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = 380f))
        }
    }

    // Camera hole fit: when enabled the capsule wraps the calibrated front-camera hole, compact content
    // is laid out on the two wings and expanded cards stay full-bleed from the top while only their
    // content is inset below the hole (no black strip).
    val settings = LocalIslandSettings.current
    val glassStyle = settings.pillStyle == PillStyle.LiquidGlass
    // The hole fit stays active wherever the pill is moved (arrows), so it can match cameras anywhere.
    val holeEnabled = settings.cameraHoleActive
    val holeWidthDp = settings.normalizedCameraHoleWidthDp
    val holeHeightDp = settings.normalizedCameraHoleHeightDp
    // Free displacement from the top-centre position (movement arrows); compact window already positioned.
    val stageOffsetXDp = if (ignoreAnchors) 0f else settings.normalizedIslandOffsetXDp
    val stageOffsetYDp = if (ignoreAnchors) 0f else settings.normalizedIslandOffsetYDp
    // Compact capsule size: Auto = content/hole-aware; custom width/height (clamped to safe minimums).
    val compactHeightDp = IslandDimens.pillHeightFor(holeEnabled, holeHeightDp, settings.normalizedPillHeightDp)
    val compactRadiusDp = IslandDimens.pillRadiusFor(compactHeightDp)
    // Expanded card content clears the hole: base card padding + this inset starts below the hole bottom.
    val cardTopInsetDp = if (holeEnabled) IslandDimens.cardHoleTopInset(holeHeightDp, compactHeightDp) else 0f
    val compactWidthFor: (IslandItem) -> Float = { item ->
        IslandDimens.pillWidthFor(
            item = item,
            holeEnabled = holeEnabled,
            holeWidthDp = holeWidthDp,
            customWidthDp = settings.normalizedPillWidthDp,
            screenWidthDp = screenWidthDp,
        )
    }
    val alertWidthFor: (String) -> Float = { title ->
        // Keep 8 dp of air on each side: long titles ellipsize inside the wings instead of overflowing.
        val maxAlertWidthDp = (screenWidthDp - 16f).coerceAtLeast(90f)
        if (holeEnabled) {
            IslandDimens.alertWidthWithHole(title, holeWidthDp, maxAlertWidthDp)
        } else {
            minOf(IslandDimens.alertWidth(title), maxAlertWidthDp)
        }
    }
    val expandedHeightFor: (IslandItem) -> Float = { item ->
        IslandDimens.expandedHeight(item) + cardTopInsetDp
    }

    // Horizontal swipe feedback on the compact pill: the capsule follows the finger a little while
    // dragging (state read only inside graphicsLayer, so dragging never recomposes) and springs back.
    val density = LocalDensity.current
    val pillDragLimitPx = with(density) { 18.dp.toPx() }
    var pillDragTarget by remember { mutableFloatStateOf(0f) }
    val pillShift: State<Float> = animateFloatAsState(
        targetValue = pillDragTarget,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 1200f),
        label = "pillShift",
    )

    val pillItem: IslandItem? = when (state) {
        IslandState.Hidden -> null
        is IslandState.Compact -> state.active
        is IslandState.Expanded -> state.active
        is IslandState.Alert -> state.previous ?: fallback
        is IslandState.Dismissing -> state.nextActive ?: state.active
    }?.let { if (state is IslandState.Hidden) null else it } ?: if (scrubbing) fallback else null

    val cardItem: IslandItem? = when (state) {
        IslandState.Hidden -> null
        is IslandState.Compact -> if (scrubbing) state.active else null
        is IslandState.Expanded -> state.active
        is IslandState.Alert -> state.previous
        is IslandState.Dismissing -> state.active
    } ?: if (scrubbing) fallback else null

    val alert: IslandAlert? = (state as? IslandState.Alert)?.alert

    // Green charging contour (0..1 = battery %): only while the shell shows charging content, i.e. the
    // charging pill/card exists (or its alert pulse is on top of it). Null otherwise -> nothing animates.
    val chargingRingProgress: Float? = when (val s = state) {
        IslandState.Hidden -> null
        is IslandState.Compact -> (s.active as? ChargingItem)?.takeIf { it.isCharging }?.percent?.let { it / 100f }
        is IslandState.Expanded -> (s.active as? ChargingItem)?.takeIf { it.isCharging }?.percent?.let { it / 100f }
        is IslandState.Alert -> (s.previous as? ChargingItem)?.takeIf { it.isCharging }?.percent?.let { it / 100f }
        is IslandState.Dismissing -> if (s.target == DismissTarget.Hidden) {
            null
        } else {
            ((s.nextActive ?: s.active) as? ChargingItem)?.takeIf { it.isCharging }?.percent?.let { it / 100f }
        }
    }

    val visualKey = when (state) {
        IslandState.Hidden -> "hidden"
        is IslandState.Compact -> {
            // Include the Tailscale loading transition so the compact width animates to/from the wider
            // loading label; payload-only updates keep the same visual key.
            val pendingSuffix = (state.active as? TailscaleItem)?.pending?.let { ":$it" }.orEmpty()
            "compact:${state.active.key}$pendingSuffix"
        }
        is IslandState.Expanded -> "expanded:${state.active.key}:${state.queue.joinToString(",") { it.key }}"
        is IslandState.Alert -> "alert:${state.alert.contentKey}"
        is IslandState.Dismissing -> "dismissing:${state.target}:${state.active?.key}:${state.nextActive?.key}"
    }

    // Entrance flourish: each pill can override the global Home choice with its own effect and tint.
    // It replays when an alert pulse or a card comes on stage; payload refreshes keep the same key,
    // so timers/seek never restart the effect. With Automatic colour the accent follows the alert's own
    // colour (or the theme primary for cards); an explicit colour tints the whole flourish, except
    // Vice City which always keeps its fixed sunset palette.
    val palette = LocalIslandPalette.current
    val effectTrigger: String? = when (val s = state) {
        // Include the previous item key so returning from an alert to the same compact pill can be
        // recognised as a hand-back (no second entrance flourish).
        is IslandState.Alert -> "alert:${s.alert.contentKey}|${s.previous?.key.orEmpty()}"
        is IslandState.Expanded -> "expanded:${s.active.key}"
        // Phase 1: notifications/messages, incoming calls and charger connection announce themselves on
        // the main compact pill (the secondary alert pulse is gone); their serial bumps on each new event.
        is IslandState.Compact -> {
            val item = s.active
            val nonce = when (item) {
                is NotificationItem -> item.entranceNonce
                is CallItem -> item.entranceNonce
                is ChargingItem -> item.entranceNonce
                is NoticeItem -> item.entranceNonce
                else -> 0L
            }
            if (nonce > 0L) "compact:${item.key}:$nonce" else null
        }
        else -> null
    }
    val effectPillKey: String? = when (val s = state) {
        is IslandState.Alert -> alertPillCustomKey(s.alert, settings)
        is IslandState.Expanded -> s.active.pillCustomKey()
        is IslandState.Compact -> when (val item = s.active) {
            is NoticeItem -> alertPillCustomKey(item.alert, settings)
            else -> item.pillCustomKey()
        }
        else -> null
    }
    val effect: com.floatingisland.app.data.EntranceEffect = settings.resolvedEntranceEffect(effectPillKey)
    val effectColorChoice = settings.resolvedEntranceColor(effectPillKey)
    val effectAccent: Color = when (val s = state) {
        is IslandState.Alert -> Color(s.alert.accent)
        is IslandState.Compact -> itemEntranceAccent(s.active, palette.primary)
        else -> palette.primary
    }
    val effectColors = entranceEffectColors(
        effect = effect,
        accent = effectAccent,
        primary = palette.primary,
        secondary = palette.secondary,
        tertiary = palette.tertiary,
        colorChoice = effectColorChoice,
    )
    val glassAccent: Color? = (state as? IslandState.Alert)?.alert?.let { Color(it.accent) }

    // Orchestrates the motion channels for every state change. Content payload updates (same visualKey) do not
    // restart it, so ticking timers or seek updates never interrupt an animation.
    LaunchedEffect(visualKey, scrubbing, holeEnabled, holeWidthDp, holeHeightDp, settings.pillWidthDp, settings.pillHeightDp, drivesMotion) {
        if (scrubbing || !drivesMotion) return@LaunchedEffect
        when (val s = state) {
            IslandState.Hidden -> controller.animateAppear(0f, IslandMotionTokens.Disappear)

            is IslandState.Compact -> {
                launch { controller.animateCompactWidth(compactWidthFor(s.active)) }
                launch { controller.animateAppear(1f) }
                launch { controller.resetAlertScale() }
                launch { controller.animateStackExtra(0f) }
                controller.animateCollapse()
            }

            is IslandState.Expanded -> {
                val height = expandedHeightFor(s.active)
                val extras = IslandDimens.stackExtraHeight(visibleStackCount(s.active, s.queue))
                // Coming from compact: snap to the card height before expanding. Swapping cards inside an
                // already expanded island (stack promotion / focus): animate height and stack smoothly.
                if (controller.heightTravel.value < 0.5f) controller.snapExpandedHeight(height)
                else launch { controller.animateExpandedHeight(height) }
                launch { controller.animateStackExtra(extras) }
                launch { controller.animateCompactWidth(compactWidthFor(s.active)) }
                launch { controller.animateAppear(1f) }
                launch { controller.resetAlertScale() }
                controller.animateExpand()
            }

            is IslandState.Alert -> {
                launch { controller.animateCompactWidth(alertWidthFor(s.alert.title)) }
                launch { controller.animateAppear(1f) }
                launch { controller.animateStackExtra(0f) }
                launch {
                    controller.animateCollapse(
                        widthTokens = IslandMotionTokens.DragDismiss,
                        heightTokens = IslandMotionTokens.DragDismiss,
                    )
                    controller.bounceAlert()
                }
            }

            is IslandState.Dismissing -> when (s.target) {
                DismissTarget.Compact -> {
                    val next = s.nextActive ?: s.active ?: fallback
                    launch { controller.animateCompactWidth(compactWidthFor(next)) }
                    launch { controller.animateAppear(1f) }
                    launch { controller.resetAlertScale() }
                    launch { controller.animateStackExtra(0f) }
                    controller.animateCollapse()
                    onIntent(IslandIntent.TransitionFinished)
                }

                DismissTarget.Hidden -> {
                    coroutineScope {
                        launch { controller.animateStackExtra(0f) }
                        launch {
                            controller.animateCollapse(
                                widthTokens = IslandMotionTokens.DragDismiss,
                                heightTokens = IslandMotionTokens.DragDismiss,
                            )
                        }
                        launch { controller.animateAppear(0f, IslandMotionTokens.Disappear) }
                    }
                    onIntent(IslandIntent.TransitionFinished)
                }
            }
        }
    }

    Box(modifier.fillMaxSize()) {
        // Entrance flourish drawn behind the shell (fullscreen stage): glows/rings/sparks expand around the
        // capsule while the shell keeps its crisp silhouette. Zero cost once the animation is over.
        if (!scrubbing) {
            IslandEntranceEffect(
                effect = effect,
                trigger = effectTrigger,
                controller = controller,
                topMarginDp = topMarginDp,
                expandedWidthDp = expandedWidthDp,
                accent = effectColors.accent,
                primary = effectColors.primary,
                secondary = effectColors.secondary,
                tertiary = effectColors.tertiary,
                modifier = Modifier.fillMaxSize(),
                offsetXDp = stageOffsetXDp,
                offsetYDp = stageOffsetYDp,
                compactHeightDp = compactHeightDp,
                compactRadiusDp = compactRadiusDp,
            )
            // (effect follows the same offset as the stage shell)
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val a = controller.appear.value.coerceIn(0f, 1.001f)
                    alpha = a.coerceIn(0f, 1f)
                    val s = lerp(0.86f, 1f, a.coerceIn(0f, 1f))
                    scaleX = s
                    scaleY = s
                    transformOrigin = TransformOrigin(0.5f, 0f)
                }
        ) {
            // Transparent scrim while expanded: a tap outside the card collapses the island and is consumed.
            val scrimVisible = interactive && !scrubbing &&
                (state is IslandState.Expanded || (state is IslandState.Dismissing && state.target == DismissTarget.Compact))
            if (scrimVisible) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .then(if (glassStyle) Modifier.background(Color.Black.copy(alpha = 0.26f)) else Modifier)
                        .pointerInput(Unit) {
                            detectTapGestures(onTap = { onIntent(IslandIntent.Collapse) })
                        }
                )
            }

            IslandPlacement(
                controller = controller,
                topMarginPx = with(density) { topMarginDp.dp.toPx() },
                offsetXPx = with(density) { stageOffsetXDp.dp.toPx() },
                offsetYPx = with(density) { stageOffsetYDp.dp.toPx() },
                modifier = Modifier.fillMaxSize(),
            ) {
                val mode = when (state) {
                    is IslandState.Compact, is IslandState.Alert -> "pill"
                    is IslandState.Expanded -> "card"
                    else -> "none"
                }
                // Transient notices inherit the old alert behaviour: visible, but not touchable/expandable.
                val noticeOnly = pillItem is NoticeItem && alert == null
                val gesturesEnabled = interactive && !scrubbing && mode != "none" && !noticeOnly

                Box(
                    modifier = Modifier
                        .shellSize(controller, expandedWidthDp, compactHeightDp)
                        .then(
                            if (!gesturesEnabled) Modifier else when (mode) {
                                "pill" -> Modifier
                                    .pointerInput("pillGesture", pillItem?.key, alert) {
                                        awaitEachGesture {
                                            awaitPillGesture(
                                                viewConfiguration = viewConfiguration,
                                                onTap = { onIntent(IslandIntent.Tap) },
                                                onLongPress = {
                                                    if (hapticsEnabled) {
                                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    }
                                                    callbacks.onLongPress()
                                                },
                                                onDrag = { total ->
                                                    pillDragTarget = (total.x * 0.55f)
                                                        .coerceIn(-pillDragLimitPx, pillDragLimitPx)
                                                },
                                                onDragEnd = { total ->
                                                    pillDragTarget = 0f
                                                    val threshold = IslandMotionTokens.COMPACT_SWIPE_DP.dp.toPx()
                                                    when {
                                                        abs(total.x) > threshold -> onIntent(
                                                            IslandIntent.Cycle(
                                                                if (total.x < 0f) SwipeDirection.Next else SwipeDirection.Previous
                                                            )
                                                        )
                                                        total.y < -28.dp.toPx() -> onIntent(IslandIntent.Tap)
                                                    }
                                                },
                                            )
                                        }
                                    }

                                "card" -> Modifier.pointerInput("cardDrag", cardItem?.key) {
                                    var total = 0f
                                    var heightPx = 1f
                                    detectVerticalDragGestures(
                                        onDragStart = {
                                            total = 0f
                                            heightPx = (controller.expandedHeight.value + controller.effectiveStackExtra())
                                                .dp.toPx().coerceAtLeast(1f)
                                        },
                                        onVerticalDrag = { change, amount ->
                                            change.consume()
                                            total += amount
                                            if (total < 0f) {
                                                val fraction = (-total / (heightPx * 0.9f)).coerceIn(0f, 0.86f)
                                                controller.dragTravel = 1f - fraction
                                            }
                                        },
                                        onDragEnd = {
                                            val drag = controller.dragTravel
                                            if (drag != null) {
                                                val fraction = 1f - drag
                                                if (fraction >= IslandMotionTokens.SWIPE_DISMISS_FRACTION) {
                                                    scope.launch {
                                                        controller.absorbDrag()
                                                        onIntent(IslandIntent.SwipeUpDismiss)
                                                    }
                                                } else {
                                                    scope.launch { controller.releaseDragBackToExpanded() }
                                                }
                                            }
                                            total = 0f
                                        },
                                        onDragCancel = {
                                            if (controller.dragTravel != null) {
                                                scope.launch { controller.releaseDragBackToExpanded() }
                                            }
                                            total = 0f
                                        },
                                    )
                                }

                                else -> Modifier
                            }
                        )
                        .graphicsLayer {
                            val travel = controller.effectiveRadiusTravel().coerceIn(0f, 1.02f)
                            val radiusDp = lerp(compactRadiusDp, IslandDimens.EXPANDED_RADIUS, travel)
                            shape = RoundedCornerShape(radiusDp.dp)
                            clip = true
                            val a = controller.appear.value.coerceIn(0f, 1f)
                            shadowElevation = (if (travel > 0.05f) 24.dp.toPx() else 14.dp.toPx()) * a
                            // Shade-close unfold: when the compact pill returns after the notification shade
                            // (or hidden system bars) goes away, it deploys from the centre — the front
                            // camera — towards both sides. Only the layer is scaled (no relayout, no
                            // recomposition); at 1 it is the ordinary capsule and nothing is overridden.
                            if (!scrubbing && state is IslandState.Compact) {
                                val unfold = shadeReveal.value
                                if (unfold < 0.999f) {
                                    scaleX = 0.04f + 0.96f * unfold
                                    alpha = (0.40f + 0.60f * unfold).coerceIn(0f, 1f)
                                }
                            }
                        }
                        .drawBehind {
                            val t = controller.effectiveTravel().coerceIn(0f, 1f)
                            if (glassStyle) {
                                // Liquid Glass: translucent frosted body with theme caustics, sheen and alert glow.
                                val radiusPx = lerp(
                                    compactRadiusDp,
                                    IslandDimens.EXPANDED_RADIUS,
                                    controller.effectiveRadiusTravel().coerceIn(0f, 1f),
                                ).dp.toPx()
                                drawLiquidGlassBase(
                                    rect = Rect(0f, 0f, size.width, size.height),
                                    radiusPx = radiusPx,
                                    palette = palette,
                                    accent = glassAccent,
                                )
                            } else {
                                // Compact pill: flat dark-black background. Expanded card: the original capsule tone.
                                drawRoundRect(color = lerpColor(IslandColors.CapsulePill, IslandColors.Capsule, t))
                            }
                        }
                        .drawWithContent {
                            drawContent()
                            val travel = controller.effectiveRadiusTravel().coerceIn(0f, 1f)
                            val radiusPx = lerp(compactRadiusDp, IslandDimens.EXPANDED_RADIUS, travel).dp.toPx()
                            if (glassStyle) {
                                // Liquid Glass rim, gloss band, glints and lens light over the content.
                                drawLiquidGlassOverlay(
                                    rect = Rect(0f, 0f, size.width, size.height),
                                    radiusPx = radiusPx,
                                    travel = travel,
                                    palette = palette,
                                    accent = glassAccent,
                                )
                                return@drawWithContent
                            }
                            // Small pills are mirror-black: no inner sheen, no reflective hairline.
                            if (travel <= 0.001f) return@drawWithContent
                            val stroke = 1.dp.toPx()
                            // inner top sheen: gives the expanded card a glass-like edge
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(Color.White.copy(alpha = 0.085f * travel), Color.Transparent),
                                    startY = 0f,
                                    endY = minOf(size.height * 0.5f, 96.dp.toPx()),
                                ),
                                cornerRadius = CornerRadius(radiusPx, radiusPx),
                            )
                            // hairline border
                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.11f * travel),
                                topLeft = Offset(stroke / 2f, stroke / 2f),
                                size = Size(size.width - stroke, size.height - stroke),
                                cornerRadius = CornerRadius((radiusPx - stroke / 2f).coerceAtLeast(0f), (radiusPx - stroke / 2f).coerceAtLeast(0f)),
                                style = Stroke(stroke),
                            )
                        }
                ) {
                    // ---------------------------------------------------------------- pill content
                    if (pillItem != null) {
                        val pillWidthDp = if (alert != null) alertWidthFor(alert.title) else compactWidthFor(pillItem)
                        Box(
                            modifier = Modifier
                                .requiredSize(pillWidthDp.dp, compactHeightDp.dp)
                                .graphicsLayer {
                                    val p = controller.effectiveTravel()
                                    val fade = 1f - ramp(p, IslandMotionTokens.PILL_FADE_START, IslandMotionTokens.PILL_FADE_END)
                                    val bounce = if (alert != null) controller.alertScale.value else 1f
                                    val s = (1f - (1f - IslandMotionTokens.PILL_SCALE_TO) * ramp(p, 0f, IslandMotionTokens.PILL_FADE_END)) * bounce
                                    alpha = fade.coerceIn(0f, 1f)
                                    scaleX = s
                                    scaleY = s
                                    translationX = pillShift.value
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (alert != null) {
                                // Fresh composition per pulse (contentKey includes the pulse serial): the
                                // animated padlock always plays its closing / opening motion, even when the
                                // same "Locked" / "Unlocked" pulse is emitted twice in a row.
                                key(alert.contentKey) {
                                    PillCustomizationProvider(key = alertPillCustomKey(alert, settings)) {
                                        if (holeEnabled) {
                                            IslandHoleAlertPillContent(alert = alert, holeWidthDp = holeWidthDp)
                                        } else {
                                            IslandAlertPillContent(alert = alert)
                                        }
                                    }
                                }
                            } else {
                                val pillKey = if (pillItem is NoticeItem) {
                                    alertPillCustomKey(pillItem.alert, settings)
                                } else {
                                    pillItem.pillCustomKey()
                                }
                                PillCustomizationProvider(key = pillKey) {
                                    if (holeEnabled) {
                                        IslandHolePillContent(item = pillItem, holeWidthDp = holeWidthDp)
                                    } else {
                                        IslandPillContent(item = pillItem)
                                    }
                                }
                            }
                        }
                    }

                    // ---------------------------------------------------------------- card content
                    if (cardItem != null) {
                        // Full-bleed card: its background starts at the very top of the shell (same rounded
                        // shell as the pill, no black strip); only the content is inset below the hole.
                        val cardHeightDp = IslandDimens.expandedHeight(cardItem) + cardTopInsetDp
                        Box(
                            modifier = Modifier
                                .requiredSize(expandedWidthDp.dp, cardHeightDp.dp)
                                .graphicsLayer {
                                    val p = controller.effectiveTravel()
                                    val fade = ramp(p, IslandMotionTokens.CARD_FADE_START, IslandMotionTokens.CARD_FADE_END)
                                    val s = lerp(IslandMotionTokens.CARD_SCALE_FROM, 1f, ramp(p, IslandMotionTokens.CARD_FADE_START, 1f))
                                    alpha = fade.coerceIn(0f, 1f)
                                    scaleX = s
                                    scaleY = s
                                    transformOrigin = TransformOrigin(0.5f, 0f)
                                },
                        ) {
                            IslandCardContent(item = cardItem, callbacks = callbacks, topInsetDp = cardTopInsetDp)
                        }
                    }

                    // ---------------------------------------------------------------- charging contour
                    // Drawn above content, inside the shell: a green line that wraps the capsule as the
                    // battery fills (full ring at 100 %) and only exists while charging content is shown.
                    val ringProgress = chargingRingProgress
                    if (ringProgress != null) {
                        ChargingRing(
                            progress = ringProgress,
                            radiusTravel = { controller.effectiveRadiusTravel() },
                            compactRadiusDp = compactRadiusDp,
                            modifier = Modifier.matchParentSize(),
                        )
                    }

                    // Lock / unlock pulse: a light sweep runs across the pill while the alert is on stage.
                    if (alert?.icon == AlertIcon.Lock || alert?.icon == AlertIcon.Unlock) {
                        LockAlertShimmer(Modifier.matchParentSize())
                    }
                }

                // ------------------------------------------------------------ stacked pills (separate widgets)
                // Every queued pill is its own floating widget below the active card, with air between
                // them (not merged into the card shell). Tapping promotes it; its X removes it. The app
                // drawer is a focused panel: it never appears as a stacked mini-card and hides the stack
                // while open (and while its tool card is on stage with the drawer waiting behind).
                val stackQueue: List<IndexedValue<IslandItem>> = when (state) {
                    is IslandState.Expanded -> if (state.active is AppDrawerItem) {
                        emptyList()
                    } else {
                        state.queue.withIndex().filterNot { it.value is AppDrawerItem }
                    }
                    is IslandState.Dismissing -> if (state.target == DismissTarget.Compact && state.active !is AppDrawerItem) {
                        state.queue.withIndex().filterNot { it.value is AppDrawerItem }
                    } else {
                        emptyList()
                    }
                    else -> emptyList()
                }
                if (stackQueue.isNotEmpty() && cardItem != null && !scrubbing) {
                    val stackWidthDp = expandedWidthDp - IslandDimens.STACK_INSET_H * 2f
                    Column(
                        modifier = Modifier
                            .stackFade(controller, stackWidthDp)
                            .width(stackWidthDp.dp),
                        verticalArrangement = Arrangement.spacedBy(IslandDimens.STACK_GAP.dp),
                    ) {
                        stackQueue.forEach { indexed ->
                            val index = indexed.index
                            val queued = indexed.value
                            key(queued.key, index) {
                                // Principals (call, charging, flashlight, music) stay while their source is active;
                                // transient pills (notifications, volume…) can also be dismissed right from the widget.
                                IslandStackCard(
                                    item = queued,
                                    onClick = { onIntent(IslandIntent.PromoteQueued(index)) },
                                    onDismiss = if (com.floatingisland.app.events.PresencePolicy.isPrincipal(queued)) {
                                        null
                                    } else {
                                        { onIntent(IslandIntent.Remove(queued.key)) }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Number of stacked mini-cards rendered below an expanded card (the app drawer is hidden from the stack). */
private fun visibleStackCount(active: IslandItem, queue: List<IslandItem>): Int =
    if (active is AppDrawerItem) 0 else queue.count { it !is AppDrawerItem }

/**
 * One-finger gesture recogniser for the compact pill, written as a single loop so tap, long press and
 * horizontal/vertical swipe never fight over pointer consumption:
 *  - tap (lift before slop and before long-press timeout) -> [onTap]
 *  - hold still beyond the long-press timeout -> [onLongPress]
 *  - drag past touch slop -> tracked until lift, then [onDragEnd] with the total delta
 */
private suspend fun AwaitPointerEventScope.awaitPillGesture(
    viewConfiguration: ViewConfiguration,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: (Offset) -> Unit,
) {
    val down = awaitFirstDown(requireUnconsumed = false)
    val pointerId = down.id
    val slop = viewConfiguration.touchSlop
    val deadline = down.uptimeMillis + viewConfiguration.longPressTimeoutMillis
    var lastTime = down.uptimeMillis
    var total = Offset.Zero
    var dragging = false
    var lifted = false

    while (true) {
        val remaining = (deadline - lastTime).coerceAtLeast(0L)
        val event = if (!dragging) withTimeoutOrNull(remaining) { awaitPointerEvent() } else awaitPointerEvent()
        if (event == null) {
            // Held still past the long-press timeout.
            onLongPress()
            while (true) {
                val e = awaitPointerEvent()
                val c = e.changes.firstOrNull { it.id == pointerId } ?: break
                c.consume()
                if (!c.pressed) break
            }
            return
        }
        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
        lastTime = change.uptimeMillis
        total += change.positionChange()
        if (!dragging && total.getDistance() > slop) dragging = true
        if (dragging) onDrag(total)
        if (!change.pressed) {
            lifted = true
            if (dragging) change.consume()
            break
        }
        if (dragging) change.consume()
    }

    when {
        dragging -> onDragEnd(total)
        lifted -> onTap()
    }
}

/** Diagonal light sweep shown across the pill for the lock / unlock alert (draw-phase animation only). */
@Composable
private fun LockAlertShimmer(modifier: Modifier = Modifier) {
    val sweep = rememberThrottledPhase(durationMs = 850, fps = 30)
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val band = w * 0.24f
        val cx = -band + sweep.value * (w + band * 2f)
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.22f), Color.Transparent),
                startX = cx - band,
                endX = cx + band,
            ),
            topLeft = Offset(cx - band, 0f),
            size = Size(band * 2f, h),
        )
    }
}

/**
 * Sizes the black shell from the animated channels. Reads snapshot state inside the layout phase, so the
 * morph only triggers relayout + draw of the shell (never recomposition of the cards).
 */
private fun Modifier.shellSize(controller: IslandStageController, expandedWidthDp: Float, compactHeightDp: Float): Modifier =
    this.layout { measurable, _ ->
        val travel = controller.effectiveTravel()
        // Safety clamp: the width may collapse slightly ahead of the height (lighter spring), never behind,
        // so the morphing shell can never turn into a tall/square dark block while shrinking.
        val travelW = minOf(controller.effectiveWidthTravel(), travel)
        val compactW = controller.compactWidth.value
        // The shell only wraps the active card; the stacked pills are separate widgets below it.
        val expandedH = controller.expandedHeight.value
        val width = lerp(compactW, expandedWidthDp, travelW).dp.roundToPx().coerceAtLeast(1)
        val height = lerp(compactHeightDp, expandedH, travel).dp.roundToPx().coerceAtLeast(1)
        val placeable = measurable.measure(Constraints.fixed(width, height))
        layout(width, height) {
            placeable.place(0, 0)
        }
    }

/**
 * Stacked-pill column: fades/slides in with the expand travel and reports its real height so the
 * placement layout can put it below the active card (or above it when the island sits at the bottom).
 */
private fun Modifier.stackFade(controller: IslandStageController, stackWidthDp: Float): Modifier =
    this.layout { measurable, _ ->
        val travel = controller.effectiveTravel()
        val alpha = ramp(travel, 0.60f, 0.95f).coerceIn(0f, 1f)
        val widthPx = stackWidthDp.dp.roundToPx().coerceAtLeast(1)
        if (alpha <= 0.001f) {
            return@layout layout(widthPx, 0) { }
        }
        val placeable = measurable.measure(Constraints.fixedWidth(widthPx))
        layout(placeable.width, placeable.height) {
            placeable.placeWithLayer(0, 0) {
                this.alpha = alpha
                translationY = (1f - alpha) * 10.dp.toPx()
            }
        }
    }

/**
 * Places the shell at the user's chosen screen anchor (left/centre/right, top/middle/bottom) and puts
 * the stacked-pill column below the card (above it for the bottom anchor). The shell is measured with
 * loose constraints because its own layout modifier sizes it from the live animated channels, so the
 * placement follows the morph frame by frame with no recomposition.
 */
@Composable
private fun IslandPlacement(
    controller: IslandStageController,
    topMarginPx: Float,
    offsetXPx: Float,
    offsetYPx: Float,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val parentW = constraints.maxWidth.coerceAtLeast(0)
        val parentH = constraints.maxHeight.coerceAtLeast(0)
        val loose = Constraints(maxWidth = parentW, maxHeight = parentH)
        val placeables = measurables.map { it.measure(loose) }
        layout(parentW, parentH) {
            val shell = placeables.firstOrNull() ?: return@layout
            // The free displacement applies to the compact pill/alerts; as the shell expands into a
            // card the offset fades to 0 so every expanded card is perfectly centred on screen.
            val travel = controller.effectiveTravel().coerceIn(0f, 1f)
            val offsetFactor = 1f - travel
            val x = ((parentW - shell.width) / 2f + offsetXPx * offsetFactor).roundToInt()
            val y = (topMarginPx + offsetYPx * offsetFactor).roundToInt()
            shell.place(x, y)
            val stack = placeables.getOrNull(1)
            if (stack != null && stack.height > 0) {
                val gap = IslandDimens.STACK_TOP_GAP.dp.roundToPx()
                val stackX = (x + (shell.width - stack.width) / 2).coerceIn(0, (parentW - stack.width).coerceAtLeast(0))
                val below = y + shell.height + gap
                val above = y - stack.height - gap
                val stackY = if (below + stack.height <= parentH) below else if (above >= 0) above else below
                stack.place(stackX, stackY)
            }
        }
    }
}
