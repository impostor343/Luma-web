package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.MascotCompanion
import com.example.domain.engine.MascotEngine
import com.example.domain.engine.MascotExpression
import com.example.domain.engine.MascotForm
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LumaDanger
import com.example.ui.theme.parseHexColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Interactive, battery-friendly sculpted non-living companion artwork.
 * - Zero idle background animations (0% GPU/CPU usage while resting).
 * - Tap for tactile squish-and-hop spring physics, playful wink, sparkle burst & haptics.
 * - Long-press for joyful charge-up pop & celebratory star burst.
 */
@Composable
fun LumaMascotView(
    mascotId: String,
    expression: MascotExpression,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    deadlineBadgeCount: Int = 0,
    showDeadlineBadge: Boolean = false,
    interactive: Boolean = true,
    onTapReaction: ((String) -> Unit)? = null
) {
    val companion = remember(mascotId) { MascotEngine.companionById(mascotId) }
    val reducedMotion = LocalReducedMotion.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val scaleX = remember { Animatable(1f) }
    val scaleY = remember { Animatable(1f) }
    val jumpY = remember { Animatable(0f) }
    val tiltDeg = remember { Animatable(0f) }
    val burstProgress = remember { Animatable(0f) }

    var reactionOverride by remember { mutableStateOf<MascotExpression?>(null) }
    var tapCount by remember { mutableIntStateOf(0) }

    val primaryColor = remember(companion.primaryColorHex) { parseHexColor(companion.primaryColorHex) }
    val secondaryColor = remember(companion.secondaryColorHex) { parseHexColor(companion.secondaryColorHex) }
    val accentColor = remember(companion.accentColorHex) { parseHexColor(companion.accentColorHex) }

    val displayExpression = reactionOverride ?: expression

    val interactionModifier = if (interactive) {
        Modifier.pointerInput(companion.id, reducedMotion) {
            detectTapGestures(
                onTap = {
                    val idx = tapCount
                    tapCount++
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    val quip = companion.tapQuips[idx % companion.tapQuips.size]
                    onTapReaction?.invoke(quip)

                    scope.launch {
                        reactionOverride = if (idx % 3 == 2) MascotExpression.CELEBRATE else MascotExpression.VERY_HAPPY
                        if (!reducedMotion) {
                            launch {
                                scaleX.snapTo(1.14f)
                                scaleY.snapTo(0.86f)
                                launch {
                                    scaleX.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium))
                                }
                                launch {
                                    scaleY.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium))
                                }
                            }
                            launch {
                                jumpY.animateTo(-14f, tween(130, easing = FastOutSlowInEasing))
                                jumpY.animateTo(0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow))
                            }
                            launch {
                                val dir = if (idx % 2 == 0) 7f else -7f
                                tiltDeg.animateTo(dir, tween(110))
                                tiltDeg.animateTo(0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium))
                            }
                            launch {
                                burstProgress.snapTo(0.01f)
                                burstProgress.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
                                burstProgress.snapTo(0f)
                            }
                        }
                        delay(850)
                        reactionOverride = null
                    }
                },
                onLongPress = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onTapReaction?.invoke("${companion.name} is cheering for you ★")
                    scope.launch {
                        reactionOverride = MascotExpression.CELEBRATE
                        if (!reducedMotion) {
                            launch {
                                scaleX.animateTo(0.88f, tween(120))
                                scaleX.animateTo(1.12f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium))
                                scaleX.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow))
                            }
                            launch {
                                scaleY.animateTo(0.88f, tween(120))
                                scaleY.animateTo(1.12f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium))
                                scaleY.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow))
                            }
                            launch {
                                jumpY.animateTo(-20f, tween(160, easing = FastOutSlowInEasing))
                                jumpY.animateTo(0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow))
                            }
                            launch {
                                burstProgress.snapTo(0.01f)
                                burstProgress.animateTo(1f, tween(680, easing = FastOutSlowInEasing))
                                burstProgress.snapTo(0f)
                            }
                        }
                        delay(1100)
                        reactionOverride = null
                    }
                }
            )
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .size(size)
            .semantics {
                contentDescription = "${companion.name}, ${companion.archetype}, feeling ${displayExpression.label}"
                if (interactive) role = Role.Button
            }
            .then(interactionModifier),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    this.scaleX = scaleX.value
                    this.scaleY = scaleY.value
                    this.translationY = jumpY.value
                    this.rotationZ = tiltDeg.value
                }
        ) {
            drawSculptedCompanion(
                companion = companion,
                expression = displayExpression,
                primary = primaryColor,
                secondary = secondaryColor,
                accent = accentColor,
                burst = burstProgress.value,
                hopFraction = (-jumpY.value / 20f).coerceIn(0f, 1f)
            )
        }

        if (showDeadlineBadge && deadlineBadgeCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = (-2).dp)
                    .clip(CircleShape)
                    .background(LumaDanger)
                    .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (deadlineBadgeCount > 99) "99+" else "$deadlineBadgeCount",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

private fun DrawScope.drawSculptedCompanion(
    companion: MascotCompanion,
    expression: MascotExpression,
    primary: Color,
    secondary: Color,
    accent: Color,
    burst: Float,
    hopFraction: Float
) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h * 0.48f
    val r = minOf(w, h) * 0.36f

    // 1. Soft ambient mood glow behind object
    val auraColor = when (expression) {
        MascotExpression.CELEBRATE -> Color(0xFFF59E0B)
        MascotExpression.VERY_HAPPY -> Color(0xFFEC4899)
        MascotExpression.PANIC, MascotExpression.ANGRY -> Color(0xFFEF4444)
        MascotExpression.SLEEPY, MascotExpression.RESTING -> Color(0xFF818CF8)
        MascotExpression.FOCUSED -> Color(0xFF38BDF8)
        else -> primary
    }
    drawCircle(
        brush = Brush.radialGradient(
            0f to auraColor.copy(alpha = 0.24f + burst * 0.16f),
            0.7f to auraColor.copy(alpha = 0.06f),
            1f to Color.Transparent,
            center = Offset(cx, cy),
            radius = r * 1.42f
        ),
        radius = r * 1.42f,
        center = Offset(cx, cy)
    )

    // 2. Grounded soft floating shadow (shrinks subtly when hopping)
    val shadowScale = 1f - hopFraction * 0.35f
    drawOval(
        color = Color.Black.copy(alpha = 0.14f * shadowScale),
        topLeft = Offset(cx - r * 0.65f * shadowScale, h * 0.87f),
        size = Size(r * 1.30f * shadowScale, h * 0.075f * shadowScale)
    )

    // 3. Draw distinct non-living sculpted body
    var faceCenterY = cy
    var isDarkVisor = false
    when (companion.form) {
        MascotForm.MOON_ORB -> {
            // Back orbital halo
            rotate(degrees = -18f, pivot = Offset(cx, cy)) {
                drawArc(
                    color = accent.copy(alpha = 0.45f),
                    startAngle = 185f,
                    sweepAngle = 170f,
                    useCenter = false,
                    topLeft = Offset(cx - r * 1.32f, cy - r * 0.34f),
                    size = Size(r * 2.64f, r * 0.68f),
                    style = Stroke(width = w * 0.032f, cap = StrokeCap.Round)
                )
            }
            // Sculpted 3D pearlescent sphere
            drawCircle(
                brush = Brush.radialGradient(
                    0f to Color.White,
                    0.35f to secondary,
                    0.82f to primary,
                    1f to accent,
                    center = Offset(cx - r * 0.28f, cy - r * 0.32f),
                    radius = r * 1.45f
                ),
                radius = r,
                center = Offset(cx, cy)
            )
            // Glossy studio specular arc
            drawOval(
                color = Color.White.copy(alpha = 0.58f),
                topLeft = Offset(cx - r * 0.52f, cy - r * 0.74f),
                size = Size(r * 0.48f, r * 0.24f)
            )
            // Front orbital halo & orbiting mini moonlet
            rotate(degrees = -18f, pivot = Offset(cx, cy)) {
                drawArc(
                    brush = Brush.horizontalGradient(listOf(primary, Color.White.copy(alpha = 0.9f), primary)),
                    startAngle = 5f,
                    sweepAngle = 170f,
                    useCenter = false,
                    topLeft = Offset(cx - r * 1.32f, cy - r * 0.34f),
                    size = Size(r * 2.64f, r * 0.68f),
                    style = Stroke(width = w * 0.034f, cap = StrokeCap.Round)
                )
                drawCircle(
                    color = Color.White,
                    radius = w * 0.042f,
                    center = Offset(cx + r * 1.22f, cy + r * 0.10f)
                )
            }
        }

        MascotForm.POCKET_BOT -> {
            isDarkVisor = true
            faceCenterY = cy + r * 0.04f
            // Antenna stem & glowing tip
            drawLine(
                color = accent,
                start = Offset(cx, cy - r * 0.86f),
                end = Offset(cx, cy - r * 1.18f),
                strokeWidth = w * 0.032f,
                cap = StrokeCap.Round
            )
            drawCircle(color = primary, radius = w * 0.055f, center = Offset(cx, cy - r * 1.20f))
            drawCircle(color = Color.White.copy(alpha = 0.7f), radius = w * 0.02f, center = Offset(cx - w * 0.015f, cy - r * 1.22f))

            // Side ear pods
            drawRoundRect(
                color = accent,
                topLeft = Offset(cx - r * 1.12f, cy - r * 0.22f),
                size = Size(r * 0.22f, r * 0.48f),
                cornerRadius = CornerRadius(r * 0.12f, r * 0.12f)
            )
            drawRoundRect(
                color = accent,
                topLeft = Offset(cx + r * 0.90f, cy - r * 0.22f),
                size = Size(r * 0.22f, r * 0.48f),
                cornerRadius = CornerRadius(r * 0.12f, r * 0.12f)
            )

            // Brushed ceramic/titanium shell
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color.White, secondary, primary.copy(alpha = 0.55f)),
                    start = Offset(cx - r, cy - r),
                    end = Offset(cx + r, cy + r)
                ),
                topLeft = Offset(cx - r * 0.96f, cy - r * 0.86f),
                size = Size(r * 1.92f, r * 1.72f),
                cornerRadius = CornerRadius(r * 0.56f, r * 0.56f)
            )
            drawRoundRect(
                color = accent.copy(alpha = 0.35f),
                topLeft = Offset(cx - r * 0.96f, cy - r * 0.86f),
                size = Size(r * 1.92f, r * 1.72f),
                cornerRadius = CornerRadius(r * 0.56f, r * 0.56f),
                style = Stroke(width = w * 0.022f)
            )

            // Matte obsidian OLED visor screen
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF141822), Color(0xFF0A0D12)),
                    startY = cy - r * 0.54f,
                    endY = cy + r * 0.58f
                ),
                topLeft = Offset(cx - r * 0.72f, cy - r * 0.52f),
                size = Size(r * 1.44f, r * 1.08f),
                cornerRadius = CornerRadius(r * 0.36f, r * 0.36f)
            )
            // Subtle glass reflection streak on visor
            drawLine(
                color = Color.White.copy(alpha = 0.18f),
                start = Offset(cx - r * 0.52f, cy - r * 0.36f),
                end = Offset(cx - r * 0.16f, cy - r * 0.36f),
                strokeWidth = w * 0.024f,
                cap = StrokeCap.Round
            )
        }

        MascotForm.ORIGAMI_LANTERN -> {
            faceCenterY = cy + r * 0.10f
            // Left & right folded origami ears
            val leftEar = Path().apply {
                moveTo(cx - r * 0.76f, cy - r * 0.24f)
                lineTo(cx - r * 0.62f, cy - r * 1.12f)
                lineTo(cx - r * 0.10f, cy - r * 0.64f)
                close()
            }
            val rightEar = Path().apply {
                moveTo(cx + r * 0.76f, cy - r * 0.24f)
                lineTo(cx + r * 0.62f, cy - r * 1.12f)
                lineTo(cx + r * 0.10f, cy - r * 0.64f)
                close()
            }
            drawPath(leftEar, color = accent)
            drawPath(rightEar, color = accent.copy(alpha = 0.88f))

            // Main folded hexagonal lantern head
            val body = Path().apply {
                moveTo(cx, cy - r * 0.72f)
                lineTo(cx + r * 0.94f, cy - r * 0.20f)
                lineTo(cx + r * 0.74f, cy + r * 0.72f)
                lineTo(cx, cy + r * 0.96f)
                lineTo(cx - r * 0.74f, cy + r * 0.72f)
                lineTo(cx - r * 0.94f, cy - r * 0.20f)
                close()
            }
            drawPath(
                path = body,
                brush = Brush.radialGradient(
                    0f to Color.White,
                    0.35f to secondary,
                    0.82f to primary,
                    1f to accent,
                    center = Offset(cx, cy + r * 0.04f),
                    radius = r * 1.15f
                )
            )
            // Subtle origami fold creases
            drawLine(
                color = Color.White.copy(alpha = 0.45f),
                start = Offset(cx, cy - r * 0.72f),
                end = Offset(cx, cy + r * 0.96f),
                strokeWidth = w * 0.015f
            )
            drawPath(
                path = body,
                color = accent.copy(alpha = 0.4f),
                style = Stroke(width = w * 0.02f, join = StrokeJoin.Round)
            )
        }

        MascotForm.CRYSTAL_PRISM -> {
            val diamond = Path().apply {
                moveTo(cx, cy - r * 1.12f)
                lineTo(cx + r * 0.92f, cy - r * 0.08f)
                lineTo(cx + r * 0.56f, cy + r * 0.88f)
                lineTo(cx, cy + r * 1.06f)
                lineTo(cx - r * 0.56f, cy + r * 0.88f)
                lineTo(cx - r * 0.92f, cy - r * 0.08f)
                close()
            }
            drawPath(
                path = diamond,
                brush = Brush.linearGradient(
                    colors = listOf(secondary, primary, accent),
                    start = Offset(cx - r * 0.7f, cy - r),
                    end = Offset(cx + r * 0.8f, cy + r)
                )
            )
            // Refracted inner top-left bright facet
            val facet = Path().apply {
                moveTo(cx, cy - r * 1.12f)
                lineTo(cx + r * 0.42f, cy - r * 0.20f)
                lineTo(cx - r * 0.42f, cy - r * 0.20f)
                close()
            }
            drawPath(facet, color = Color.White.copy(alpha = 0.42f))
            // Floating micro crystal shards
            drawCircle(color = primary.copy(alpha = 0.75f), radius = w * 0.036f, center = Offset(cx - r * 1.06f, cy - r * 0.62f))
            drawCircle(color = secondary, radius = w * 0.03f, center = Offset(cx + r * 1.08f, cy + r * 0.34f))
            drawPath(diamond, color = Color.White.copy(alpha = 0.55f), style = Stroke(width = w * 0.02f, join = StrokeJoin.Round))
        }

        MascotForm.CLOUD_CHARM -> {
            faceCenterY = cy + r * 0.08f
            val cloudBrush = Brush.radialGradient(
                0f to Color.White,
                0.55f to secondary,
                1f to primary.copy(alpha = 0.65f),
                center = Offset(cx - r * 0.2f, cy - r * 0.25f),
                radius = r * 1.45f
            )
            // Sculpted multi-lobe ceramic cloud
            drawCircle(brush = cloudBrush, radius = r * 0.64f, center = Offset(cx - r * 0.46f, cy + r * 0.14f))
            drawCircle(brush = cloudBrush, radius = r * 0.64f, center = Offset(cx + r * 0.46f, cy + r * 0.14f))
            drawCircle(brush = cloudBrush, radius = r * 0.78f, center = Offset(cx, cy - r * 0.14f))
            drawRoundRect(
                brush = cloudBrush,
                topLeft = Offset(cx - r * 0.76f, cy + r * 0.02f),
                size = Size(r * 1.52f, r * 0.76f),
                cornerRadius = CornerRadius(r * 0.38f, r * 0.38f)
            )
            // Floating golden star charm at top-right
            drawTinyStar(
                center = Offset(cx + r * 0.88f, cy - r * 0.74f),
                outerRadius = w * 0.072f,
                color = Color(0xFFFACC15)
            )
        }

        MascotForm.SOLAR_DIAL -> {
            // 8 minimalist precision corona ticks
            for (i in 0 until 8) {
                val angle = (i * 45.0) * PI / 180.0
                val inner = r * 1.08f
                val outer = r * (if (i % 2 == 0) 1.32f else 1.22f)
                drawLine(
                    color = primary.copy(alpha = if (i % 2 == 0) 0.95f else 0.55f),
                    start = Offset(cx + cos(angle).toFloat() * inner, cy + sin(angle).toFloat() * inner),
                    end = Offset(cx + cos(angle).toFloat() * outer, cy + sin(angle).toFloat() * outer),
                    strokeWidth = w * 0.032f,
                    cap = StrokeCap.Round
                )
            }
            // Brushed warm solar medallion
            drawCircle(
                brush = Brush.radialGradient(
                    0f to Color.White,
                    0.35f to secondary,
                    0.82f to primary,
                    1f to accent,
                    center = Offset(cx - r * 0.24f, cy - r * 0.28f),
                    radius = r * 1.35f
                ),
                radius = r * 0.94f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.45f),
                radius = r * 0.82f,
                center = Offset(cx, cy),
                style = Stroke(width = w * 0.015f)
            )
        }
    }

    // 4. Crisp Expressive Face (adapts color for OLED visor vs ceramic body)
    val ink = if (isDarkVisor) primary else Color(0xFF14171F)
    val cheekColor = if (isDarkVisor) primary.copy(alpha = 0.28f) else Color(0xFFFB7185).copy(alpha = 0.34f)
    drawMinimalistFace(
        cx = cx,
        cy = faceCenterY,
        r = r * (if (isDarkVisor) 0.78f else 0.86f),
        expression = expression,
        ink = ink,
        cheekColor = cheekColor,
        glowAccent = primary,
        isDarkVisor = isDarkVisor
    )

    // 5. One-shot tap/hold celebration burst particles (stops at 0f when idle!)
    if (burst > 0.01f && burst < 0.99f) {
        val alpha = (1f - burst).coerceIn(0f, 1f)
        drawCircle(
            color = primary.copy(alpha = alpha * 0.5f),
            radius = r * (0.95f + burst * 0.55f),
            center = Offset(cx, cy),
            style = Stroke(width = w * 0.025f * alpha)
        )
        for (i in 0 until 6) {
            val angle = (i * 60.0 - 30.0) * PI / 180.0
            val dist = r * (0.9f + burst * 0.55f)
            val px = cx + cos(angle).toFloat() * dist
            val py = cy + sin(angle).toFloat() * dist
            drawTinyStar(
                center = Offset(px, py),
                outerRadius = w * (0.055f * alpha),
                color = (if (i % 2 == 0) primary else Color(0xFFFACC15)).copy(alpha = alpha)
            )
        }
    }
}

private fun DrawScope.drawMinimalistFace(
    cx: Float,
    cy: Float,
    r: Float,
    expression: MascotExpression,
    ink: Color,
    cheekColor: Color,
    glowAccent: Color,
    isDarkVisor: Boolean
) {
    val eyeDx = r * 0.34f
    val eyeY = cy - r * 0.05f
    val strokeW = r * 0.095f
    val highlightColor = if (isDarkVisor) Color.White.copy(alpha = 0.88f) else Color.White

    // 1. Contextual cheek flush (warm blush for happy/encouraging, soft rose for crying, crimson heat for angry)
    when (expression) {
        MascotExpression.HAPPY,
        MascotExpression.VERY_HAPPY,
        MascotExpression.CELEBRATE,
        MascotExpression.ENCOURAGING -> {
            drawOval(cheekColor, Offset(cx - eyeDx - r * 0.24f, eyeY + r * 0.16f), Size(r * 0.28f, r * 0.14f))
            drawOval(cheekColor, Offset(cx + eyeDx - r * 0.04f, eyeY + r * 0.16f), Size(r * 0.28f, r * 0.14f))
        }
        MascotExpression.CRYING, MascotExpression.SAD -> {
            val softFlush = if (isDarkVisor) glowAccent.copy(alpha = 0.22f) else Color(0xFFFDA4AF).copy(alpha = 0.36f)
            drawOval(softFlush, Offset(cx - eyeDx - r * 0.22f, eyeY + r * 0.16f), Size(r * 0.26f, r * 0.13f))
            drawOval(softFlush, Offset(cx + eyeDx - r * 0.04f, eyeY + r * 0.16f), Size(r * 0.26f, r * 0.13f))
        }
        MascotExpression.ANGRY -> {
            val heatFlush = Color(0xFFEF4444).copy(alpha = if (isDarkVisor) 0.28f else 0.24f)
            drawOval(heatFlush, Offset(cx - eyeDx - r * 0.24f, eyeY + r * 0.10f), Size(r * 0.30f, r * 0.16f))
            drawOval(heatFlush, Offset(cx + eyeDx - r * 0.06f, eyeY + r * 0.10f), Size(r * 0.30f, r * 0.16f))
        }
        else -> Unit
    }

    // 2. Expressive Eyes, Brows & Real Tear / Sweat Physics
    when (expression) {
        MascotExpression.VERY_HAPPY -> {
            // Joyful lifted crescent laughing eyes + cheerful brows
            drawArc(ink, 200f, 140f, false, Offset(cx - eyeDx - r * 0.15f, eyeY - r * 0.10f), Size(r * 0.30f, r * 0.26f), style = Stroke(strokeW * 1.05f, cap = StrokeCap.Round))
            drawArc(ink, 200f, 140f, false, Offset(cx + eyeDx - r * 0.15f, eyeY - r * 0.10f), Size(r * 0.30f, r * 0.26f), style = Stroke(strokeW * 1.05f, cap = StrokeCap.Round))
            drawArc(ink.copy(alpha = 0.65f), 210f, 120f, false, Offset(cx - eyeDx - r * 0.14f, eyeY - r * 0.26f), Size(r * 0.28f, r * 0.14f), style = Stroke(strokeW * 0.55f, cap = StrokeCap.Round))
            drawArc(ink.copy(alpha = 0.65f), 210f, 120f, false, Offset(cx + eyeDx - r * 0.14f, eyeY - r * 0.26f), Size(r * 0.28f, r * 0.14f), style = Stroke(strokeW * 0.55f, cap = StrokeCap.Round))
        }

        MascotExpression.ENCOURAGING -> {
            // Warm playful wink: glossy open left eye + cheerful winking right eye
            drawGlossyEye(Offset(cx - eyeDx, eyeY), r * 0.115f, r * 0.145f, ink, highlightColor)
            drawArc(ink, 200f, 140f, false, Offset(cx + eyeDx - r * 0.15f, eyeY - r * 0.08f), Size(r * 0.30f, r * 0.24f), style = Stroke(strokeW * 1.05f, cap = StrokeCap.Round))
            // Gently lifted encouraging brows
            drawArc(ink.copy(alpha = 0.65f), 210f, 120f, false, Offset(cx - eyeDx - r * 0.13f, eyeY - r * 0.26f), Size(r * 0.26f, r * 0.12f), style = Stroke(strokeW * 0.55f, cap = StrokeCap.Round))
            drawArc(ink.copy(alpha = 0.65f), 210f, 120f, false, Offset(cx + eyeDx - r * 0.13f, eyeY - r * 0.24f), Size(r * 0.26f, r * 0.12f), style = Stroke(strokeW * 0.55f, cap = StrokeCap.Round))
        }

        MascotExpression.CELEBRATE -> {
            val starTint = if (isDarkVisor) Color(0xFFFACC15) else ink
            drawTinyStar(Offset(cx - eyeDx, eyeY), r * 0.20f, starTint)
            drawTinyStar(Offset(cx + eyeDx, eyeY), r * 0.20f, starTint)
            drawCircle(Color.White.copy(alpha = 0.9f), r * 0.045f, Offset(cx - eyeDx, eyeY))
            drawCircle(Color.White.copy(alpha = 0.9f), r * 0.045f, Offset(cx + eyeDx, eyeY))
            // Subtle celebratory sparkles near temples
            drawTinyStar(Offset(cx - r * 0.78f, cy - r * 0.52f), r * 0.09f, Color(0xFFFACC15))
            drawTinyStar(Offset(cx + r * 0.80f, cy - r * 0.48f), r * 0.08f, Color(0xFFFACC15))
        }

        MascotExpression.SLEEPY, MascotExpression.RESTING -> {
            // Peaceful closed lids with delicate outer lash curves
            drawArc(ink, 18f, 144f, false, Offset(cx - eyeDx - r * 0.15f, eyeY - r * 0.06f), Size(r * 0.30f, r * 0.20f), style = Stroke(strokeW, cap = StrokeCap.Round))
            drawArc(ink, 18f, 144f, false, Offset(cx + eyeDx - r * 0.15f, eyeY - r * 0.06f), Size(r * 0.30f, r * 0.20f), style = Stroke(strokeW, cap = StrokeCap.Round))
            // Delicate outer lashes
            drawLine(ink.copy(alpha = 0.7f), Offset(cx - eyeDx - r * 0.14f, eyeY + r * 0.06f), Offset(cx - eyeDx - r * 0.20f, eyeY + r * 0.11f), strokeW * 0.55f, StrokeCap.Round)
            drawLine(ink.copy(alpha = 0.7f), Offset(cx + eyeDx + r * 0.14f, eyeY + r * 0.06f), Offset(cx + eyeDx + r * 0.20f, eyeY + r * 0.11f), strokeW * 0.55f, StrokeCap.Round)
        }

        MascotExpression.PANIC -> {
            // Startled wide sclera + dark rim + tiny trembling dilated pupils
            val sclera = if (isDarkVisor) Color(0xFFE2E8F0) else Color.White
            drawCircle(sclera, r * 0.165f, Offset(cx - eyeDx, eyeY))
            drawCircle(sclera, r * 0.165f, Offset(cx + eyeDx, eyeY))
            drawCircle(ink, r * 0.165f, Offset(cx - eyeDx, eyeY), style = Stroke(strokeW * 0.78f))
            drawCircle(ink, r * 0.165f, Offset(cx + eyeDx, eyeY), style = Stroke(strokeW * 0.78f))
            drawCircle(if (isDarkVisor) Color(0xFF0F172A) else ink, r * 0.052f, Offset(cx - eyeDx, eyeY))
            drawCircle(if (isDarkVisor) Color(0xFF0F172A) else ink, r * 0.052f, Offset(cx + eyeDx, eyeY))
            drawCircle(Color.White, r * 0.024f, Offset(cx - eyeDx + r * 0.02f, eyeY - r * 0.02f))
            drawCircle(Color.White, r * 0.024f, Offset(cx + eyeDx + r * 0.02f, eyeY - r * 0.02f))
            // High alarmed brows
            drawArc(ink.copy(alpha = 0.85f), 200f, 130f, false, Offset(cx - eyeDx - r * 0.14f, eyeY - r * 0.34f), Size(r * 0.28f, r * 0.15f), style = Stroke(strokeW * 0.65f, cap = StrokeCap.Round))
            drawArc(ink.copy(alpha = 0.85f), 210f, 130f, false, Offset(cx + eyeDx - r * 0.14f, eyeY - r * 0.34f), Size(r * 0.28f, r * 0.15f), style = Stroke(strokeW * 0.65f, cap = StrokeCap.Round))
        }

        MascotExpression.ANGRY -> {
            val angerRed = Color(0xFFEF4444)
            // Intense narrowed eyes with fierce specular glint
            drawGlossyEye(Offset(cx - eyeDx, eyeY + r * 0.04f), r * 0.115f, r * 0.105f, ink, highlightColor)
            drawGlossyEye(Offset(cx + eyeDx, eyeY + r * 0.04f), r * 0.115f, r * 0.105f, ink, highlightColor)
            // Heavy V-furrowed brows pressing over eyes
            drawLine(angerRed, Offset(cx - eyeDx - r * 0.18f, eyeY - r * 0.17f), Offset(cx - eyeDx + r * 0.16f, eyeY - r * 0.03f), strokeW * 1.05f, StrokeCap.Round)
            drawLine(angerRed, Offset(cx + eyeDx + r * 0.18f, eyeY - r * 0.17f), Offset(cx + eyeDx - r * 0.16f, eyeY - r * 0.03f), strokeW * 1.05f, StrokeCap.Round)
            // Crisp tension mark at upper right
            val vx = cx + r * 0.72f
            val vy = cy - r * 0.54f
            val vs = r * 0.09f
            drawArc(angerRed, 15f, 80f, false, Offset(vx - vs * 1.6f, vy - vs * 1.6f), Size(vs * 1.5f, vs * 1.5f), style = Stroke(strokeW * 0.55f, cap = StrokeCap.Round))
            drawArc(angerRed, 195f, 80f, false, Offset(vx + vs * 0.1f, vy + vs * 0.1f), Size(vs * 1.5f, vs * 1.5f), style = Stroke(strokeW * 0.55f, cap = StrokeCap.Round))
            drawArc(angerRed, 105f, 80f, false, Offset(vx + vs * 0.1f, vy - vs * 1.6f), Size(vs * 1.5f, vs * 1.5f), style = Stroke(strokeW * 0.55f, cap = StrokeCap.Round))
            drawArc(angerRed, 285f, 80f, false, Offset(vx - vs * 1.6f, vy + vs * 0.1f), Size(vs * 1.5f, vs * 1.5f), style = Stroke(strokeW * 0.55f, cap = StrokeCap.Round))
        }

        MascotExpression.FOCUSED -> {
            // Sleek determined concentrated eyes + steady low brows
            drawRoundRect(ink, Offset(cx - eyeDx - r * 0.15f, eyeY - r * 0.055f), Size(r * 0.30f, r * 0.135f), CornerRadius(r * 0.07f, r * 0.07f))
            drawRoundRect(ink, Offset(cx + eyeDx - r * 0.15f, eyeY - r * 0.055f), Size(r * 0.30f, r * 0.135f), CornerRadius(r * 0.07f, r * 0.07f))
            drawCircle(highlightColor.copy(alpha = 0.9f), r * 0.032f, Offset(cx - eyeDx + r * 0.06f, eyeY - r * 0.01f))
            drawCircle(highlightColor.copy(alpha = 0.9f), r * 0.032f, Offset(cx + eyeDx + r * 0.06f, eyeY - r * 0.01f))
            drawLine(ink.copy(alpha = 0.8f), Offset(cx - eyeDx - r * 0.16f, eyeY - r * 0.15f), Offset(cx - eyeDx + r * 0.15f, eyeY - r * 0.11f), strokeW * 0.65f, StrokeCap.Round)
            drawLine(ink.copy(alpha = 0.8f), Offset(cx + eyeDx + r * 0.16f, eyeY - r * 0.15f), Offset(cx + eyeDx - r * 0.15f, eyeY - r * 0.11f), strokeW * 0.65f, StrokeCap.Round)
        }

        MascotExpression.CURIOUS -> {
            // Asymmetric inquisitive glossy eyes + one raised eyebrow
            drawGlossyEye(Offset(cx - eyeDx, eyeY), r * 0.13f, r * 0.15f, ink, highlightColor)
            drawGlossyEye(Offset(cx + eyeDx, eyeY - r * 0.02f), r * 0.095f, r * 0.11f, ink, highlightColor)
            drawArc(ink.copy(alpha = 0.78f), 205f, 130f, false, Offset(cx - eyeDx - r * 0.14f, eyeY - r * 0.32f), Size(r * 0.28f, r * 0.15f), style = Stroke(strokeW * 0.65f, cap = StrokeCap.Round))
            drawLine(ink.copy(alpha = 0.78f), Offset(cx + eyeDx - r * 0.11f, eyeY - r * 0.19f), Offset(cx + eyeDx + r * 0.13f, eyeY - r * 0.17f), strokeW * 0.65f, StrokeCap.Round)
        }

        MascotExpression.CRYING -> {
            // REAL TEARS: glossy watery eyes + pooled lower eyelid tear meniscus + translucent streaming tear trails with specular catchlights
            drawGlossyEye(Offset(cx - eyeDx, eyeY + r * 0.02f), r * 0.125f, r * 0.135f, ink, highlightColor, wateryShimmer = true)
            drawGlossyEye(Offset(cx + eyeDx, eyeY + r * 0.02f), r * 0.125f, r * 0.135f, ink, highlightColor, wateryShimmer = true)

            // Glistening watery tear pools hugging lower eyelids
            drawTearPool(Offset(cx - eyeDx, eyeY + r * 0.135f), r * 0.14f, r * 0.065f)
            drawTearPool(Offset(cx + eyeDx, eyeY + r * 0.135f), r * 0.14f, r * 0.065f)

            // Streaming organic translucent tear trails running down both cheeks
            drawRealisticTearStream(
                origin = Offset(cx - eyeDx - r * 0.04f, eyeY + r * 0.15f),
                curveOutward = -r * 0.06f,
                length = r * 0.34f,
                width = r * 0.095f
            )
            drawRealisticTearStream(
                origin = Offset(cx + eyeDx + r * 0.04f, eyeY + r * 0.15f),
                curveOutward = r * 0.06f,
                length = r * 0.34f,
                width = r * 0.095f
            )
            // Secondary delicate glistening fallen droplet bead on right cheek
            drawSculptedWaterDrop(
                center = Offset(cx + eyeDx + r * 0.13f, eyeY + r * 0.52f),
                width = r * 0.07f,
                height = r * 0.105f
            )

            // Deeply upturned pleading/sad eyebrows
            drawLine(ink.copy(alpha = 0.85f), Offset(cx - eyeDx - r * 0.17f, eyeY - r * 0.13f), Offset(cx - eyeDx + r * 0.12f, eyeY - r * 0.25f), strokeW * 0.72f, StrokeCap.Round)
            drawLine(ink.copy(alpha = 0.85f), Offset(cx + eyeDx + r * 0.17f, eyeY - r * 0.13f), Offset(cx + eyeDx - r * 0.12f, eyeY - r * 0.25f), strokeW * 0.72f, StrokeCap.Round)
        }

        MascotExpression.SAD -> {
            // Misty glistening downcast eyes (welling up without spilling yet)
            drawGlossyEye(Offset(cx - eyeDx, eyeY + r * 0.04f), r * 0.115f, r * 0.13f, ink, highlightColor, wateryShimmer = true)
            drawGlossyEye(Offset(cx + eyeDx, eyeY + r * 0.04f), r * 0.115f, r * 0.13f, ink, highlightColor, wateryShimmer = true)
            drawTearPool(Offset(cx - eyeDx, eyeY + r * 0.155f), r * 0.115f, r * 0.048f)
            drawTearPool(Offset(cx + eyeDx, eyeY + r * 0.155f), r * 0.115f, r * 0.048f)
            // Upturned gentle sad brows
            drawLine(ink.copy(alpha = 0.78f), Offset(cx - eyeDx - r * 0.16f, eyeY - r * 0.12f), Offset(cx - eyeDx + r * 0.12f, eyeY - r * 0.22f), strokeW * 0.7f, StrokeCap.Round)
            drawLine(ink.copy(alpha = 0.78f), Offset(cx + eyeDx + r * 0.16f, eyeY - r * 0.12f), Offset(cx + eyeDx - r * 0.12f, eyeY - r * 0.22f), strokeW * 0.7f, StrokeCap.Round)
        }

        MascotExpression.DISAPPOINTED -> {
            // Heavy half-lidded tired gaze
            drawArc(ink, 0f, 180f, true, Offset(cx - eyeDx - r * 0.12f, eyeY - r * 0.07f), Size(r * 0.24f, r * 0.22f))
            drawArc(ink, 0f, 180f, true, Offset(cx + eyeDx - r * 0.12f, eyeY - r * 0.07f), Size(r * 0.24f, r * 0.22f))
            // Heavy top eyelid lines
            drawLine(ink, Offset(cx - eyeDx - r * 0.15f, eyeY + r * 0.02f), Offset(cx - eyeDx + r * 0.14f, eyeY + r * 0.05f), strokeW * 0.85f, StrokeCap.Round)
            drawLine(ink, Offset(cx + eyeDx + r * 0.15f, eyeY + r * 0.02f), Offset(cx + eyeDx - r * 0.14f, eyeY + r * 0.05f), strokeW * 0.85f, StrokeCap.Round)
            drawCircle(highlightColor.copy(alpha = 0.85f), r * 0.03f, Offset(cx - eyeDx + r * 0.03f, eyeY + r * 0.09f))
            drawCircle(highlightColor.copy(alpha = 0.85f), r * 0.03f, Offset(cx + eyeDx + r * 0.03f, eyeY + r * 0.09f))
            // Flat weary brows
            drawLine(ink.copy(alpha = 0.65f), Offset(cx - eyeDx - r * 0.15f, eyeY - r * 0.12f), Offset(cx - eyeDx + r * 0.12f, eyeY - r * 0.14f), strokeW * 0.62f, StrokeCap.Round)
            drawLine(ink.copy(alpha = 0.65f), Offset(cx + eyeDx + r * 0.15f, eyeY - r * 0.12f), Offset(cx + eyeDx - r * 0.12f, eyeY - r * 0.14f), strokeW * 0.62f, StrokeCap.Round)
        }

        MascotExpression.WORRIED -> {
            // Anxious glossy eyes + deeply furrowed worried brows + sculpted glossy temple sweat bead
            drawGlossyEye(Offset(cx - eyeDx, eyeY + r * 0.02f), r * 0.115f, r * 0.135f, ink, highlightColor)
            drawGlossyEye(Offset(cx + eyeDx, eyeY + r * 0.02f), r * 0.115f, r * 0.135f, ink, highlightColor)
            drawLine(ink.copy(alpha = 0.82f), Offset(cx - eyeDx - r * 0.16f, eyeY - r * 0.12f), Offset(cx - eyeDx + r * 0.12f, eyeY - r * 0.24f), strokeW * 0.72f, StrokeCap.Round)
            drawLine(ink.copy(alpha = 0.82f), Offset(cx + eyeDx + r * 0.16f, eyeY - r * 0.12f), Offset(cx + eyeDx - r * 0.12f, eyeY - r * 0.24f), strokeW * 0.72f, StrokeCap.Round)
            drawSculptedWaterDrop(
                center = Offset(cx + eyeDx + r * 0.26f, eyeY - r * 0.16f),
                width = r * 0.11f,
                height = r * 0.18f
            )
        }

        else -> {
            // NEUTRAL / HAPPY — rich sculpted glossy eyes with dual specular catchlights
            drawGlossyEye(Offset(cx - eyeDx, eyeY), r * 0.11f, r * 0.145f, ink, highlightColor)
            drawGlossyEye(Offset(cx + eyeDx, eyeY), r * 0.11f, r * 0.145f, ink, highlightColor)
            if (expression == MascotExpression.HAPPY) {
                drawArc(ink.copy(alpha = 0.55f), 210f, 120f, false, Offset(cx - eyeDx - r * 0.12f, eyeY - r * 0.25f), Size(r * 0.24f, r * 0.11f), style = Stroke(strokeW * 0.5f, cap = StrokeCap.Round))
                drawArc(ink.copy(alpha = 0.55f), 210f, 120f, false, Offset(cx + eyeDx - r * 0.12f, eyeY - r * 0.25f), Size(r * 0.24f, r * 0.11f), style = Stroke(strokeW * 0.5f, cap = StrokeCap.Round))
            }
        }
    }

    // 3. Expressive Mouth
    val mouthY = cy + r * 0.26f
    when (expression) {
        MascotExpression.VERY_HAPPY, MascotExpression.CELEBRATE -> {
            // Open joyful beaming D-smile with warm tongue highlight
            val mouthPath = Path().apply {
                moveTo(cx - r * 0.21f, mouthY - r * 0.04f)
                lineTo(cx + r * 0.21f, mouthY - r * 0.04f)
                cubicTo(
                    cx + r * 0.19f, mouthY + r * 0.22f,
                    cx - r * 0.19f, mouthY + r * 0.22f,
                    cx - r * 0.21f, mouthY - r * 0.04f
                )
                close()
            }
            drawPath(mouthPath, color = ink)
            // Soft warm coral inner tongue glow
            drawOval(
                color = if (isDarkVisor) Color(0xFFF472B6).copy(alpha = 0.85f) else Color(0xFFFB7185),
                topLeft = Offset(cx - r * 0.11f, mouthY + r * 0.04f),
                size = Size(r * 0.22f, r * 0.10f)
            )
        }

        MascotExpression.HAPPY, MascotExpression.ENCOURAGING -> {
            drawArc(
                color = ink,
                startAngle = 15f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(cx - r * 0.20f, mouthY - r * 0.12f),
                size = Size(r * 0.40f, r * 0.24f),
                style = Stroke(strokeW * 0.88f, cap = StrokeCap.Round)
            )
        }

        MascotExpression.CRYING -> {
            // Quivering, heartbroken trembling downturn mouth
            val quiver = Path().apply {
                moveTo(cx - r * 0.18f, mouthY + r * 0.12f)
                quadraticTo(cx - r * 0.09f, mouthY - r * 0.03f, cx, mouthY + r * 0.02f)
                quadraticTo(cx + r * 0.09f, mouthY - r * 0.03f, cx + r * 0.18f, mouthY + r * 0.12f)
            }
            drawPath(quiver, color = ink, style = Stroke(strokeW * 0.85f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }

        MascotExpression.SAD -> {
            drawArc(
                color = ink,
                startAngle = 200f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(cx - r * 0.16f, mouthY),
                size = Size(r * 0.32f, r * 0.18f),
                style = Stroke(strokeW * 0.85f, cap = StrokeCap.Round)
            )
        }

        MascotExpression.DISAPPOINTED -> {
            // Subtle asymmetric weary frown
            val sigh = Path().apply {
                moveTo(cx - r * 0.15f, mouthY + r * 0.07f)
                quadraticTo(cx, mouthY + r * 0.01f, cx + r * 0.15f, mouthY + r * 0.09f)
            }
            drawPath(sigh, color = ink, style = Stroke(strokeW * 0.82f, cap = StrokeCap.Round))
        }

        MascotExpression.ANGRY -> {
            // Sharp tense grimace
            val grimace = Path().apply {
                moveTo(cx - r * 0.17f, mouthY + r * 0.10f)
                quadraticTo(cx, mouthY - r * 0.05f, cx + r * 0.17f, mouthY + r * 0.10f)
            }
            drawPath(grimace, color = ink, style = Stroke(strokeW * 0.92f, cap = StrokeCap.Round))
        }

        MascotExpression.PANIC -> {
            // Open shocked gasping mouth
            drawOval(
                color = ink,
                topLeft = Offset(cx - r * 0.11f, mouthY - r * 0.04f),
                size = Size(r * 0.22f, r * 0.22f)
            )
            drawOval(
                color = Color(0xFFFB7185).copy(alpha = 0.75f),
                topLeft = Offset(cx - r * 0.06f, mouthY + r * 0.08f),
                size = Size(r * 0.12f, r * 0.07f)
            )
        }

        MascotExpression.CURIOUS -> {
            drawCircle(
                color = ink,
                radius = r * 0.072f,
                center = Offset(cx, mouthY + r * 0.04f),
                style = Stroke(strokeW * 0.78f)
            )
        }

        MascotExpression.WORRIED -> {
            val wave = Path().apply {
                moveTo(cx - r * 0.17f, mouthY + r * 0.05f)
                quadraticTo(cx - r * 0.08f, mouthY - r * 0.04f, cx, mouthY + r * 0.05f)
                quadraticTo(cx + r * 0.08f, mouthY + r * 0.13f, cx + r * 0.17f, mouthY + r * 0.05f)
            }
            drawPath(wave, ink, style = Stroke(strokeW * 0.78f, cap = StrokeCap.Round))
        }

        MascotExpression.SLEEPY -> {
            // Gentle relaxed breathing mouth
            drawOval(
                color = ink.copy(alpha = 0.85f),
                topLeft = Offset(cx - r * 0.065f, mouthY - r * 0.01f),
                size = Size(r * 0.13f, r * 0.11f),
                style = Stroke(strokeW * 0.72f)
            )
        }

        MascotExpression.RESTING -> {
            drawArc(
                color = ink.copy(alpha = 0.8f),
                startAngle = 25f,
                sweepAngle = 130f,
                useCenter = false,
                topLeft = Offset(cx - r * 0.12f, mouthY - r * 0.05f),
                size = Size(r * 0.24f, r * 0.14f),
                style = Stroke(strokeW * 0.75f, cap = StrokeCap.Round)
            )
        }

        MascotExpression.FOCUSED -> {
            drawLine(
                color = ink.copy(alpha = 0.85f),
                start = Offset(cx - r * 0.12f, mouthY + r * 0.03f),
                end = Offset(cx + r * 0.12f, mouthY + r * 0.03f),
                strokeWidth = strokeW * 0.78f,
                cap = StrokeCap.Round
            )
        }

        MascotExpression.NEUTRAL -> {
            drawArc(
                color = ink.copy(alpha = 0.85f),
                startAngle = 25f,
                sweepAngle = 130f,
                useCenter = false,
                topLeft = Offset(cx - r * 0.14f, mouthY - r * 0.06f),
                size = Size(r * 0.28f, r * 0.16f),
                style = Stroke(strokeW * 0.78f, cap = StrokeCap.Round)
            )
        }
    }

    // 4. Clean vector ambient mood signifiers (no emojis)
    if (expression == MascotExpression.PANIC) {
        drawLine(Color(0xFFEF4444), Offset(cx + r * 0.80f, cy - r * 0.78f), Offset(cx + r * 0.80f, cy - r * 0.48f), strokeW * 0.85f, StrokeCap.Round)
        drawCircle(Color(0xFFEF4444), strokeW * 0.48f, Offset(cx + r * 0.80f, cy - r * 0.34f))
    } else if (expression == MascotExpression.SLEEPY) {
        // Crisp minimalist vector 'z' and 'Z' strokes floating up-right
        drawVectorZ(Offset(cx + r * 0.62f, cy - r * 0.56f), r * 0.12f, glowAccent.copy(alpha = 0.85f), strokeW * 0.52f)
        drawVectorZ(Offset(cx + r * 0.84f, cy - r * 0.78f), r * 0.16f, glowAccent.copy(alpha = 0.60f), strokeW * 0.55f)
    }
}

private fun DrawScope.drawGlossyEye(
    center: Offset,
    rx: Float,
    ry: Float,
    ink: Color,
    highlightColor: Color,
    wateryShimmer: Boolean = false
) {
    drawOval(
        color = ink,
        topLeft = Offset(center.x - rx, center.y - ry),
        size = Size(rx * 2f, ry * 2f)
    )
    // Primary upper-right specular catchlight
    drawCircle(
        color = highlightColor,
        radius = rx * 0.36f,
        center = Offset(center.x + rx * 0.30f, center.y - ry * 0.30f)
    )
    // Secondary subtle lower-left catchlight for lifelike depth
    drawCircle(
        color = highlightColor.copy(alpha = if (wateryShimmer) 0.92f else 0.55f),
        radius = rx * (if (wateryShimmer) 0.28f else 0.18f),
        center = Offset(center.x - rx * 0.28f, center.y + ry * 0.34f)
    )
    if (wateryShimmer) {
        // Glassy translucent watery lower-eye rim shimmer
        drawArc(
            color = Color(0xFFBAE6FD).copy(alpha = 0.78f),
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(center.x - rx * 0.82f, center.y - ry * 0.72f),
            size = Size(rx * 1.64f, ry * 1.54f),
            style = Stroke(width = rx * 0.22f, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawTearPool(center: Offset, width: Float, height: Float) {
    drawOval(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xE6E0F2FE), Color(0xCC38BDF8), Color(0x990284C7)),
            startY = center.y - height / 2f,
            endY = center.y + height / 2f
        ),
        topLeft = Offset(center.x - width / 2f, center.y - height / 2f),
        size = Size(width, height)
    )
    // Wet glossy surface reflection line
    drawLine(
        color = Color.White.copy(alpha = 0.85f),
        start = Offset(center.x - width * 0.24f, center.y - height * 0.10f),
        end = Offset(center.x + width * 0.18f, center.y - height * 0.10f),
        strokeWidth = height * 0.26f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawRealisticTearStream(
    origin: Offset,
    curveOutward: Float,
    length: Float,
    width: Float
) {
    val endX = origin.x + curveOutward
    val endY = origin.y + length
    val halfW = width * 0.52f
    val path = Path().apply {
        moveTo(origin.x - width * 0.22f, origin.y)
        cubicTo(
            origin.x + curveOutward * 0.35f - width * 0.28f, origin.y + length * 0.42f,
            endX - halfW * 1.15f, endY - width * 0.45f,
            endX, endY
        )
        cubicTo(
            endX + halfW * 1.15f, endY - width * 0.45f,
            origin.x + curveOutward * 0.35f + width * 0.28f, origin.y + length * 0.42f,
            origin.x + width * 0.22f, origin.y
        )
        close()
    }
    drawPath(
        path = path,
        brush = Brush.verticalGradient(
            0f to Color(0xB8E0F2FE),
            0.45f to Color(0xD67DD3FC),
            0.85f to Color(0xE638BDF8),
            1f to Color(0xCC0284C7),
            startY = origin.y,
            endY = endY
        )
    )
    // Specular light highlight along the glistening bottom bulb of the tear
    drawOval(
        color = Color.White.copy(alpha = 0.88f),
        topLeft = Offset(endX - halfW * 0.45f, endY - width * 0.72f),
        size = Size(width * 0.26f, width * 0.40f)
    )
}

private fun DrawScope.drawSculptedWaterDrop(center: Offset, width: Float, height: Float) {
    val topY = center.y - height * 0.55f
    val botY = center.y + height * 0.45f
    val halfW = width * 0.52f
    val drop = Path().apply {
        moveTo(center.x, topY)
        cubicTo(
            center.x + halfW * 0.35f, center.y - height * 0.12f,
            center.x + halfW, center.y + height * 0.08f,
            center.x + halfW * 0.82f, center.y + height * 0.24f
        )
        cubicTo(
            center.x + halfW * 0.58f, botY,
            center.x - halfW * 0.58f, botY,
            center.x - halfW * 0.82f, center.y + height * 0.24f
        )
        cubicTo(
            center.x - halfW, center.y + height * 0.08f,
            center.x - halfW * 0.35f, center.y - height * 0.12f,
            center.x, topY
        )
        close()
    }
    drawPath(
        path = drop,
        brush = Brush.verticalGradient(
            0f to Color(0xD8E0F2FE),
            0.55f to Color(0xE038BDF8),
            1f to Color(0xCC0284C7),
            startY = topY,
            endY = botY
        )
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.9f),
        radius = width * 0.16f,
        center = Offset(center.x - halfW * 0.26f, center.y + height * 0.12f)
    )
}

private fun DrawScope.drawVectorZ(origin: Offset, size: Float, color: Color, strokeWidth: Float) {
    val p = Path().apply {
        moveTo(origin.x, origin.y)
        lineTo(origin.x + size, origin.y)
        lineTo(origin.x, origin.y + size)
        lineTo(origin.x + size, origin.y + size)
    }
    drawPath(p, color = color, style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawTinyStar(center: Offset, outerRadius: Float, color: Color) {
    val inner = outerRadius * 0.36f
    val path = Path().apply {
        for (i in 0 until 8) {
            val rad = if (i % 2 == 0) outerRadius else inner
            val angle = (i * 45.0 - 90.0) * PI / 180.0
            val x = center.x + cos(angle).toFloat() * rad
            val y = center.y + sin(angle).toFloat() * rad
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
    drawPath(path, color = color)
}

