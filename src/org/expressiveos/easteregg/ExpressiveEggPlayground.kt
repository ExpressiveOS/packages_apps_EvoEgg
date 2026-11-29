/*
 * Copyright (C) 2026 The ExpressiveOS Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package org.expressiveos.easteregg

import android.content.Context
import android.content.res.Configuration
import android.os.SystemClock
import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.Morph
import com.android.axion.compose.expressive.ExpressiveBlurSurface
import com.android.axion.compose.expressive.ExpressiveMorphButton
import com.android.axion.compose.expressive.ExpressivePolygons
import com.android.axion.compose.expressive.ExpressiveShapePreset
import com.android.axion.compose.expressive.MorphPolygonShape
import com.android.axion.compose.expressive.rememberExpressiveHaptics
import com.android.axion.compose.expressive.rememberExpressiveReducedMotion
import com.android.axion.compose.expressive.toComposeShape
import com.android.axion.compose.expressive.toRoundedPolygon
import com.android.axion.compose.theme.GoogleSansFlexFontFamily
import com.android.axion.compose.theme.withTabularNums
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val KEY_HOLIDAY_PALETTE = "expressiveos_holiday_palette"
private const val MAX_ORBITERS = 12
private const val MULTI_TAP_WINDOW_MS = 520L

private enum class PaletteMood {
    MONET,
    BLOOM,
    SOLAR,
    AURORA,
    HOLIDAY,
}

private data class MoodColors(
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val accent: Color,
    val onCenterpiece: Color,
    val backdropTint: Color,
)

private data class DragSnapUpdate(
    val offset: Offset,
    val scale: Float? = null,
    val spin: Float? = null,
)

private data class HarmonicOrbiter(
    val id: Int,
    val preset: ExpressiveShapePreset,
    val orbitRadiusDp: Float,
    val angularSpeedRadPerSec: Float,
    val phaseOffsetRad: Float,
    val sizeDp: Float,
    val colorIndex: Int,
)

private val PresetCycle: List<ExpressiveShapePreset> = listOf(
    ExpressiveShapePreset.COOKIE_7,
    ExpressiveShapePreset.SOFT_BURST,
    ExpressiveShapePreset.CLOVER,
    ExpressiveShapePreset.SQUIRCLE,
    ExpressiveShapePreset.PILL,
)

@Composable
fun ExpressiveEggPlayground(
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val darkTheme = isSystemInDarkTheme()
    val reducedMotion = rememberExpressiveReducedMotion()
    val haptics = rememberExpressiveHaptics()
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val holidayColors = remember(context, darkTheme) {
        readHolidayPalette(context, darkTheme)
    }

    var selectedMood by rememberSaveable {
        mutableStateOf(if (holidayColors != null) PaletteMood.HOLIDAY else PaletteMood.MONET)
    }
    var fromPresetIndex by rememberSaveable { mutableIntStateOf(0) }
    var toPresetIndex by rememberSaveable { mutableIntStateOf(0) }
    var tapCount by rememberSaveable { mutableIntStateOf(0) }
    var lastTapUptimeMs by remember { mutableLongStateOf(0L) }
    var nextOrbiterId by remember { mutableIntStateOf(3) }

    val orbiters = remember {
        mutableStateListOf(
            HarmonicOrbiter(
                id = 0,
                preset = ExpressiveShapePreset.SOFT_BURST,
                orbitRadiusDp = 148f,
                angularSpeedRadPerSec = 0.85f,
                phaseOffsetRad = 0f,
                sizeDp = 30f,
                colorIndex = 1,
            ),
            HarmonicOrbiter(
                id = 1,
                preset = ExpressiveShapePreset.CLOVER,
                orbitRadiusDp = 172f,
                angularSpeedRadPerSec = -0.62f,
                phaseOffsetRad = 2.1f,
                sizeDp = 24f,
                colorIndex = 2,
            ),
            HarmonicOrbiter(
                id = 2,
                preset = ExpressiveShapePreset.COOKIE_7,
                orbitRadiusDp = 194f,
                angularSpeedRadPerSec = 0.50f,
                phaseOffsetRad = 4.2f,
                sizeDp = 22f,
                colorIndex = 3,
            ),
        )
    }

    val morphAnim = remember { Animatable(1f) }
    val centerOffset = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val centerScale = remember { Animatable(1f) }
    val spinDegrees = remember { Animatable(0f) }
    var physicsJob by remember { mutableStateOf<Job?>(null) }

    // Keep ambient clock as FloatState and read ONLY inside layout/graphicsLayer phases so
    // the 60-120Hz clock never triggers composition or Path allocations when idle.
    val ambientSecondsState = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) return@LaunchedEffect
        var startMillis = -1L
        while (isActive) {
            withInfiniteAnimationFrameMillis { frameMs ->
                if (startMillis < 0L) startMillis = frameMs
                ambientSecondsState.floatValue = (frameMs - startMillis) / 1000f
            }
        }
    }

    val moodPalette = resolveMoodColors(
        mood = selectedMood,
        darkTheme = darkTheme,
        holidayPalette = holidayColors,
    )
    val effectsSpec = if (reducedMotion) {
        snap()
    } else {
        MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
    }
    val primaryColor by animateColorAsState(moodPalette.primary, effectsSpec, label = "eggPrimary")
    val secondaryColor by animateColorAsState(moodPalette.secondary, effectsSpec, label = "eggSec")
    val tertiaryColor by animateColorAsState(moodPalette.tertiary, effectsSpec, label = "eggTert")
    val accentColor by animateColorAsState(moodPalette.accent, effectsSpec, label = "eggAccent")
    val onCenterpieceColor by animateColorAsState(
        moodPalette.onCenterpiece,
        effectsSpec,
        label = "eggOnCenter",
    )
    val backdropTint by animateColorAsState(
        moodPalette.backdropTint,
        effectsSpec,
        label = "eggBackdrop",
    )
    val orbiterPalette = remember(primaryColor, secondaryColor, tertiaryColor, accentColor) {
        listOf(primaryColor, secondaryColor, tertiaryColor, accentColor)
    }
    val cookie7Shape = ExpressiveShapePreset.COOKIE_7.toComposeShape()
    val softBurstShape = ExpressiveShapePreset.SOFT_BURST.toComposeShape()
    val cookie9Shape = ExpressiveShapePreset.COOKIE_9.toComposeShape()
    val cloverShape = ExpressiveShapePreset.CLOVER.toComposeShape()
    val squircleShape = ExpressiveShapePreset.SQUIRCLE.toComposeShape()
    val pillShape = ExpressiveShapePreset.PILL.toComposeShape()
    val orbiterShapes = remember(
        cookie7Shape,
        softBurstShape,
        cookie9Shape,
        cloverShape,
        squircleShape,
        pillShape,
    ) {
        mapOf(
            ExpressiveShapePreset.COOKIE_7 to cookie7Shape,
            ExpressiveShapePreset.SOFT_BURST to softBurstShape,
            ExpressiveShapePreset.COOKIE_9 to cookie9Shape,
            ExpressiveShapePreset.CLOVER to cloverShape,
            ExpressiveShapePreset.SQUIRCLE to squircleShape,
            ExpressiveShapePreset.PILL to pillShape,
        )
    }

    fun advanceShapePreset(spawnOrbiter: Boolean) {
        val nextIdx = (toPresetIndex + 1) % PresetCycle.size
        fromPresetIndex = toPresetIndex
        toPresetIndex = nextIdx
        tapCount++

        if (spawnOrbiter) {
            if (orbiters.size >= MAX_ORBITERS) {
                orbiters.removeAt(0)
            }
            val id = nextOrbiterId++
            val goldenAngle = (id * 2.3999632f) % (2f * PI.toFloat())
            val ringStep = (orbiters.size % 4) * 20f
            val direction = if (id % 2 == 0) 1f else -1f
            orbiters.add(
                HarmonicOrbiter(
                    id = id,
                    preset = PresetCycle[id % PresetCycle.size],
                    orbitRadiusDp = 142f + ringStep,
                    angularSpeedRadPerSec = direction * (0.55f + (id % 4) * 0.16f),
                    phaseOffsetRad = goldenAngle,
                    sizeDp = 20f + (id % 3) * 6f,
                    colorIndex = id % 4,
                )
            )
            haptics.performConfirm()
        } else {
            haptics.performDiscreteStepTick()
        }

        scope.launch {
            if (reducedMotion) {
                morphAnim.snapTo(1f)
            } else {
                morphAnim.snapTo(0f)
                launch {
                    centerScale.animateTo(
                        targetValue = (centerScale.value * 1.08f).coerceAtMost(1.8f),
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium,
                        ),
                    )
                    centerScale.animateTo(
                        targetValue = centerScale.value.coerceIn(0.75f, 1.65f),
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessLow,
                        ),
                    )
                }
                morphAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = 0.62f,
                        stiffness = 380f,
                    ),
                )
            }
        }
    }

    fun triggerHarmonicBurst() {
        advanceShapePreset(spawnOrbiter = true)
        if (!reducedMotion) {
            scope.launch {
                spinDegrees.animateTo(
                    targetValue = spinDegrees.value + 72f,
                    animationSpec = spring(
                        dampingRatio = 0.58f,
                        stiffness = 320f,
                    ),
                )
            }
        }
    }

    fun resetPlayground() {
        physicsJob?.cancel()
        haptics.performSheetSnap()
        while (orbiters.size > 3) {
            orbiters.removeAt(orbiters.lastIndex)
        }
        scope.launch {
            if (reducedMotion) {
                centerOffset.snapTo(Offset.Zero)
                centerScale.snapTo(1f)
                spinDegrees.snapTo(0f)
            } else {
                launch {
                    centerOffset.animateTo(
                        Offset.Zero,
                        spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                    )
                }
                launch {
                    centerScale.animateTo(
                        1f,
                        spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                    )
                }
                launch {
                    spinDegrees.animateTo(
                        0f,
                        spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessLow,
                        ),
                    )
                }
            }
        }
    }

    val currentMorph = remember(fromPresetIndex, toPresetIndex) {
        Morph(
            PresetCycle[fromPresetIndex].toRoundedPolygon(),
            PresetCycle[toPresetIndex].toRoundedPolygon(),
        )
    }
    val haloMorph = remember(toPresetIndex) {
        Morph(
            ExpressivePolygons.starBurst(
                numVerticesPerRadius = 9,
                innerRadius = 0.78f,
                cornerRadius = 0.28f,
            ),
            PresetCycle[(toPresetIndex + 2) % PresetCycle.size].toRoundedPolygon(),
        )
    }

    val activePreset = PresetCycle[toPresetIndex]
    val activePresetLabel = when (activePreset) {
        ExpressiveShapePreset.COOKIE_7 -> stringResource(R.string.egg_shape_cookie)
        ExpressiveShapePreset.SOFT_BURST -> stringResource(R.string.egg_shape_burst)
        ExpressiveShapePreset.CLOVER -> stringResource(R.string.egg_shape_clover)
        ExpressiveShapePreset.SQUIRCLE -> stringResource(R.string.egg_shape_squircle)
        ExpressiveShapePreset.PILL -> stringResource(R.string.egg_shape_pill)
        else -> activePreset.name
    }
    val selectedMoodLabel = moodLabel(selectedMood)
    val centerpieceDescription = stringResource(
        R.string.egg_centerpiece_description,
        activePresetLabel,
        selectedMoodLabel,
        orbiters.size,
    )
    val morphActionLabel = stringResource(R.string.egg_action_morph)
    val burstActionLabel = stringResource(R.string.egg_action_trigger_burst)
    val cycleActionLabel = stringResource(R.string.egg_action_cycle_shape)
    val resetActionLabel = stringResource(R.string.egg_action_reset)

    val availableMoods = remember(holidayColors) {
        buildList {
            add(PaletteMood.MONET)
            add(PaletteMood.BLOOM)
            add(PaletteMood.SOLAR)
            add(PaletteMood.AURORA)
            if (holidayColors != null) {
                add(PaletteMood.HOLIDAY)
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
    ) {
        val isCompactHeight = maxHeight < 520.dp
        val arenaWidthPx = with(density) { maxWidth.toPx() }
        val arenaHeightPx = with(density) { maxHeight.toPx() }
        val centerpieceBaseSize = if (isCompactHeight) 140.dp else 216.dp
        val orbiterDistanceFactor = if (isCompactHeight) 0.68f else 1f
        val centerpieceRadiusPx = with(density) { (centerpieceBaseSize / 2).toPx() }

        // Ambient radial glow canvas behind the playground (reads centerOffset only in draw phase)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val anchor = center + centerOffset.value
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        backdropTint.copy(alpha = if (darkTheme) 0.34f else 0.28f),
                        secondaryColor.copy(alpha = if (darkTheme) 0.14f else 0.10f),
                        Color.Transparent,
                    ),
                    center = anchor,
                    radius = size.minDimension * 0.78f,
                ),
                center = anchor,
                radius = size.minDimension * 0.78f,
            )
        }

        // Interactive Playground Arena
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(reducedMotion, arenaWidthPx, arenaHeightPx, centerpieceRadiusPx) {
                    val touchSlop = viewConfiguration.touchSlop
                    coroutineScope {
                        val dragUpdates = Channel<DragSnapUpdate>(Channel.CONFLATED)
                        val snapConsumer = launch {
                            for (update in dragUpdates) {
                                update.scale?.let { centerScale.snapTo(it) }
                                update.spin?.let { spinDegrees.snapTo(it) }
                                centerOffset.snapTo(update.offset)
                            }
                        }
                        try {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                physicsJob?.cancel()

                                val velocityTracker = VelocityTracker()
                                velocityTracker.addPosition(down.uptimeMillis, down.position)

                                var movedPastSlop = false
                                var multiTouchUsed = false
                                var totalPan = Offset.Zero
                                var scaleLimitBumped = false
                                var curOffset = centerOffset.value
                                var curScale = centerScale.value
                                var curSpin = spinDegrees.value

                                do {
                                    val event = awaitPointerEvent()
                                    val pressedChanges = event.changes.filter { it.pressed }
                                    if (pressedChanges.isEmpty()) break

                                    if (pressedChanges.size >= 2) {
                                        multiTouchUsed = true
                                        val zoom = event.calculateZoom()
                                        val rotation = event.calculateRotation()
                                        val pan = event.calculatePan()
                                        val centroidSize = event.calculateCentroidSize(useCurrent = false)
                                        if (centroidSize > 0f) {
                                            movedPastSlop = true
                                        }

                                        val rawNextScale = curScale * zoom
                                        val clampedScale = rawNextScale.coerceIn(0.65f, 1.75f)
                                        if ((rawNextScale < 0.65f || rawNextScale > 1.75f) &&
                                            !scaleLimitBumped
                                        ) {
                                            scaleLimitBumped = true
                                            haptics.performBoundaryBump()
                                        } else if (rawNextScale in 0.68f..1.72f) {
                                            scaleLimitBumped = false
                                        }

                                        val boundX = ((arenaWidthPx * 0.5f) - centerpieceRadiusPx * clampedScale)
                                            .coerceAtLeast(48f)
                                        val boundY = ((arenaHeightPx * 0.36f) - centerpieceRadiusPx * clampedScale)
                                            .coerceAtLeast(48f)
                                        val nextOffset = Offset(
                                            x = (curOffset.x + pan.x).coerceIn(-boundX, boundX),
                                            y = (curOffset.y + pan.y).coerceIn(-boundY, boundY),
                                        )

                                        curScale = clampedScale
                                        curSpin += rotation
                                        curOffset = nextOffset
                                        dragUpdates.trySend(
                                            DragSnapUpdate(
                                                offset = curOffset,
                                                scale = curScale,
                                                spin = curSpin,
                                            )
                                        )

                                        event.changes.forEach { ch ->
                                            if (ch.positionChanged()) ch.consume()
                                        }
                                    } else {
                                        val change = pressedChanges.first()
                                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                                        val pan = event.calculatePan()
                                        totalPan += pan

                                        if (!movedPastSlop && totalPan.getDistance() > touchSlop) {
                                            movedPastSlop = true
                                            haptics.performGestureStart()
                                        }

                                        if (movedPastSlop) {
                                            val boundX = ((arenaWidthPx * 0.5f) - centerpieceRadiusPx * curScale)
                                                .coerceAtLeast(48f)
                                            val boundY = ((arenaHeightPx * 0.36f) - centerpieceRadiusPx * curScale)
                                                .coerceAtLeast(48f)
                                            val nextX = (curOffset.x + pan.x).coerceIn(-boundX, boundX)
                                            val nextY = (curOffset.y + pan.y).coerceIn(-boundY, boundY)

                                            val centroid = event.calculateCentroid(useCurrent = true)
                                            val rel = centroid - (Offset(arenaWidthPx / 2f, arenaHeightPx / 2f) + curOffset)
                                            val crossTorque = (rel.x * pan.y - rel.y * pan.x) * 0.0008f

                                            curOffset = Offset(nextX, nextY)
                                            if (!reducedMotion) {
                                                curSpin += crossTorque
                                            }
                                            dragUpdates.trySend(
                                                DragSnapUpdate(
                                                    offset = curOffset,
                                                    spin = if (!reducedMotion) curSpin else null,
                                                )
                                            )
                                            if (change.positionChanged()) {
                                                change.consume()
                                            }
                                        }
                                    }
                                } while (event.changes.any { it.pressed })

                        if (!movedPastSlop && !multiTouchUsed) {
                            val nowUptime = SystemClock.uptimeMillis()
                            val isMultiTap = (nowUptime - lastTapUptimeMs) in 1L..MULTI_TAP_WINDOW_MS
                            lastTapUptimeMs = nowUptime
                            advanceShapePreset(spawnOrbiter = isMultiTap)
                        } else if (!reducedMotion && !multiTouchUsed) {
                            val vel = velocityTracker.calculateVelocity()
                            val speed = hypot(vel.x, vel.y)
                            if (speed > 180f) {
                                physicsJob = scope.launch {
                                    var vx = vel.x.coerceIn(-4200f, 4200f)
                                    var vy = vel.y.coerceIn(-4200f, 4200f)
                                    var spinVel = ((vx - vy) * 0.045f).coerceIn(-360f, 360f)
                                    var pos = curOffset
                                    val effScale = curScale
                                    val boundX = ((arenaWidthPx * 0.5f) - centerpieceRadiusPx * effScale)
                                        .coerceAtLeast(48f)
                                    val boundY = ((arenaHeightPx * 0.36f) - centerpieceRadiusPx * effScale)
                                        .coerceAtLeast(48f)

                                    var prevNanos = withFrameNanos { it }
                                    while (isActive && (hypot(vx, vy) > 45f || abs(spinVel) > 8f)) {
                                        val nowNanos = withFrameNanos { it }
                                        val dt = ((nowNanos - prevNanos) / 1_000_000_000f)
                                            .coerceIn(0f, 0.032f)
                                        prevNanos = nowNanos

                                        var nx = pos.x + vx * dt
                                        var ny = pos.y + vy * dt
                                        var bounced = false

                                        if (nx < -boundX) {
                                            nx = -boundX
                                            vx = -vx * 0.74f
                                            bounced = true
                                        } else if (nx > boundX) {
                                            nx = boundX
                                            vx = -vx * 0.74f
                                            bounced = true
                                        }

                                        if (ny < -boundY) {
                                            ny = -boundY
                                            vy = -vy * 0.74f
                                            bounced = true
                                        } else if (ny > boundY) {
                                            ny = boundY
                                            vy = -vy * 0.74f
                                            bounced = true
                                        }

                                        if (bounced) {
                                            haptics.performBoundaryBump()
                                            spinVel = -spinVel * 0.8f
                                        }

                                        val damping = 1f - (3.2f * dt).coerceAtMost(0.25f)
                                        vx *= damping
                                        vy *= damping
                                        spinVel *= damping

                                        pos = Offset(nx, ny)
                                        centerOffset.snapTo(pos)
                                        spinDegrees.snapTo(spinDegrees.value + spinVel * dt)
                                    }
                                }
                            }
                        }
                    }
                        } finally {
                            dragUpdates.close()
                            snapConsumer.cancel()
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            // Orbiting Harmonic Mini-Polygons (layout + graphicsLayer reads only -> zero recomposition)
            orbiters.forEach { orbiter ->
                key(orbiter.id) {
                    val orbiterShape = orbiterShapes[orbiter.preset] ?: orbiter.preset.toComposeShape()
                    val orbiterColor = orbiterPalette[orbiter.colorIndex % orbiterPalette.size]

                    Box(
                        modifier = Modifier
                            .offset {
                                val angleRad = if (reducedMotion) {
                                    orbiter.phaseOffsetRad
                                } else {
                                    orbiter.phaseOffsetRad +
                                        ambientSecondsState.floatValue * orbiter.angularSpeedRadPerSec
                                }
                                val radiusPx = (
                                    orbiter.orbitRadiusDp.dp *
                                        orbiterDistanceFactor *
                                        centerScale.value.coerceIn(0.8f, 1.3f)
                                    ).toPx()
                                val ox = centerOffset.value.x + cos(angleRad) * radiusPx
                                val oy = centerOffset.value.y + sin(angleRad) * radiusPx
                                IntOffset(ox.roundToInt(), oy.roundToInt())
                            }
                            .size((orbiter.sizeDp * orbiterDistanceFactor).dp)
                            .graphicsLayer {
                                if (!reducedMotion) {
                                    val angleRad = orbiter.phaseOffsetRad +
                                        ambientSecondsState.floatValue * orbiter.angularSpeedRadPerSec
                                    rotationZ = angleRad * 57.2958f
                                }
                            }
                            .clip(orbiterShape)
                            .background(orbiterColor.copy(alpha = 0.88f))
                            .border(
                                BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(
                                        alpha = if (darkTheme) 0.55f else 0.75f,
                                    ),
                                ),
                                orbiterShape,
                            ),
                    )
                }
            }

            // Outer Counter-Rotating Sculpted Halo (rotation deferred to graphicsLayer)
            SculptedHaloLayer(
                haloMorph = haloMorph,
                morphProgressProvider = { morphAnim.value },
                centerOffsetProvider = { centerOffset.value },
                centerScaleProvider = { centerScale.value },
                spinDegreesProvider = { spinDegrees.value },
                ambientSecondsState = ambientSecondsState,
                reducedMotion = reducedMotion,
                size = centerpieceBaseSize * 1.24f,
                secondaryColor = secondaryColor,
                accentColor = accentColor,
                tertiaryColor = tertiaryColor,
            )

            // Main Interactive ExpressiveOS 2.0 Morphing Centerpiece
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            centerOffset.value.x.roundToInt(),
                            centerOffset.value.y.roundToInt(),
                        )
                    }
                    .size(centerpieceBaseSize)
                    .graphicsLayer {
                        val s = centerScale.value
                        scaleX = s
                        scaleY = s
                    }
                    .semantics(mergeDescendants = true) {
                        contentDescription = centerpieceDescription
                        role = Role.Button
                        onClick(label = morphActionLabel) {
                            advanceShapePreset(spawnOrbiter = false)
                            true
                        }
                        customActions = listOf(
                            CustomAccessibilityAction(label = burstActionLabel) {
                                triggerHarmonicBurst()
                                true
                            },
                            CustomAccessibilityAction(label = cycleActionLabel) {
                                advanceShapePreset(spawnOrbiter = false)
                                true
                            },
                            CustomAccessibilityAction(label = resetActionLabel) {
                                resetPlayground()
                                true
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                // Rotating polygon body isolated from upright text overlay & rotated strictly on GPU
                SculptedCenterpieceBody(
                    currentMorph = currentMorph,
                    morphProgressProvider = { morphAnim.value },
                    spinDegreesProvider = { spinDegrees.value },
                    ambientSecondsState = ambientSecondsState,
                    reducedMotion = reducedMotion,
                    darkTheme = darkTheme,
                    primaryColor = primaryColor,
                    accentColor = accentColor,
                    tertiaryColor = tertiaryColor,
                )

                val cappedCenterpieceDensity = remember(density) {
                    Density(
                        density = density.density,
                        fontScale = density.fontScale.coerceAtMost(1.25f),
                    )
                }
                CompositionLocalProvider(LocalDensity provides cappedCenterpieceDensity) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.egg_centerpiece_monogram),
                            style = TextStyle(
                                fontFamily = GoogleSansFlexFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = if (isCompactHeight) 44.sp else 62.sp,
                                lineHeight = if (isCompactHeight) 46.sp else 64.sp,
                                letterSpacing = (-1.5).sp,
                            ).withTabularNums(),
                            color = onCenterpieceColor,
                            maxLines = 1,
                            softWrap = false,
                        )
                        Surface(
                            shape = CircleShape,
                            color = onCenterpieceColor.copy(alpha = 0.18f),
                        ) {
                            Text(
                                text = activePresetLabel,
                                style = TextStyle(
                                    fontFamily = GoogleSansFlexFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                ).withTabularNums(),
                                color = onCenterpieceColor,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }
        }

        // Top ExpressiveOS 2.0 · Android 17 Header Bar
        val harmonicsSpoken = stringResource(
            R.string.egg_harmonics_counter,
            orbiters.size,
            tapCount,
        )
        val harmonicsCompact = stringResource(
            R.string.egg_harmonics_counter_compact,
            orbiters.size,
            tapCount,
        )
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = if (isCompactHeight) 6.dp else 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ExpressiveBlurSurface(
                    shape = CircleShape,
                    tintColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.weight(1f, fill = false),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(primaryColor),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.egg_badge_version),
                            style = TextStyle(
                                fontFamily = GoogleSansFlexFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                            ).withTabularNums(),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(0.01f))

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.semantics(mergeDescendants = true) {
                        contentDescription = harmonicsSpoken
                    },
                ) {
                    Text(
                        text = harmonicsCompact,
                        style = TextStyle(
                            fontFamily = GoogleSansFlexFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                        ).withTabularNums(),
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }

                FilledTonalIconButton(
                    onClick = {
                        haptics.performStepTick()
                        onClose()
                    },
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.egg_action_close),
                    )
                }
            }

            if (!isCompactHeight) {
                Text(
                    text = stringResource(R.string.egg_hint_subtitle),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Bottom Floating Tonal Palette Switcher & Harmonic Controls
        ExpressiveBlurSurface(
            shape = RoundedCornerShape(28.dp),
            tintColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = if (isCompactHeight) 6.dp else 12.dp)
                .widthIn(max = 560.dp)
                .fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (isCompactHeight) 10.dp else 14.dp),
                verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 8.dp else 10.dp),
            ) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(availableMoods, key = { it.name }) { mood ->
                        val isSelected = mood == selectedMood
                        val label = moodLabel(mood)
                        val cornerRadius by animateDpAsState(
                            targetValue = if (isSelected) 16.dp else 24.dp,
                            animationSpec = if (reducedMotion) {
                                snap()
                            } else {
                                MaterialTheme.motionScheme.fastSpatialSpec()
                            },
                            label = "moodChipRadius",
                        )
                        val chipBg by animateColorAsState(
                            targetValue = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            animationSpec = effectsSpec,
                            label = "moodChipBg",
                        )
                        val chipFg by animateColorAsState(
                            targetValue = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            animationSpec = effectsSpec,
                            label = "moodChipFg",
                        )
                        val chipShape = RoundedCornerShape(cornerRadius)
                        Surface(
                            shape = chipShape,
                            color = chipBg,
                            contentColor = chipFg,
                            border = if (isSelected) {
                                null
                            } else {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(chipShape)
                                .selectable(
                                    selected = isSelected,
                                    role = Role.RadioButton,
                                    onClick = {
                                        if (!isSelected) {
                                            selectedMood = mood
                                            haptics.performConfirm()
                                        }
                                    },
                                ),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }

                val stackActions = density.fontScale >= 1.5f
                if (stackActions) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ExpressiveMorphButton(
                            onClick = { triggerHarmonicBurst() },
                            modifier = Modifier.fillMaxWidth(),
                            restingPreset = ExpressiveShapePreset.PILL,
                            pressedPreset = ExpressiveShapePreset.SQUIRCLE,
                            containerColor = primaryColor,
                            contentColor = onCenterpieceColor,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            hapticOnClick = false,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                        ) {
                            Text(
                                text = stringResource(R.string.egg_action_burst),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        ExpressiveMorphButton(
                            onClick = { resetPlayground() },
                            modifier = Modifier.fillMaxWidth(),
                            restingPreset = ExpressiveShapePreset.PILL,
                            pressedPreset = ExpressiveShapePreset.SQUIRCLE,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            hapticOnClick = false,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                        ) {
                            Text(
                                text = stringResource(R.string.egg_action_reset),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ExpressiveMorphButton(
                            onClick = { triggerHarmonicBurst() },
                            modifier = Modifier.weight(1f),
                            restingPreset = ExpressiveShapePreset.PILL,
                            pressedPreset = ExpressiveShapePreset.SQUIRCLE,
                            containerColor = primaryColor,
                            contentColor = onCenterpieceColor,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            hapticOnClick = false,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                        ) {
                            Text(
                                text = stringResource(R.string.egg_action_burst),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        ExpressiveMorphButton(
                            onClick = { resetPlayground() },
                            restingPreset = ExpressiveShapePreset.PILL,
                            pressedPreset = ExpressiveShapePreset.SQUIRCLE,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            hapticOnClick = false,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                        ) {
                            Text(
                                text = stringResource(R.string.egg_action_reset),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SculptedHaloLayer(
    haloMorph: Morph,
    morphProgressProvider: () -> Float,
    centerOffsetProvider: () -> Offset,
    centerScaleProvider: () -> Float,
    spinDegreesProvider: () -> Float,
    ambientSecondsState: FloatState,
    reducedMotion: Boolean,
    size: Dp,
    secondaryColor: Color,
    accentColor: Color,
    tertiaryColor: Color,
) {
    val morphProgress = morphProgressProvider()
    val haloShape = remember(haloMorph, morphProgress) {
        MorphPolygonShape(
            morph = haloMorph,
            progress = (morphProgress * 0.55f).coerceIn(0f, 1f),
            rotationDegrees = 0f,
        )
    }
    val brush = remember(secondaryColor, accentColor, tertiaryColor) {
        Brush.sweepGradient(
            colors = listOf(
                secondaryColor.copy(alpha = 0.28f),
                accentColor.copy(alpha = 0.36f),
                tertiaryColor.copy(alpha = 0.28f),
                secondaryColor.copy(alpha = 0.28f),
            )
        )
    }
    Box(
        modifier = Modifier
            .offset {
                val off = centerOffsetProvider()
                IntOffset(off.x.roundToInt(), off.y.roundToInt())
            }
            .size(size)
            .graphicsLayer {
                val s = centerScaleProvider()
                scaleX = s
                scaleY = s
                val idleSpin = if (reducedMotion) 0f else ambientSecondsState.floatValue * 9f
                rotationZ = -(spinDegreesProvider() + idleSpin) * 0.55f
            }
            .clip(haloShape)
            .background(brush),
    )
}

@Composable
private fun SculptedCenterpieceBody(
    currentMorph: Morph,
    morphProgressProvider: () -> Float,
    spinDegreesProvider: () -> Float,
    ambientSecondsState: FloatState,
    reducedMotion: Boolean,
    darkTheme: Boolean,
    primaryColor: Color,
    accentColor: Color,
    tertiaryColor: Color,
) {
    val morphProgress = morphProgressProvider()
    val centerpieceShape = remember(currentMorph, morphProgress) {
        MorphPolygonShape(
            morph = currentMorph,
            progress = morphProgress,
            rotationDegrees = 0f,
        )
    }
    val brush = remember(primaryColor, accentColor, tertiaryColor) {
        Brush.linearGradient(
            colors = listOf(
                primaryColor,
                accentColor,
                tertiaryColor,
            )
        )
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val idleSpin = if (reducedMotion) 0f else ambientSecondsState.floatValue * 9f
                rotationZ = spinDegreesProvider() + idleSpin
            }
            .clip(centerpieceShape)
            .background(brush)
            .border(
                BorderStroke(
                    2.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(
                        alpha = if (darkTheme) 0.50f else 0.72f,
                    ),
                ),
                centerpieceShape,
            ),
    )
}

@Composable
private fun moodLabel(mood: PaletteMood): String = when (mood) {
    PaletteMood.MONET -> stringResource(R.string.egg_mood_monet)
    PaletteMood.BLOOM -> stringResource(R.string.egg_mood_bloom)
    PaletteMood.SOLAR -> stringResource(R.string.egg_mood_solar)
    PaletteMood.AURORA -> stringResource(R.string.egg_mood_aurora)
    PaletteMood.HOLIDAY -> stringResource(R.string.egg_mood_holiday)
}

private fun highContrastOnColor(background: Color): Color {
    val bgLum = background.luminance()
    val darkInk = Color(0xFF0B0B0B)
    val whiteContrast = (1.0f + 0.05f) / (bgLum + 0.05f)
    val darkContrast = (bgLum + 0.05f) / (darkInk.luminance() + 0.05f)
    return if (whiteContrast >= darkContrast) Color.White else darkInk
}

@Composable
private fun resolveMoodColors(
    mood: PaletteMood,
    darkTheme: Boolean,
    holidayPalette: List<Color>?,
): MoodColors {
    val scheme = MaterialTheme.colorScheme
    return when (mood) {
        PaletteMood.MONET -> MoodColors(
            primary = scheme.primary,
            secondary = scheme.secondary,
            tertiary = scheme.tertiary,
            accent = scheme.primaryContainer,
            onCenterpiece = scheme.onPrimary,
            backdropTint = scheme.primary,
        )

        PaletteMood.BLOOM -> MoodColors(
            primary = Color(0xFF8C46F7),
            secondary = Color(0xFF417BFC),
            tertiary = Color(0xFF28B884),
            accent = Color(0xFFFD7771),
            onCenterpiece = Color.White,
            backdropTint = if (darkTheme) Color(0xFFAE69FC) else Color(0xFF7B42F6),
        )

        PaletteMood.SOLAR -> MoodColors(
            primary = Color(0xFFE85D04),
            secondary = Color(0xFFF48C06),
            tertiary = Color(0xFFD00000),
            accent = Color(0xFFFFBA08),
            onCenterpiece = Color(0xFF1F0D00),
            backdropTint = Color(0xFFF48C06),
        )

        // #00739E with Color.White achieves 5.32:1 WCAG 2.2 AA contrast (up from 3.47:1)
        PaletteMood.AURORA -> MoodColors(
            primary = Color(0xFF00739E),
            secondary = Color(0xFF0096C7),
            tertiary = Color(0xFF2EC4B6),
            accent = Color(0xFF5E60CE),
            onCenterpiece = Color.White,
            backdropTint = Color(0xFF00B4D8),
        )

        PaletteMood.HOLIDAY -> {
            if (holidayPalette != null && holidayPalette.size == 4) {
                MoodColors(
                    primary = holidayPalette[0],
                    secondary = holidayPalette[1],
                    tertiary = holidayPalette[2],
                    accent = holidayPalette[3],
                    onCenterpiece = highContrastOnColor(holidayPalette[0]),
                    backdropTint = holidayPalette[0],
                )
            } else {
                MoodColors(
                    primary = scheme.primary,
                    secondary = scheme.secondary,
                    tertiary = scheme.tertiary,
                    accent = scheme.primaryContainer,
                    onCenterpiece = scheme.onPrimary,
                    backdropTint = scheme.primary,
                )
            }
        }
    }
}

private fun readHolidayPalette(context: Context, darkTheme: Boolean): List<Color>? {
    val raw = try {
        Settings.Secure.getString(context.contentResolver, KEY_HOLIDAY_PALETTE)
    } catch (_: RuntimeException) {
        null
    } ?: return null

    val groups = raw.trim().split(';')
    if (groups.size != 5 || groups[0].isEmpty() || ',' in groups[0]) {
        return null
    }
    val night = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
        Configuration.UI_MODE_NIGHT_YES
    val targetGroup = if (night || darkTheme) groups[1] else groups[2]
    val parts = targetGroup.split(",", limit = 5)
    if (parts.size != 4) return null

    val parsed = ArrayList<Color>(4)
    for (part in parts) {
        if (part.length != 6) return null
        val rgb = part.toIntOrNull(16) ?: return null
        parsed.add(Color(0xFF000000L or rgb.toLong()))
    }
    return parsed
}
