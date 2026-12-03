package app.calm.meditation

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
private fun rememberPress(): Pair<MutableInteractionSource, Float> {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, label = "press")
    return source to scale
}

private fun AppTheme.gradient() =
    Brush.horizontalGradient(listOf(lerp(accent, Color.White, 0.25f), accent))

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val theme = LocalAppTheme.current
    val (source, scale) = rememberPress()
    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier
            .fillMaxWidth()
            .height(58.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(10.dp, shape, ambientColor = theme.accent, spotColor = theme.accent)
            .clip(shape)
            .background(theme.gradient())
            .drawBehind {
                drawCircle(
                    Color.White.copy(alpha = 0.18f),
                    radius = size.height * 0.9f,
                    center = Offset(size.width * 0.92f, -size.height * 0.1f),
                )
                drawCircle(
                    Color.White.copy(alpha = 0.12f),
                    radius = size.height * 0.6f,
                    center = Offset(size.width * 0.78f, size.height * 1.1f),
                )
            }
            .clickable(interactionSource = source, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = theme.onAccent, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val theme = LocalAppTheme.current
    val (source, scale) = rememberPress()
    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier
            .fillMaxWidth()
            .height(52.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(theme.card)
            .border(1.8.dp, theme.accent, shape)
            .clickable(interactionSource = source, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = theme.accent, fontSize = 17.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun PillChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val theme = LocalAppTheme.current
    val shape = RoundedCornerShape(50)
    val look = if (selected) {
        Modifier.background(theme.gradient(), shape)
    } else {
        Modifier
            .background(theme.card, shape)
            .border(1.2.dp, theme.dim.copy(alpha = 0.45f), shape)
    }
    Box(
        modifier
            .clip(shape)
            .then(look)
            .clickable(onClick = onClick)
            .padding(horizontal = if (compact) 2.dp else 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = if (selected) theme.onAccent else theme.text,
            fontSize = if (compact) 14.sp else 16.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun HomeCard(title: String, subtitle: String, art: String, onClick: () -> Unit) {
    val theme = LocalAppTheme.current
    val shape = RoundedCornerShape(24.dp)
    val (source, scale) = rememberPress()
    Row(
        Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(
                Brush.horizontalGradient(listOf(theme.card, theme.accent.copy(alpha = 0.22f)))
            )
            .border(1.dp, Color.White.copy(alpha = 0.35f), shape)
            .clickable(interactionSource = source, indication = null, onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = theme.dim, fontSize = 15.sp)
        }
        CardArt(art, theme.accent, Modifier.size(64.dp))
    }
}

/** Картинки рисуются кодом, поэтому не нужны файлы и размер приложения не растёт. */
@Composable
fun CardArt(kind: String, color: Color, modifier: Modifier = Modifier.size(64.dp)) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        when (kind) {
            "lotus" -> {
                val pivot = Offset(w / 2, h * 0.9f)
                listOf(-75f, -50f, -25f, 0f, 25f, 50f, 75f).forEach { angle ->
                    rotate(angle, pivot) {
                        drawOval(
                            color.copy(alpha = 0.30f),
                            Offset(w * 0.40f, h * 0.05f),
                            Size(w * 0.20f, h * 0.80f),
                        )
                    }
                }
                listOf(-40f, -20f, 0f, 20f, 40f).forEach { angle ->
                    rotate(angle, pivot) {
                        drawOval(
                            color.copy(alpha = 0.60f),
                            Offset(w * 0.40f, h * 0.22f),
                            Size(w * 0.20f, h * 0.63f),
                        )
                    }
                }
            }
            "meditate" -> {
                drawArc(
                    color.copy(alpha = 0.75f), 0f, 180f, true,
                    Offset(w * 0.1f, h * 0.30f), Size(w * 0.8f, h * 0.6f),
                )
                drawArc(
                    color.copy(alpha = 0.5f), 210f, 120f, false,
                    Offset(w * 0.25f, h * 0.0f), Size(w * 0.5f, h * 0.36f),
                    style = Stroke(w * 0.05f, cap = StrokeCap.Round),
                )
            }
            "breathe" -> {
                val center = Offset(w / 2, h / 2)
                listOf(0.48f, 0.34f, 0.20f).forEachIndexed { i, r ->
                    drawCircle(
                        color.copy(alpha = 0.25f + i * 0.2f), w * r, center,
                        style = Stroke(w * 0.05f),
                    )
                }
                drawCircle(color.copy(alpha = 0.85f), w * 0.08f, center)
            }
            "journal" -> {
                drawRoundRect(
                    color.copy(alpha = 0.8f), Offset(w * 0.1f, h * 0.15f), Size(w * 0.8f, h * 0.75f),
                    CornerRadius(w * 0.12f), Stroke(w * 0.05f),
                )
                drawLine(
                    color.copy(alpha = 0.8f), Offset(w * 0.1f, h * 0.37f), Offset(w * 0.9f, h * 0.37f),
                    w * 0.05f,
                )
                for (row in 0..2) for (col in 0..3) {
                    val on = (row * 4 + col) % 3 == 0
                    drawCircle(
                        color.copy(alpha = if (on) 0.9f else 0.35f), w * 0.04f,
                        Offset(w * (0.22f + col * 0.19f), h * (0.5f + row * 0.14f)),
                    )
                }
            }
            else -> {
                listOf(
                    Offset(w * 0.38f, h * 0.38f),
                    Offset(w * 0.62f, h * 0.38f),
                    Offset(w * 0.5f, h * 0.62f),
                ).forEachIndexed { i, c ->
                    drawCircle(color.copy(alpha = 0.35f + i * 0.15f), w * 0.26f, c)
                }
            }
        }
    }
}

@Composable
fun StatCard(title: String, value: String, modifier: Modifier = Modifier, height: Dp = 84.dp) {
    val theme = LocalAppTheme.current
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier
            .height(height)
            .clip(shape)
            .background(theme.card)
            .padding(12.dp),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
    ) {
        Text(title, color = theme.dim, fontSize = 14.sp)
        Text(value, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
    }
}


@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun nunito(w: Int) = androidx.compose.ui.text.font.Font(
    R.font.nunito,
    androidx.compose.ui.text.font.FontWeight(w),
    variationSettings = androidx.compose.ui.text.font.FontVariation.Settings(
        androidx.compose.ui.text.font.FontVariation.weight(w),
    ),
)

val AppFont = androidx.compose.ui.text.font.FontFamily(
    nunito(400), nunito(500), nunito(600), nunito(700), nunito(800),
)

fun appTypography(): androidx.compose.material3.Typography {
    val d = androidx.compose.material3.Typography()
    return androidx.compose.material3.Typography(
        displayLarge = d.displayLarge.copy(fontFamily = AppFont),
        displayMedium = d.displayMedium.copy(fontFamily = AppFont),
        displaySmall = d.displaySmall.copy(fontFamily = AppFont),
        headlineLarge = d.headlineLarge.copy(fontFamily = AppFont),
        headlineMedium = d.headlineMedium.copy(fontFamily = AppFont),
        headlineSmall = d.headlineSmall.copy(fontFamily = AppFont),
        titleLarge = d.titleLarge.copy(fontFamily = AppFont),
        titleMedium = d.titleMedium.copy(fontFamily = AppFont),
        titleSmall = d.titleSmall.copy(fontFamily = AppFont),
        bodyLarge = d.bodyLarge.copy(fontFamily = AppFont),
        bodyMedium = d.bodyMedium.copy(fontFamily = AppFont),
        bodySmall = d.bodySmall.copy(fontFamily = AppFont),
        labelLarge = d.labelLarge.copy(fontFamily = AppFont),
        labelMedium = d.labelMedium.copy(fontFamily = AppFont),
        labelSmall = d.labelSmall.copy(fontFamily = AppFont),
    )
}

@Composable
fun TechniqueCard(
    name: String,
    pattern: String,
    description: String,
    kind: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val theme = LocalAppTheme.current
    val shape = RoundedCornerShape(22.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .shadow(if (selected) 8.dp else 3.dp, shape, spotColor = theme.accent)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(theme.card, theme.accent.copy(alpha = if (selected) 0.30f else 0.14f)),
                ),
            )
            .then(if (selected) Modifier.border(2.dp, theme.accent, shape) else Modifier)
            .clickable(onClick = onClick),
    ) {
        Canvas(Modifier.matchParentSize()) {
            val c = Offset(size.width * 0.88f, size.height * 0.5f)
            val base = size.height * 0.9f
            for (i in 0..3) {
                val r = base * (0.35f + 0.28f * i) * (if (kind % 2 == 0) 1f else 0.85f)
                drawCircle(theme.accent.copy(alpha = 0.16f - 0.03f * i), r, c, style = Stroke(width = 3f + kind))
            }
            drawCircle(theme.accent.copy(alpha = 0.22f), size.height * 0.16f, c)
        }
        Column(Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
            Text(name, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Spacer(Modifier.height(6.dp))
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(theme.accent.copy(alpha = 0.20f))
                    .padding(horizontal = 12.dp, vertical = 3.dp),
            ) {
                Text(pattern, color = theme.accent, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            Spacer(Modifier.height(6.dp))
            Text(description, color = theme.dim, fontSize = 15.sp, modifier = Modifier.padding(end = 56.dp))
        }
    }
}
