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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.Morph
import com.android.axion.compose.expressive.ExpressiveBlurSurface
import com.android.axion.compose.expressive.ExpressiveMorphButton
import com.android.axion.compose.expressive.ExpressivePolygons
import com.android.axion.compose.expressive.ExpressiveSegmentOption
import com.android.axion.compose.expressive.ExpressiveSegmentedButtonRow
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

    var ambientSeconds by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) return@LaunchedEffect
        var startMillis = -1L
        while (isActive) {
            withInfiniteAnimationFrameMillis { frameMs ->
                if (startMillis < 0L) startMillis = frameMs
                ambientSeconds = (frameMs - startMillis) / 1000f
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
    val orbiterPalette = listOf(primaryColor, secondaryColor, tertiaryColor, accentColor)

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

    val idleSpinDeg = if (reducedMotion) 0f else ambientSeconds * 9f
    val totalRotationDeg = spinDegrees.value + idleSpinDeg
    val haloRotationDeg = -totalRotationDeg * 0.55f

    val centerpieceShape = remember(currentMorph, morphAnim.value, totalRotationDeg) {
        MorphPolygonShape(
            morph = currentMorph,
            progress = morphAnim.value,
            rotationDegrees = totalRotationDeg,
        )
    }
    val haloShape = remember(haloMorph, morphAnim.value, haloRotationDeg) {
        MorphPolygonShape(
            morph = haloMorph,
            progress = (morphAnim.value * 0.55f).coerceIn(0f, 1f),
            rotationDegrees = haloRotationDeg,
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

    val moodOptions = remember(holidayColors) {
        buildList {
            add(ExpressiveSegmentOption(PaletteMood.MONET, "Monet"))
            add(ExpressiveSegmentOption(PaletteMood.BLOOM, "Bloom"))
            add(ExpressiveSegmentOption(PaletteMood.SOLAR, "Solar"))
            add(ExpressiveSegmentOption(PaletteMood.AURORA, "Aurora"))
            if (holidayColors != null) {
                add(ExpressiveSegmentOption(PaletteMood.HOLIDAY, "Holiday"))
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
    ) {
        val arenaWidthPx = with(density) { maxWidth.toPx() }
        val arenaHeightPx = with(density) { maxHeight.toPx() }
        val centerpieceBaseSize = 216.dp
        val centerpieceRadiusPx = with(density) { (centerpieceBaseSize / 2).toPx() }

        // Ambient radial glow canvas behind the playground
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
                .pointerInput(reducedMotion, arenaWidthPx, arenaHeightPx) {
                    val touchSlop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        physicsJob?.cancel()

                        val velocityTracker = VelocityTracker()
                        velocityTracker.addPosition(down.uptimeMillis, down.position)

                        var movedPastSlop = false
                        var multiTouchUsed = false
                        var totalPan = Offset.Zero
                        var scaleLimitBumped = false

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

                                val rawNextScale = centerScale.value * zoom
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
                                    x = (centerOffset.value.x + pan.x).coerceIn(-boundX, boundX),
                                    y = (centerOffset.value.y + pan.y).coerceIn(-boundY, boundY),
                                )

                                scope.launch {
                                    centerScale.snapTo(clampedScale)
                                    spinDegrees.snapTo(spinDegrees.value + rotation)
                                    centerOffset.snapTo(nextOffset)
                                }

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
                                    val effScale = centerScale.value
                                    val boundX = ((arenaWidthPx * 0.5f) - centerpieceRadiusPx * effScale)
                                        .coerceAtLeast(48f)
                                    val boundY = ((arenaHeightPx * 0.36f) - centerpieceRadiusPx * effScale)
                                        .coerceAtLeast(48f)
                                    val nextX = (centerOffset.value.x + pan.x).coerceIn(-boundX, boundX)
                                    val nextY = (centerOffset.value.y + pan.y).coerceIn(-boundY, boundY)

                                    // Impart subtle angular torque when dragging off-center
                                    val centroid = event.calculateCentroid(useCurrent = true)
                                    val rel = centroid - (Offset(arenaWidthPx / 2f, arenaHeightPx / 2f) + centerOffset.value)
                                    val crossTorque = (rel.x * pan.y - rel.y * pan.x) * 0.0008f

                                    scope.launch {
                                        centerOffset.snapTo(Offset(nextX, nextY))
                                        if (!reducedMotion) {
                                            spinDegrees.snapTo(spinDegrees.value + crossTorque)
                                        }
                                    }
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
                                    var pos = centerOffset.value
                                    val effScale = centerScale.value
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

                                        // Exponential air drag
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
                },
            contentAlignment = Alignment.Center,
        ) {
            // Orbiting Harmonic Mini-Polygons
            orbiters.forEach { orbiter ->
                val angleRad = if (reducedMotion) {
                    orbiter.phaseOffsetRad
                } else {
                    orbiter.phaseOffsetRad + ambientSeconds * orbiter.angularSpeedRadPerSec
                }
                val radiusPx = with(density) {
                    (orbiter.orbitRadiusDp.dp * centerScale.value.coerceIn(0.8f, 1.3f)).toPx()
                }
                val ox = centerOffset.value.x + cos(angleRad) * radiusPx
                val oy = centerOffset.value.y + sin(angleRad) * radiusPx
                val orbiterShape = orbiter.preset.toComposeShape()
                val orbiterColor = orbiterPalette[orbiter.colorIndex % orbiterPalette.size]
                val selfSpin = if (reducedMotion) 0f else (angleRad * 57.2958f)

                Box(
                    modifier = Modifier
                        .offset { IntOffset(ox.roundToInt(), oy.roundToInt()) }
                        .size(orbiter.sizeDp.dp)
                        .graphicsLayer {
                            rotationZ = selfSpin
                        }
                        .clip(orbiterShape)
                        .background(orbiterColor.copy(alpha = 0.88f))
                        .border(
                            BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                            orbiterShape,
                        ),
                )
            }

            // Outer Counter-Rotating Sculpted Halo
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            centerOffset.value.x.roundToInt(),
                            centerOffset.value.y.roundToInt(),
                        )
                    }
                    .size(centerpieceBaseSize * 1.24f)
                    .graphicsLayer {
                        scaleX = centerScale.value
                        scaleY = centerScale.value
                    }
                    .clip(haloShape)
                    .background(
                        Brush.sweepGradient(
                            colors = listOf(
                                secondaryColor.copy(alpha = 0.28f),
                                accentColor.copy(alpha = 0.36f),
                                tertiaryColor.copy(alpha = 0.28f),
                                secondaryColor.copy(alpha = 0.28f),
                            )
                        )
                    ),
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
                        scaleX = centerScale.value
                        scaleY = centerScale.value
                    }
                    .clip(centerpieceShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                primaryColor,
                                accentColor,
                                tertiaryColor,
                            )
                        )
                    )
                    .border(
                        BorderStroke(2.dp, Color.White.copy(alpha = if (darkTheme) 0.28f else 0.55f)),
                        centerpieceShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = stringResource(R.string.egg_centerpiece_monogram),
                        style = TextStyle(
                            fontFamily = GoogleSansFlexFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 62.sp,
                            lineHeight = 64.sp,
                            letterSpacing = (-1.5).sp,
                        ).withTabularNums(),
                        color = onCenterpieceColor,
                    )
                    Surface(
                        shape = CircleShape,
                        color = onCenterpieceColor.copy(alpha = 0.16f),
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
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        )
                    }
                }
            }
        }

        // Top ExpressiveOS 2.0 · Android 17 Header Bar
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                ExpressiveBlurSurface(
                    shape = CircleShape,
                    tintColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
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
                                fontSize = 14.sp,
                                lineHeight = 18.sp,
                            ).withTabularNums(),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ) {
                        Text(
                            text = stringResource(
                                R.string.egg_harmonics_counter,
                                orbiters.size,
                                tapCount,
                            ),
                            style = TextStyle(
                                fontFamily = GoogleSansFlexFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                            ).withTabularNums(),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }

                    FilledTonalIconButton(
                        onClick = {
                            haptics.performStepTick()
                            onClose()
                        },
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
            }

            Text(
                text = stringResource(R.string.egg_hint_subtitle),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }

        // Bottom Floating Tonal Palette Switcher & Harmonic Controls
        ExpressiveBlurSurface(
            shape = RoundedCornerShape(28.dp),
            tintColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ExpressiveSegmentedButtonRow(
                    options = moodOptions.map { option ->
                        val localizedLabel = when (option.value) {
                            PaletteMood.MONET -> stringResource(R.string.egg_mood_monet)
                            PaletteMood.BLOOM -> stringResource(R.string.egg_mood_bloom)
                            PaletteMood.SOLAR -> stringResource(R.string.egg_mood_solar)
                            PaletteMood.AURORA -> stringResource(R.string.egg_mood_aurora)
                            PaletteMood.HOLIDAY -> stringResource(R.string.egg_mood_holiday)
                        }
                        option.copy(label = localizedLabel)
                    },
                    selectedValue = selectedMood,
                    onValueSelected = { mood ->
                        selectedMood = mood
                        haptics.performConfirm()
                    },
                )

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
                        Text(text = stringResource(R.string.egg_action_burst))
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
                        Text(text = stringResource(R.string.egg_action_reset))
                    }
                }
            }
        }
    }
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

        PaletteMood.AURORA -> MoodColors(
            primary = Color(0xFF0096C7),
            secondary = Color(0xFF00B4D8),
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
                    onCenterpiece = Color.White,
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
