
package com.mohan.sashq.features.sastralogin.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.mohan.sashq.ui.theme.SasHQPalette
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

// --------------------------------------------------
// CONFIGURATION
// --------------------------------------------------

private val ACTIVATION_DISTANCE = 105.dp

private const val DRAG_RESISTANCE = 0.65f

private const val MAX_ARC_SWEEP = 300f
private const val LINE_END_GAP = 40f
private const val MAX_ROTATION = 140f


// --------------------------------------------------
// PULL-DOWN STATE
// --------------------------------------------------

@Stable
class SastraPullDownState {

    var totalPullPx by mutableFloatStateOf(0f)
        internal set

    var progress by mutableFloatStateOf(0f)
        internal set

    var isPulling by mutableStateOf(false)
        internal set

    internal var hasTriggeredHaptic by mutableStateOf(false)

    internal fun updatePull(
        deltaPx: Float,
        thresholdPx: Float
    ) {

        val adjustedDelta =
            if (deltaPx > 0f) {
                deltaPx * DRAG_RESISTANCE
            } else {
                deltaPx
            }

        totalPullPx =
            (totalPullPx + adjustedDelta).coerceAtLeast(0f)

        progress =
            (totalPullPx / thresholdPx).coerceIn(0f, 1f)

        isPulling = totalPullPx > 0f

        if (progress < 1f) {
            hasTriggeredHaptic = false
        }
    }

    internal fun reset() {

        totalPullPx = 0f
        progress = 0f
        isPulling = false
        hasTriggeredHaptic = false
    }
}


@Composable
fun rememberSastraPullDownState(): SastraPullDownState {
    return remember { SastraPullDownState() }
}


// --------------------------------------------------
// GLOBAL NESTED-SCROLL GESTURE
// --------------------------------------------------

fun Modifier.sastraPullDownGesture(
    state: SastraPullDownState,
    enabled: Boolean,
    onLoginRequest: () -> Unit
): Modifier = composed {

    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current

    val thresholdPx = with(density) {
        ACTIVATION_DISTANCE.toPx()
    }

    val latestLoginRequest by rememberUpdatedState(onLoginRequest)

    LaunchedEffect(enabled) {
        if (!enabled) {
            state.reset()
        }
    }

    // HAPTIC FEEDBACK
    LaunchedEffect(state.progress >= 1f) {

        if (
            state.progress >= 1f &&
            !state.hasTriggeredHaptic &&
            enabled
        ) {

            state.hasTriggeredHaptic = true

            haptics.performHapticFeedback(
                HapticFeedbackType.LongPress
            )
        }
    }

    val connection = remember(
        state,
        enabled,
        thresholdPx
    ) {

        object : NestedScrollConnection {

            // --------------------------------------
            // UPWARD FINGER DRAG:
            // Retract the active indicator first.
            //
            // Finger upward = negative scroll delta.
            // --------------------------------------

            override fun onPreScroll(
                available: Offset,
                source: NestedScrollSource
            ): Offset {

                if (!enabled) return Offset.Zero

                if (
                    state.isPulling &&
                    available.y < 0f &&
                    source == NestedScrollSource.UserInput
                ) {

                    val retractAmount = min(
                        -available.y,
                        state.totalPullPx / DRAG_RESISTANCE
                    )

                    // Convert raw scroll distance into
                    // the resisted indicator distance.
                    state.updatePull(
                        deltaPx = -retractAmount * DRAG_RESISTANCE,
                        thresholdPx = thresholdPx
                    )

                    return Offset(
                        x = 0f,
                        y = -retractAmount
                    )
                }

                return Offset.Zero
            }


            // --------------------------------------
            // DOWNWARD FINGER DRAG:
            // Detect unconsumed scroll at the top.
            //
            // Finger downward = positive scroll delta.
            // --------------------------------------

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {

                if (!enabled) return Offset.Zero

                if (source != NestedScrollSource.UserInput) {
                    return Offset.Zero
                }

                // THIS IS THE IMPORTANT FIX.
                if (available.y > 0f) {

                    state.updatePull(
                        deltaPx = available.y,
                        thresholdPx = thresholdPx
                    )

                    // Consume the downward pull so the
                    // scrollable does not move unnecessarily.
                    return Offset(
                        x = 0f,
                        y = available.y
                    )
                }

                return Offset.Zero
            }


            // --------------------------------------
            // RELEASE:
            // Open login if activation threshold reached.
            // --------------------------------------

            override suspend fun onPostFling(
                consumed: Velocity,
                available: Velocity
            ): Velocity {

                if (enabled) {

                    val shouldOpen =
                        state.progress >= 1f

                    state.reset()

                    if (shouldOpen) {
                        latestLoginRequest()
                    }
                }

                return Velocity.Zero
            }
        }
    }

    this.nestedScroll(connection)
}


// --------------------------------------------------
// STATIC PAGE FALLBACK
// --------------------------------------------------

fun Modifier.sastraPullDownOnStaticPage(
    state: SastraPullDownState,
    enabled: Boolean,
    onLoginRequest: () -> Unit
): Modifier = composed {

    val density = LocalDensity.current

    val thresholdPx = with(density) {
        ACTIVATION_DISTANCE.toPx()
    }

    val latestLoginRequest by rememberUpdatedState(onLoginRequest)

    if (!enabled) {

        LaunchedEffect(Unit) {
            state.reset()
        }

        this

    } else {

        this.pointerInput(state, thresholdPx) {

            detectVerticalDragGestures(

                onVerticalDrag = { change, dragAmount ->

                    state.updatePull(
                        deltaPx = dragAmount,
                        thresholdPx = thresholdPx
                    )

                    if (state.isPulling) {
                        change.consume()
                    }
                },

                onDragEnd = {

                    val shouldOpen =
                        state.progress >= 1f

                    state.reset()

                    if (shouldOpen) {
                        latestLoginRequest()
                    }
                },

                onDragCancel = {
                    state.reset()
                }
            )
        }
    }
}


// --------------------------------------------------
// CONTINUOUS CIRCULAR NEON ARROW INDICATOR
// --------------------------------------------------

@Composable
fun SastraPullDownIndicator(
    state: SastraPullDownState,
    colors: SasHQPalette,
    modifier: Modifier = Modifier
) {

    val animatedProgress by animateFloatAsState(
        targetValue = state.progress,
        animationSpec = spring(
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "pullProgress"
    )

    val animatedPullPx by animateFloatAsState(
        targetValue = state.totalPullPx,
        animationSpec = spring(
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "pullOffset"
    )

    if (
        !state.isPulling &&
        animatedProgress <= 0.01f
    ) {
        return
    }

    val density = LocalDensity.current

    val screenHeight =
        LocalConfiguration.current.screenHeightDp.dp

    val pullOffset = with(density) {
        animatedPullPx.toDp()
    }

    val maximumPosition = screenHeight * 0.25f

    val indicatorPosition =
        (60.dp + pullOffset).coerceAtMost(maximumPosition)

    Box(
        modifier = modifier
            .offset(y = indicatorPosition - 19.dp)
            .size(38.dp),
        contentAlignment = Alignment.Center
    ) {

        Canvas(
            modifier = Modifier.size(30.dp)
        ) {

            val center = Offset(
                size.width / 2f,
                size.height / 2f
            )

            val radius = size.minDimension * 0.39f

            val strokeWidth = 2.dp.toPx()

            // LINE GROWTH
            val sweep =
                (MAX_ARC_SWEEP - LINE_END_GAP) *
                    animatedProgress

            // OVERALL ROTATION
            val rotationOffset =
                MAX_ROTATION * animatedProgress

            val startAngle =
                -90f + rotationOffset

            val endAngle =
                startAngle + sweep

            // ARROW GEOMETRY
            val arrowLength = 5.dp.toPx()
            val arrowWidth = 3.dp.toPx()

            val arrowAngleSpan =
                Math.toDegrees(
                    (arrowLength / radius).toDouble()
                ).toFloat()

            val arrowBaseAngle =
                endAngle - arrowAngleSpan

            val baseRadians =
                Math.toRadians(arrowBaseAngle.toDouble())

            val arrowBase = Offset(
                center.x + radius * cos(baseRadians).toFloat(),
                center.y + radius * sin(baseRadians).toFloat()
            )

            val tangent = Offset(
                -sin(baseRadians).toFloat(),
                cos(baseRadians).toFloat()
            )

            val normal = Offset(
                -tangent.y,
                tangent.x
            )

            val arrowTip = Offset(
                arrowBase.x + tangent.x * arrowLength,
                arrowBase.y + tangent.y * arrowLength
            )

            val upperWing = Offset(
                arrowBase.x + normal.x * arrowWidth,
                arrowBase.y + normal.y * arrowWidth
            )

            val lowerWing = Offset(
                arrowBase.x - normal.x * arrowWidth,
                arrowBase.y - normal.y * arrowWidth
            )

            // CONTINUOUS PATH
            val arcTopLeft = Offset(
                center.x - radius,
                center.y - radius
            )

            val arcSize = Size(
                radius * 2f,
                radius * 2f
            )

            val continuousArrowPath = Path().apply {

                arcTo(
                    rect = Rect(
                        arcTopLeft,
                        arcSize
                    ),
                    startAngleDegrees = startAngle,
                    sweepAngleDegrees =
                        sweep - arrowAngleSpan,
                    forceMoveTo = true
                )

                lineTo(
                    upperWing.x,
                    upperWing.y
                )

                lineTo(
                    arrowTip.x,
                    arrowTip.y
                )

                lineTo(
                    lowerWing.x,
                    lowerWing.y
                )
            }

            if (sweep > arrowAngleSpan) {

                // OUTER NEON GLOW
                drawPath(
                    path = continuousArrowPath,
                    color = colors.primaryGlow.copy(
                        alpha = 0.22f * animatedProgress
                    ),
                    style = Stroke(
                        width = 8.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )

                // INNER NEON GLOW
                drawPath(
                    path = continuousArrowPath,
                    color = colors.primaryGlow.copy(
                        alpha = 0.5f * animatedProgress
                    ),
                    style = Stroke(
                        width = 4.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )

                // MAIN ARROW
                drawPath(
                    path = continuousArrowPath,
                    color = colors.primary,
                    style = Stroke(
                        width = strokeWidth,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }
    }
}
