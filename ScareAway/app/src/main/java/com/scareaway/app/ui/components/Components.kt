package com.scareaway.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scareaway.app.ui.theme.ScareColors

/** Soft red light that "breathes" from the top edge of its box. */
@Composable
fun AmbientGlow(
    modifier: Modifier = Modifier,
    peakAlpha: Float = 0.24f,
    periodMs: Int = 3200,
) {
    val transition = rememberInfiniteTransition(label = "ambientGlow")
    val alpha by transition.animateFloat(
        initialValue = peakAlpha * 0.45f,
        targetValue = peakAlpha,
        animationSpec = infiniteRepeatable(
            animation = tween(periodMs, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ambientGlowAlpha",
    )
    Box(
        modifier.drawBehind {
            drawRect(
                Brush.radialGradient(
                    colors = listOf(ScareColors.Red.copy(alpha = alpha), Color.Transparent),
                    center = Offset(size.width / 2f, 0f),
                    radius = size.maxDimension * 0.75f,
                ),
            )
        },
    )
}

/** Small shield-with-exclamation mark used in the header. */
@Composable
fun ShieldMark(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val shield = Path().apply {
            moveTo(w * 0.5f, 0f)
            lineTo(w * 0.92f, h * 0.14f)
            lineTo(w * 0.92f, h * 0.5f)
            cubicTo(w * 0.92f, h * 0.78f, w * 0.7f, h * 0.93f, w * 0.5f, h)
            cubicTo(w * 0.3f, h * 0.93f, w * 0.08f, h * 0.78f, w * 0.08f, h * 0.5f)
            lineTo(w * 0.08f, h * 0.14f)
            close()
        }
        drawPath(shield, Brush.verticalGradient(listOf(ScareColors.Red, ScareColors.RedDeep)))
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(w * 0.45f, h * 0.26f),
            size = Size(w * 0.10f, h * 0.32f),
            cornerRadius = CornerRadius(w * 0.05f),
        )
        drawCircle(Color.White, radius = w * 0.06f, center = Offset(w * 0.5f, h * 0.7f))
    }
}

/** Pulsing "SOS" beacon shown while emergency mode is active. */
@Composable
fun SosIndicator(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "sos")
    fun ring(offsetMs: Int) = infiniteRepeatable<Float>(
        animation = tween(1800, easing = LinearOutSlowInEasing),
        initialStartOffset = StartOffset(offsetMs),
    )
    val ring1 by transition.animateFloat(0f, 1f, ring(0), label = "ring1")
    val ring2 by transition.animateFloat(0f, 1f, ring(600), label = "ring2")
    val ring3 by transition.animateFloat(0f, 1f, ring(1200), label = "ring3")
    val pulse by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(450, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse",
    )

    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val maxRadius = size.minDimension / 2f
            listOf(ring1, ring2, ring3).forEach { progress ->
                drawCircle(
                    color = ScareColors.Red.copy(alpha = (1f - progress) * 0.6f),
                    radius = maxRadius * (0.45f + 0.55f * progress),
                    style = Stroke(width = 4.dp.toPx()),
                )
            }
            drawCircle(
                brush = Brush.radialGradient(listOf(ScareColors.Red, ScareColors.RedDeep)),
                radius = maxRadius * 0.42f * pulse,
            )
        }
        Text(
            text = "SOS",
            color = ScareColors.White,
            fontSize = 40.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 2.sp,
        )
    }
}

/** The two huge home-screen buttons. */
@Composable
fun BigActionButton(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "buttonScale",
    )
    val shape = RoundedCornerShape(32.dp)
    val fill = if (primary) {
        Brush.verticalGradient(listOf(ScareColors.Red, ScareColors.RedDeep))
    } else {
        Brush.verticalGradient(listOf(ScareColors.SurfaceHigh, ScareColors.Surface))
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (primary) 28.dp else 12.dp,
                shape = shape,
                ambientColor = ScareColors.Red,
                spotColor = ScareColors.Red,
            )
            .clip(shape)
            .background(fill)
            .border(
                width = 2.dp,
                color = if (primary) Color.White.copy(alpha = 0.18f) else ScareColors.Red.copy(alpha = 0.75f),
                shape = shape,
            )
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 20.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = ScareColors.White, modifier = Modifier.size(56.dp))
            Text(
                text = title,
                color = ScareColors.White,
                fontSize = 26.sp,
                lineHeight = 30.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.5.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}

enum class Tone { OK, WARN, BAD, IDLE }

private fun Tone.color(): Color = when (this) {
    Tone.OK -> ScareColors.Green
    Tone.WARN -> ScareColors.Amber
    Tone.BAD -> ScareColors.Red
    Tone.IDLE -> ScareColors.Muted
}

/** One line of live status on the emergency screen. Screen readers announce changes. */
@Composable
fun StatusCard(
    label: String,
    value: String,
    tone: Tone,
    modifier: Modifier = Modifier,
    detail: String? = null,
) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(ScareColors.Surface)
            .border(1.dp, tone.color().copy(alpha = 0.4f), shape)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(14.dp).background(tone.color(), CircleShape))
        Spacer(Modifier.width(14.dp))
        Column {
            Text(label, color = ScareColors.Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.5.sp)
            Text(value, color = ScareColors.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            if (detail != null) {
                Text(detail, color = ScareColors.Muted, fontSize = 13.sp, lineHeight = 18.sp)
            }
        }
    }
}

/** Pill-shaped status with a softly pulsing dot (e.g. "SYSTEM READY"). */
@Composable
fun StatusPill(text: String, color: Color, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "pillDot")
    val dotAlpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pillDotAlpha",
    )
    val shape = RoundedCornerShape(50)
    Row(
        modifier = modifier
            .clip(shape)
            .background(ScareColors.Surface)
            .border(1.dp, color.copy(alpha = 0.35f), shape)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(10.dp).graphicsLayer { alpha = dotAlpha }.background(color, CircleShape))
        Spacer(Modifier.width(10.dp))
        Text(text, color = ScareColors.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
    }
}
