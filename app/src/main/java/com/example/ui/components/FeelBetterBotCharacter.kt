package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.BotExpression
import com.example.data.model.BotPersona
import com.example.ui.theme.BoyBotAccent
import com.example.ui.theme.BoyBotVisor
import com.example.ui.theme.GirlBotAccent
import com.example.ui.theme.GirlBotVisor
import com.example.ui.theme.LightTurquoise
import com.example.ui.theme.PastelYellow
import kotlinx.coroutines.delay

@Composable
fun FeelBetterBotCharacter(
    persona: BotPersona,
    expression: BotExpression,
    isSpeakingOrThinking: Boolean = false,
    size: Dp = 172.dp,
    onTap: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "bot_idle")
    val floatOffset by infinite.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float_bob"
    )
    val auraScale by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isSpeakingOrThinking) 700 else 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aura_pulse"
    )

    var tapped by remember { mutableStateOf(false) }
    val tapScale by animateFloatAsState(
        targetValue = if (tapped) 1.09f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 350f),
        label = "tap_bounce"
    )
    LaunchedEffect(tapped) {
        if (tapped) {
            delay(220)
            tapped = false
        }
    }

    var blinking by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(3800)
            blinking = true
            delay(130)
            blinking = false
        }
    }

    val accentColor = if (persona == BotPersona.BOY) BoyBotAccent else GirlBotAccent
    val visorColor = if (persona == BotPersona.BOY) BoyBotVisor else GirlBotVisor
    val glowColor = if (persona == BotPersona.BOY) LightTurquoise else Color(0xFFFFB5D8)
    val label = if (persona == BotPersona.BOY) "Leo AI companion bot" else "Luna AI companion bot"

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = label }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                tapped = true
                onTap()
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h * 0.52f + floatOffset * (h / 172f)
            val s = (minOf(w, h) / 172f) * tapScale

            // Soft pastel aura behind bot
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = if (isSpeakingOrThinking) 0.36f else 0.22f),
                        glowColor.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = 82f * s * auraScale
                ),
                radius = 82f * s * auraScale,
                center = Offset(cx, cy)
            )

            // Ground shadow
            drawOval(
                color = accentColor.copy(alpha = 0.14f),
                topLeft = Offset(cx - 34f * s, h * 0.87f),
                size = Size(68f * s, 12f * s)
            )

            if (persona == BotPersona.BOY) {
                // Sporty dual antennas for Leo
                drawLine(
                    color = accentColor,
                    start = Offset(cx - 24f * s, cy - 42f * s),
                    end = Offset(cx - 33f * s, cy - 60f * s),
                    strokeWidth = 4.5f * s,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = accentColor,
                    start = Offset(cx + 24f * s, cy - 42f * s),
                    end = Offset(cx + 33f * s, cy - 60f * s),
                    strokeWidth = 4.5f * s,
                    cap = StrokeCap.Round
                )
                drawCircle(color = glowColor, radius = 6f * s, center = Offset(cx - 33f * s, cy - 62f * s))
                drawCircle(color = PastelYellow, radius = 6f * s, center = Offset(cx + 33f * s, cy - 62f * s))
            } else {
                // Cute rounded cat-ear/bow pods for Luna
                drawCircle(color = accentColor, radius = 14f * s, center = Offset(cx - 32f * s, cy - 42f * s))
                drawCircle(color = accentColor, radius = 14f * s, center = Offset(cx + 32f * s, cy - 42f * s))
                drawCircle(color = PastelYellow, radius = 6.5f * s, center = Offset(cx - 32f * s, cy - 42f * s))
                drawCircle(color = glowColor, radius = 6.5f * s, center = Offset(cx + 32f * s, cy - 42f * s))
            }

            // Little cute floating hands
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(cx - 63f * s, cy + 8f * s),
                size = Size(14f * s, 22f * s),
                cornerRadius = CornerRadius(7f * s, 7f * s)
            )
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(cx + 49f * s, cy + 8f * s),
                size = Size(14f * s, 22f * s),
                cornerRadius = CornerRadius(7f * s, 7f * s)
            )

            // Outer white/pastel rounded head shell
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White, accentColor.copy(alpha = 0.22f))
                ),
                topLeft = Offset(cx - 52f * s, cy - 46f * s),
                size = Size(104f * s, 88f * s),
                cornerRadius = CornerRadius(38f * s, 38f * s)
            )
            drawRoundRect(
                color = accentColor.copy(alpha = 0.45f),
                topLeft = Offset(cx - 52f * s, cy - 46f * s),
                size = Size(104f * s, 88f * s),
                cornerRadius = CornerRadius(38f * s, 38f * s),
                style = Stroke(width = 2.5f * s)
            )

            // Inner dark glossy visor
            drawRoundRect(
                color = visorColor,
                topLeft = Offset(cx - 40f * s, cy - 30f * s),
                size = Size(80f * s, 56f * s),
                cornerRadius = CornerRadius(24f * s, 24f * s)
            )

            // Cheeks
            val cheekColor = if (persona == BotPersona.GIRL) Color(0xFFFF9EC4).copy(alpha = 0.45f)
            else LightTurquoise.copy(alpha = 0.35f)
            drawOval(
                color = cheekColor,
                topLeft = Offset(cx - 32f * s, cy + 2f * s),
                size = Size(12f * s, 7f * s)
            )
            drawOval(
                color = cheekColor,
                topLeft = Offset(cx + 20f * s, cy + 2f * s),
                size = Size(12f * s, 7f * s)
            )

            // Eyes based on expression + blink
            val eyeColor = if (persona == BotPersona.BOY) Color(0xFF7BE8FF) else Color(0xFFFFE598)
            val leftEyeCenter = Offset(cx - 17f * s, cy - 7f * s)
            val rightEyeCenter = Offset(cx + 17f * s, cy - 7f * s)

            if (blinking) {
                drawLine(eyeColor, Offset(leftEyeCenter.x - 7f * s, leftEyeCenter.y), Offset(leftEyeCenter.x + 7f * s, leftEyeCenter.y), 3f * s, StrokeCap.Round)
                drawLine(eyeColor, Offset(rightEyeCenter.x - 7f * s, rightEyeCenter.y), Offset(rightEyeCenter.x + 7f * s, rightEyeCenter.y), 3f * s, StrokeCap.Round)
            } else {
                when (expression) {
                    BotExpression.JOYFUL -> {
                        // Happy curved eyes
                        val leftArc = Path().apply {
                            moveTo(leftEyeCenter.x - 8f * s, leftEyeCenter.y + 2f * s)
                            quadraticTo(leftEyeCenter.x, leftEyeCenter.y - 9f * s, leftEyeCenter.x + 8f * s, leftEyeCenter.y + 2f * s)
                        }
                        val rightArc = Path().apply {
                            moveTo(rightEyeCenter.x - 8f * s, rightEyeCenter.y + 2f * s)
                            quadraticTo(rightEyeCenter.x, rightEyeCenter.y - 9f * s, rightEyeCenter.x + 8f * s, rightEyeCenter.y + 2f * s)
                        }
                        drawPath(leftArc, eyeColor, style = Stroke(3.6f * s, cap = StrokeCap.Round))
                        drawPath(rightArc, eyeColor, style = Stroke(3.6f * s, cap = StrokeCap.Round))
                    }
                    BotExpression.SUPPORTIVE -> {
                        // Soft caring tilted eyes
                        drawCircle(eyeColor, 7f * s, leftEyeCenter)
                        drawCircle(eyeColor, 7f * s, rightEyeCenter)
                        drawCircle(Color.White, 2.5f * s, Offset(leftEyeCenter.x - 2f * s, leftEyeCenter.y - 2f * s))
                        drawCircle(Color.White, 2.5f * s, Offset(rightEyeCenter.x - 2f * s, rightEyeCenter.y - 2f * s))
                    }
                    BotExpression.ATTENTIVE -> {
                        drawOval(eyeColor, Offset(leftEyeCenter.x - 6f * s, leftEyeCenter.y - 8f * s), Size(12f * s, 16f * s))
                        drawOval(eyeColor, Offset(rightEyeCenter.x - 6f * s, rightEyeCenter.y - 8f * s), Size(12f * s, 16f * s))
                        drawCircle(Color.White, 2.5f * s, Offset(leftEyeCenter.x - 1.5f * s, leftEyeCenter.y - 3f * s))
                        drawCircle(Color.White, 2.5f * s, Offset(rightEyeCenter.x - 1.5f * s, rightEyeCenter.y - 3f * s))
                    }
                    BotExpression.CALM -> {
                        drawCircle(eyeColor, 7.5f * s, leftEyeCenter)
                        drawCircle(eyeColor, 7.5f * s, rightEyeCenter)
                        drawCircle(Color.White, 2.5f * s, Offset(leftEyeCenter.x - 2f * s, leftEyeCenter.y - 2f * s))
                        drawCircle(Color.White, 2.5f * s, Offset(rightEyeCenter.x - 2f * s, rightEyeCenter.y - 2f * s))
                    }
                }
            }

            // Gentle mouth
            val mouthPath = Path().apply {
                when (expression) {
                    BotExpression.JOYFUL -> {
                        moveTo(cx - 10f * s, cy + 9f * s)
                        quadraticTo(cx, cy + 19f * s, cx + 10f * s, cy + 9f * s)
                    }
                    BotExpression.SUPPORTIVE -> {
                        moveTo(cx - 7f * s, cy + 12f * s)
                        quadraticTo(cx, cy + 15f * s, cx + 7f * s, cy + 12f * s)
                    }
                    else -> {
                        moveTo(cx - 8f * s, cy + 10f * s)
                        quadraticTo(cx, cy + 16f * s, cx + 8f * s, cy + 10f * s)
                    }
                }
            }
            drawPath(mouthPath, eyeColor, style = Stroke(3f * s, cap = StrokeCap.Round))

            // Little glowing heart badge on chest/chin
            drawCircle(
                color = PastelYellow,
                radius = 4.5f * s,
                center = Offset(cx, cy + 33f * s)
            )
        }
    }
}
