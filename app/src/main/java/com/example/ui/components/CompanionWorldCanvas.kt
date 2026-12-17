package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import com.example.data.model.CompanionEvolutionStage
import com.example.data.model.CompanionWorldPreset
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class WorldPalette(
    val skyTop: Color,
    val skyMid: Color,
    val skyBottom: Color,
    val auraGlow: Color,
    val ringColor: Color,
    val planetHighlight: Color,
    val planetBase: Color,
    val planetShadow: Color,
    val bodyHighlight: Color,
    val bodyMid: Color,
    val bodyDeep: Color,
    val cheekTint: Color,
    val accentSpark: Color,
    val eyeInk: Color
)

private fun paletteForPreset(preset: CompanionWorldPreset): WorldPalette = when (preset) {
    CompanionWorldPreset.MOCHI -> WorldPalette(
        skyTop = Color(0xFF1A0F28),
        skyMid = Color(0xFF2D1946),
        skyBottom = Color(0xFF422364),
        auraGlow = Color(0xFF9F6EFF),
        ringColor = Color(0xFFE7FF4D),
        planetHighlight = Color(0xFFC59BFF),
        planetBase = Color(0xFF6B3FA0),
        planetShadow = Color(0xFF26123E),
        bodyHighlight = Color(0xFFFFF8FF),
        bodyMid = Color(0xFFD5B7FF),
        bodyDeep = Color(0xFF7B49BC),
        cheekTint = Color(0xFFFF8DB6),
        accentSpark = Color(0xFFE7FF4D),
        eyeInk = Color(0xFF221133)
    )

    CompanionWorldPreset.YUZU -> WorldPalette(
        skyTop = Color(0xFF0E211D),
        skyMid = Color(0xFF17362E),
        skyBottom = Color(0xFF234D41),
        auraGlow = Color(0xFFE7FF4D),
        ringColor = Color(0xFF8BE0A8),
        planetHighlight = Color(0xFFA7F0C0),
        planetBase = Color(0xFF2D7A57),
        planetShadow = Color(0xFF0E2B20),
        bodyHighlight = Color(0xFFFFFFE2),
        bodyMid = Color(0xFFE7FF6A),
        bodyDeep = Color(0xFF74B84A),
        cheekTint = Color(0xFFFFA86C),
        accentSpark = Color(0xFFFFF28A),
        eyeInk = Color(0xFF162B1F)
    )

    CompanionWorldPreset.KAYA -> WorldPalette(
        skyTop = Color(0xFF25121B),
        skyMid = Color(0xFF451E2E),
        skyBottom = Color(0xFF6D303A),
        auraGlow = Color(0xFFFFB66B),
        ringColor = Color(0xFFFFD88A),
        planetHighlight = Color(0xFFFFCFA3),
        planetBase = Color(0xFFC45B4B),
        planetShadow = Color(0xFF3E1520),
        bodyHighlight = Color(0xFFFFF5EC),
        bodyMid = Color(0xFFFFB584),
        bodyDeep = Color(0xFFC65242),
        cheekTint = Color(0xFFFF6D8A),
        accentSpark = Color(0xFFFFE57F),
        eyeInk = Color(0xFF2C1219)
    )
}

@Composable
fun CompanionWorldCanvas(
    preset: CompanionWorldPreset,
    evolutionStage: CompanionEvolutionStage,
    celebrationPulseKey: Int = 0,
    onCompanionTap: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = remember(preset) { paletteForPreset(preset) }
    val scope = rememberCoroutineScope()

    var orbitYaw by remember { mutableFloatStateOf(0f) }
    var orbitPitch by remember { mutableFloatStateOf(0f) }
    var happyTicks by remember { mutableIntStateOf(0) }

    val bounceAnim = remember { Animatable(0f) }
    val burstAnim = remember { Animatable(0f) }

    fun triggerCheer() {
        happyTicks += 1
        scope.launch {
            bounceAnim.snapTo(0f)
            bounceAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
            bounceAnim.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
        scope.launch {
            burstAnim.snapTo(0.01f)
            burstAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 780, easing = FastOutSlowInEasing)
            )
            burstAnim.snapTo(0f)
        }
    }

    LaunchedEffect(celebrationPulseKey) {
        if (celebrationPulseKey > 0) {
            triggerCheer()
        }
    }

    // Reset happy expression smoothly after a short beat
    LaunchedEffect(happyTicks) {
        if (happyTicks > 0) {
            delay(1450L)
            happyTicks = 0
        }
    }

    val infinite = rememberInfiniteTransition(label = "companion_world_motion")
    val floatPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "float_phase"
    )
    val orbitAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_angle"
    )
    val blinkCycle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "blink_cycle"
    )
    val starTwinkle by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "star_twinkle"
    )

    val eyeOpenRatio = remember(blinkCycle) {
        when {
            blinkCycle in 0.90f..0.93f -> ((0.93f - blinkCycle) / 0.03f).coerceIn(0.08f, 1f)
            blinkCycle in 0.93f..0.96f -> ((blinkCycle - 0.93f) / 0.03f).coerceIn(0.08f, 1f)
            else -> 1f
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures {
                    triggerCheer()
                    onCompanionTap()
                }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        // Gentle spring-like settle back toward center
                        orbitYaw *= 0.45f
                        orbitPitch *= 0.45f
                    }
                ) { change, dragAmount ->
                    change.consume()
                    orbitYaw = (orbitYaw + dragAmount.x * 0.012f).coerceIn(-1.1f, 1.1f)
                    orbitPitch = (orbitPitch + dragAmount.y * 0.008f).coerceIn(-0.45f, 0.45f)
                }
            }
    ) {
        val w = size.width
        val h = size.height
        val centerX = w * 0.5f
        val floatOffsetY = sin(floatPhase) * (h * 0.035f) - bounceAnim.value * (h * 0.09f)
        val companionCenter = Offset(
            x = centerX + orbitYaw * (w * 0.055f),
            y = h * 0.45f + floatOffsetY + orbitPitch * (h * 0.05f)
        )
        val bodyRadius = minOf(w, h) * 0.23f

        // 1. Deep atmospheric virtual world gradient
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(palette.skyTop, palette.skyMid, palette.skyBottom)
            )
        )

        // Atmospheric radial nebula aura behind companion
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.auraGlow.copy(alpha = 0.36f + bounceAnim.value * 0.16f),
                    palette.auraGlow.copy(alpha = 0.10f),
                    Color.Transparent
                ),
                center = companionCenter,
                radius = bodyRadius * 2.85f
            ),
            radius = bodyRadius * 2.85f,
            center = companionCenter
        )

        // 2. Parallax 3D starfield
        drawParallaxStars(
            width = w,
            height = h,
            orbitYaw = orbitYaw,
            orbitPitch = orbitPitch,
            twinkle = starTwinkle,
            sparkColor = palette.accentSpark
        )

        // 3. Back half of the 3D tilted orbital ring
        val ringRx = bodyRadius * 2.05f
        val ringRy = bodyRadius * (0.58f + orbitPitch * 0.22f)
        val ringCenter = Offset(centerX, h * 0.56f)
        val ringTiltDeg = -11f + orbitYaw * 9f

        rotate(degrees = ringTiltDeg, pivot = ringCenter) {
            drawArc(
                color = palette.ringColor.copy(alpha = 0.26f),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(ringCenter.x - ringRx, ringCenter.y - ringRy),
                size = Size(ringRx * 2f, ringRy * 2f),
                style = Stroke(width = 3.5f, cap = StrokeCap.Round)
            )
        }

        // Orbiting satellites behind companion
        drawOrbitingSatellites(
            ringCenter = ringCenter,
            ringRx = ringRx,
            ringRy = ringRy,
            orbitAngle = orbitAngle + orbitYaw,
            drawFront = false,
            accentColor = palette.accentSpark,
            secondaryColor = palette.planetHighlight
        )

        // 4. 3D Floating Mini-Planet Pedestal underneath
        val planetCenter = Offset(centerX - orbitYaw * (w * 0.025f), h * 0.87f)
        val planetRx = w * 0.34f
        val planetRy = h * 0.16f
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.planetHighlight,
                    palette.planetBase,
                    palette.planetShadow
                ),
                center = Offset(
                    planetCenter.x - planetRx * 0.28f + orbitYaw * 18f,
                    planetCenter.y - planetRy * 0.35f
                ),
                radius = planetRx * 1.25f
            ),
            topLeft = Offset(planetCenter.x - planetRx, planetCenter.y - planetRy),
            size = Size(planetRx * 2f, planetRy * 2f)
        )

        // Dynamic cast shadow on planet surface (shrinks as buddy floats/jumps higher)
        val shadowScale = (1f - (bounceAnim.value * 0.35f) - (sin(floatPhase) * 0.08f)).coerceIn(0.45f, 1.15f)
        val shadowRx = bodyRadius * 0.82f * shadowScale
        val shadowRy = bodyRadius * 0.20f * shadowScale
        drawOval(
            color = Color.Black.copy(alpha = 0.30f * shadowScale),
            topLeft = Offset(companionCenter.x - shadowRx, planetCenter.y - planetRy * 0.45f - shadowRy),
            size = Size(shadowRx * 2f, shadowRy * 2f)
        )

        // 5. Animated 3D Shaded Companion Character
        drawCompanionCharacter(
            center = companionCenter,
            radius = bodyRadius,
            preset = preset,
            palette = palette,
            stage = evolutionStage,
            orbitYaw = orbitYaw,
            orbitPitch = orbitPitch,
            eyeOpenRatio = eyeOpenRatio,
            isHappy = happyTicks > 0 || bounceAnim.value > 0.25f,
            floatPhase = floatPhase
        )

        // 6. Front half of 3D orbital ring (passes IN FRONT of companion)
        rotate(degrees = ringTiltDeg, pivot = ringCenter) {
            drawArc(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        palette.ringColor.copy(alpha = 0.18f),
                        palette.ringColor.copy(alpha = 0.85f),
                        palette.ringColor.copy(alpha = 0.22f)
                    ),
                    startX = ringCenter.x - ringRx,
                    endX = ringCenter.x + ringRx
                ),
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(ringCenter.x - ringRx, ringCenter.y - ringRy),
                size = Size(ringRx * 2f, ringRy * 2f),
                style = Stroke(width = 4.5f, cap = StrokeCap.Round)
            )
        }

        // Foreground satellites passing in front of companion
        drawOrbitingSatellites(
            ringCenter = ringCenter,
            ringRx = ringRx,
            ringRy = ringRy,
            orbitAngle = orbitAngle + orbitYaw,
            drawFront = true,
            accentColor = palette.accentSpark,
            secondaryColor = palette.planetHighlight
        )

        // 7. Tap Cheer Sparkle Burst
        if (burstAnim.value > 0.01f) {
            val progress = burstAnim.value
            val alpha = (1f - progress).coerceIn(0f, 1f)
            val burstRadius = bodyRadius * (1.05f + progress * 1.15f)
            for (i in 0 until 10) {
                val theta = (i * (2f * PI / 10f)).toFloat() + progress * 0.5f
                val px = companionCenter.x + cos(theta) * burstRadius
                val py = companionCenter.y + sin(theta) * burstRadius
                drawCircle(
                    color = if (i % 2 == 0) palette.accentSpark.copy(alpha = alpha) else palette.cheekTint.copy(alpha = alpha),
                    radius = (7f * (1f - progress * 0.55f)).coerceAtLeast(2f),
                    center = Offset(px, py)
                )
            }
        }
    }
}

private fun DrawScope.drawParallaxStars(
    width: Float,
    height: Float,
    orbitYaw: Float,
    orbitPitch: Float,
    twinkle: Float,
    sparkColor: Color
) {
    val stars = listOf(
        Triple(0.11f, 0.18f, 3.2f),
        Triple(0.24f, 0.34f, 2.2f),
        Triple(0.16f, 0.62f, 2.8f),
        Triple(0.35f, 0.14f, 2.0f),
        Triple(0.68f, 0.16f, 3.4f),
        Triple(0.84f, 0.25f, 2.4f),
        Triple(0.89f, 0.54f, 3.0f),
        Triple(0.75f, 0.68f, 2.1f),
        Triple(0.49f, 0.09f, 2.6f),
        Triple(0.92f, 0.14f, 1.9f)
    )
    stars.forEachIndexed { idx, (fx, fy, r) ->
        val depth = if (idx % 2 == 0) 14f else 7f
        val sx = (width * fx - orbitYaw * depth).coerceIn(8f, width - 8f)
        val sy = (height * fy - orbitPitch * depth).coerceIn(8f, height - 8f)
        val alpha = if (idx % 3 == 0) twinkle * 0.9f else (1.2f - twinkle).coerceIn(0.25f, 0.85f)
        drawCircle(
            color = if (idx % 3 == 0) sparkColor.copy(alpha = alpha) else Color.White.copy(alpha = alpha),
            radius = r,
            center = Offset(sx, sy)
        )
    }
}

private fun DrawScope.drawOrbitingSatellites(
    ringCenter: Offset,
    ringRx: Float,
    ringRy: Float,
    orbitAngle: Float,
    drawFront: Boolean,
    accentColor: Color,
    secondaryColor: Color
) {
    val satellites = listOf(
        Triple(0f, 9.5f, accentColor),
        Triple(2.15f, 7.0f, secondaryColor),
        Triple(4.30f, 6.0f, Color.White)
    )
    satellites.forEach { (offsetAngle, baseRadius, color) ->
        val theta = orbitAngle + offsetAngle
        val depthSin = sin(theta)
        val isFront = depthSin >= 0f
        if (isFront == drawFront) {
            val sx = ringCenter.x + cos(theta) * ringRx
            val sy = ringCenter.y + depthSin * ringRy
            val scale = 0.72f + (depthSin + 1f) * 0.24f
            val r = baseRadius * scale
            // Halo glow
            drawCircle(
                color = color.copy(alpha = 0.28f),
                radius = r * 2.1f,
                center = Offset(sx, sy)
            )
            // Shaded 3D mini orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White, color),
                    center = Offset(sx - r * 0.3f, sy - r * 0.3f),
                    radius = r * 1.4f
                ),
                radius = r,
                center = Offset(sx, sy)
            )
        }
    }
}

private fun DrawScope.drawCompanionCharacter(
    center: Offset,
    radius: Float,
    preset: CompanionWorldPreset,
    palette: WorldPalette,
    stage: CompanionEvolutionStage,
    orbitYaw: Float,
    orbitPitch: Float,
    eyeOpenRatio: Float,
    isHappy: Boolean,
    floatPhase: Float
) {
    val lightOffset = Offset(
        x = center.x - radius * 0.34f + orbitYaw * (radius * 0.14f),
        y = center.y - radius * 0.36f + orbitPitch * (radius * 0.10f)
    )

    // Evolution Halo for Connoisseur / City Legend
    if (stage == CompanionEvolutionStage.CONNOISSEUR || stage == CompanionEvolutionStage.CITY_LEGEND) {
        val haloY = center.y - radius * 1.24f + sin(floatPhase * 2f) * 3f
        drawOval(
            color = palette.accentSpark.copy(alpha = 0.82f),
            topLeft = Offset(center.x - radius * 0.44f, haloY - radius * 0.11f),
            size = Size(radius * 0.88f, radius * 0.22f),
            style = Stroke(width = 4.2f)
        )
    }

    // Companion Ears / Sprout / Crown Silhouette
    when (preset) {
        CompanionWorldPreset.MOCHI -> {
            val leftEar = Offset(center.x - radius * 0.58f, center.y - radius * 0.72f)
            val rightEar = Offset(center.x + radius * 0.58f, center.y - radius * 0.72f)
            listOf(leftEar, rightEar).forEach { ear ->
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.bodyHighlight, palette.bodyMid, palette.bodyDeep),
                        center = Offset(ear.x - radius * 0.08f, ear.y - radius * 0.08f),
                        radius = radius * 0.35f
                    ),
                    radius = radius * 0.26f,
                    center = ear
                )
            }
        }

        CompanionWorldPreset.YUZU -> {
            // Glowing citrus sprout on top
            val stemStart = Offset(center.x, center.y - radius * 0.94f)
            val stemTip = Offset(center.x + sin(floatPhase) * 4f, center.y - radius * 1.28f)
            drawLine(
                color = palette.accentSpark,
                start = stemStart,
                end = stemTip,
                strokeWidth = 5f,
                cap = StrokeCap.Round
            )
            drawCircle(
                color = palette.accentSpark,
                radius = radius * 0.13f,
                center = stemTip
            )
        }

        CompanionWorldPreset.KAYA -> {
            // Floating twin mini wings/lantern fins
            val wingY = center.y + sin(floatPhase * 2f) * 4f
            drawOval(
                color = palette.accentSpark.copy(alpha = 0.55f),
                topLeft = Offset(center.x - radius * 1.26f, wingY - radius * 0.22f),
                size = Size(radius * 0.42f, radius * 0.44f)
            )
            drawOval(
                color = palette.accentSpark.copy(alpha = 0.55f),
                topLeft = Offset(center.x + radius * 0.84f, wingY - radius * 0.22f),
                size = Size(radius * 0.42f, radius * 0.44f)
            )
        }
    }

    // Main Volumetric 3D Sphere Body
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                palette.bodyHighlight,
                palette.bodyMid,
                palette.bodyDeep
            ),
            center = lightOffset,
            radius = radius * 1.42f
        ),
        radius = radius,
        center = center
    )

    // Crisp rim-light along lower-right edge for 3D sculptural pop
    drawArc(
        color = palette.accentSpark.copy(alpha = 0.45f),
        startAngle = 20f,
        sweepAngle = 110f,
        useCenter = false,
        topLeft = Offset(center.x - radius * 0.94f, center.y - radius * 0.94f),
        size = Size(radius * 1.88f, radius * 1.88f),
        style = Stroke(width = 3.2f, cap = StrokeCap.Round)
    )

    // Soft specular glossy dot (top-left)
    drawOval(
        color = Color.White.copy(alpha = 0.58f),
        topLeft = Offset(center.x - radius * 0.56f, center.y - radius * 0.64f),
        size = Size(radius * 0.34f, radius * 0.20f)
    )

    // Expressive Face (tracks orbit drag slightly!)
    val faceShiftX = orbitYaw * (radius * 0.22f)
    val faceShiftY = orbitPitch * (radius * 0.16f)
    val eyeY = center.y - radius * 0.05f + faceShiftY
    val eyeOffsetX = radius * 0.30f
    val leftEyeCenter = Offset(center.x - eyeOffsetX + faceShiftX, eyeY)
    val rightEyeCenter = Offset(center.x + eyeOffsetX + faceShiftX, eyeY)

    // Rosy cheeks
    val cheekAlpha = if (isHappy) 0.62f else 0.36f
    drawOval(
        color = palette.cheekTint.copy(alpha = cheekAlpha),
        topLeft = Offset(leftEyeCenter.x - radius * 0.22f, eyeY + radius * 0.12f),
        size = Size(radius * 0.26f, radius * 0.14f)
    )
    drawOval(
        color = palette.cheekTint.copy(alpha = cheekAlpha),
        topLeft = Offset(rightEyeCenter.x - radius * 0.04f, eyeY + radius * 0.12f),
        size = Size(radius * 0.26f, radius * 0.14f)
    )

    if (isHappy) {
        // Joyful "^ ^" curved eyes
        listOf(leftEyeCenter, rightEyeCenter).forEach { eye ->
            val arcPath = Path().apply {
                moveTo(eye.x - radius * 0.13f, eye.y + radius * 0.04f)
                quadraticTo(
                    eye.x,
                    eye.y - radius * 0.14f,
                    eye.x + radius * 0.13f,
                    eye.y + radius * 0.04f
                )
            }
            drawPath(
                path = arcPath,
                color = palette.eyeInk,
                style = Stroke(width = radius * 0.09f, cap = StrokeCap.Round)
            )
        }
    } else {
        // Expressive blinking 3D eyes with glossy catchlights
        val eyeRx = radius * 0.115f
        val eyeRy = (radius * 0.145f * eyeOpenRatio).coerceAtLeast(2.2f)
        listOf(leftEyeCenter, rightEyeCenter).forEach { eye ->
            drawOval(
                color = palette.eyeInk,
                topLeft = Offset(eye.x - eyeRx, eye.y - eyeRy),
                size = Size(eyeRx * 2f, eyeRy * 2f)
            )
            if (eyeOpenRatio > 0.45f) {
                drawCircle(
                    color = Color.White,
                    radius = radius * 0.042f,
                    center = Offset(eye.x - eyeRx * 0.30f, eye.y - eyeRy * 0.32f)
                )
            }
        }
    }

    // Mouth
    val mouthCenter = Offset(center.x + faceShiftX, eyeY + radius * 0.20f)
    val smileWidth = if (isHappy) radius * 0.22f else radius * 0.15f
    val smileDepth = if (isHappy) radius * 0.17f else radius * 0.09f
    val mouthPath = Path().apply {
        moveTo(mouthCenter.x - smileWidth, mouthCenter.y)
        quadraticTo(
            mouthCenter.x,
            mouthCenter.y + smileDepth,
            mouthCenter.x + smileWidth,
            mouthCenter.y
        )
    }
    drawPath(
        path = mouthPath,
        color = palette.eyeInk,
        style = Stroke(width = radius * 0.075f, cap = StrokeCap.Round)
    )
}

@Composable
fun CompanionMiniOrbAvatar(
    preset: CompanionWorldPreset,
    modifier: Modifier = Modifier
) {
    val palette = remember(preset) { paletteForPreset(preset) }
    Canvas(modifier = modifier) {
        val radius = minOf(size.width, size.height) * 0.46f
        val center = Offset(size.width * 0.5f, size.height * 0.5f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.bodyHighlight, palette.bodyMid, palette.bodyDeep),
                center = Offset(center.x - radius * 0.3f, center.y - radius * 0.3f),
                radius = radius * 1.4f
            ),
            radius = radius,
            center = center
        )
        val eyeY = center.y - radius * 0.04f
        val eyeR = radius * 0.13f
        drawCircle(color = palette.eyeInk, radius = eyeR, center = Offset(center.x - radius * 0.28f, eyeY))
        drawCircle(color = palette.eyeInk, radius = eyeR, center = Offset(center.x + radius * 0.28f, eyeY))
        val mouth = Path().apply {
            moveTo(center.x - radius * 0.16f, eyeY + radius * 0.22f)
            quadraticTo(center.x, eyeY + radius * 0.36f, center.x + radius * 0.16f, eyeY + radius * 0.22f)
        }
        drawPath(
            path = mouth,
            color = palette.eyeInk,
            style = Stroke(width = (radius * 0.10f).coerceAtLeast(1.8f), cap = StrokeCap.Round)
        )
    }
}
