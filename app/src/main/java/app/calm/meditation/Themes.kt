package app.calm.meditation

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

enum class BgStyle { Blobs, Waves, Stars, Photo }

data class AppTheme(
    val id: String,
    val name: String,
    val dark: Boolean,
    val top: Color,
    val bottom: Color,
    val accent: Color,
    val onAccent: Color,
    val card: Color,
    val text: Color,
    val dim: Color,
    val deco1: Color,
    val deco2: Color,
    val style: BgStyle,
)

private val lightCard = Color.White.copy(alpha = 0.72f)
private val darkCard = Color.White.copy(alpha = 0.12f)

val themes = listOf(
    AppTheme(
        "light", "Светлая", false,
        Color(0xFFF8F4EC), Color(0xFFE6F0EF), Color(0xFF1F6F69), Color.White,
        lightCard, Color(0xFF1B2430), Color(0xFF475565),
        Color(0xFFBFE3DC), Color(0xFFFFD9BF), BgStyle.Blobs,
    ),
    AppTheme(
        "dark", "Тёмная", true,
        Color(0xFF223049), Color(0xFF0C1322), Color(0xFF8EE0D5), Color(0xFF0C1322),
        darkCard, Color(0xFFF3F7FB), Color(0xFFC3CEDB),
        Color(0xFF5C7CB0), Color(0xFFFFF3C4), BgStyle.Stars,
    ),
    AppTheme(
        "sunset", "Закат", false,
        Color(0xFFFFE0BF), Color(0xFFF6A9BC), Color(0xFFA8325A), Color.White,
        lightCard, Color(0xFF3A1F2B), Color(0xFF6B3F50),
        Color(0xFFFFB27A), Color(0xFFE97A9F), BgStyle.Waves,
    ),
    AppTheme(
        "forest", "Лес", false,
        Color(0xFFE2F1DA), Color(0xFFA6D2AE), Color(0xFF2B7348), Color.White,
        lightCard, Color(0xFF11301F), Color(0xFF3A5A46),
        Color(0xFF7DC08B), Color(0xFFD3E8A0), BgStyle.Blobs,
    ),
    AppTheme(
        "ocean", "Океан", false,
        Color(0xFFD3EEF9), Color(0xFF86C3E6), Color(0xFF145F9C), Color.White,
        lightCard, Color(0xFF0D2A3F), Color(0xFF30546C),
        Color(0xFF4FA3D6), Color(0xFF9FD8EE), BgStyle.Waves,
    ),
    AppTheme(
        "lavender", "Лаванда", false,
        Color(0xFFEDE6F9), Color(0xFFC8B7EA), Color(0xFF5E41B5), Color.White,
        lightCard, Color(0xFF291F44), Color(0xFF574874),
        Color(0xFFB59CE6), Color(0xFFF2C6E3), BgStyle.Blobs,
    ),
    AppTheme(
        "night", "Ночь", true,
        Color(0xFF2E1D52), Color(0xFF0D0922), Color(0xFFC1A8FF), Color(0xFF0D0922),
        darkCard, Color(0xFFF5F1FF), Color(0xFFCDC3E8),
        Color(0xFF7B5CC4), Color(0xFFE8D9FF), BgStyle.Stars,
    ),
    AppTheme(
        "custom", "Своя картинка", true,
        Color(0xFF223049), Color(0xFF0C1322), Color(0xFF8EE0D5), Color(0xFF0C1322),
        darkCard, Color.White, Color(0xFFE0E6EE),
        Color.Transparent, Color.Transparent, BgStyle.Photo,
    ),
)

fun themeById(id: String): AppTheme = themes.firstOrNull { it.id == id } ?: themes.first()

val LocalAppTheme = compositionLocalOf { themes.first() }

fun AppTheme.colorScheme(): ColorScheme =
    (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = accent,
        onPrimary = onAccent,
        secondaryContainer = accent,
        onSecondaryContainer = onAccent,
        surface = top,
        onSurface = text,
        background = top,
        onBackground = text,
        onSurfaceVariant = text,
        outline = dim,
        outlineVariant = dim,
    )

@Composable
fun ThemedBackground(theme: AppTheme, content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(Brush.verticalGradient(listOf(theme.top, theme.bottom)))
                    when (theme.style) {
                        BgStyle.Blobs -> drawBlobs(theme.deco1, theme.deco2)
                        BgStyle.Waves -> drawWaves(theme.deco1, theme.deco2)
                        BgStyle.Stars -> drawStars(theme.deco1, theme.deco2)
                        BgStyle.Photo -> Unit
                    }
                }
        )
        if (theme.style == BgStyle.Photo) PhotoBackground()
        content()
    }
}

@Composable
private fun PhotoBackground() {
    val context = LocalContext.current
    val bitmap = remember(Settings.bgVersion) {
        BitmapFactory.decodeFile(Settings.backgroundFile(context).path)?.asImageBitmap()
    }
    if (bitmap != null) {
        Image(bitmap, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
        )
    }
}

private fun DrawScope.drawBlobs(c1: Color, c2: Color) {
    val w = size.width
    val h = size.height
    val blobs = listOf(
        Triple(Offset(w * 0.1f, h * 0.1f), w * 0.85f, c1),
        Triple(Offset(w * 0.95f, h * 0.45f), w * 0.75f, c2),
        Triple(Offset(w * 0.2f, h * 0.95f), w * 0.9f, c1),
    )
    blobs.forEach { (center, radius, color) ->
        drawCircle(
            Brush.radialGradient(
                listOf(color.copy(alpha = 0.6f), Color.Transparent),
                center = center,
                radius = radius,
            ),
            radius = radius,
            center = center,
        )
    }
}

private fun DrawScope.drawWaves(c1: Color, c2: Color) {
    val w = size.width
    val h = size.height
    val layers = listOf(
        Triple(0.70f, 0.045f, c1.copy(alpha = 0.40f)),
        Triple(0.79f, 0.040f, c2.copy(alpha = 0.50f)),
        Triple(0.88f, 0.035f, c1.copy(alpha = 0.60f)),
    )
    layers.forEachIndexed { i, (level, amp, color) ->
        val path = Path().apply {
            moveTo(0f, h)
            var x = 0f
            while (x <= w) {
                val y = h * level + sin(x / w * 2.0 * PI * (1.2 + i * 0.4) + i * 1.7).toFloat() * h * amp
                lineTo(x, y)
                x += 8f
            }
            lineTo(w, h)
            close()
        }
        drawPath(path, color)
    }
}

private fun DrawScope.drawStars(glow: Color, star: Color) {
    val w = size.width
    val h = size.height
    val center = Offset(w * 0.8f, h * 0.15f)
    drawCircle(
        Brush.radialGradient(
            listOf(glow.copy(alpha = 0.35f), Color.Transparent),
            center = center,
            radius = w * 0.7f,
        ),
        radius = w * 0.7f,
        center = center,
    )
    val random = Random(7)
    repeat(90) {
        val radius = (0.6f + random.nextFloat() * 1.6f) * density
        drawCircle(
            star.copy(alpha = 0.3f + random.nextFloat() * 0.6f),
            radius = radius,
            center = Offset(random.nextFloat() * w, random.nextFloat() * h),
        )
    }
}
