package app.calm.meditation

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.ceil

// Замените на свою ссылку: Boosty, Patreon, DonationAlerts, Ko-fi и т. п.
const val SUPPORT_URL = "https://github.com/sponsors/germanva2205-beep"

private val Teal = Color(0xFF7FD1C7)
private val Bg = Color(0xFF0F1B2D)
private val Surface = Color(0xFF1A2A42)
private val TextMain = Color(0xFFE6EDF5)
private val TextDim = Color(0xFF9FB0C5)

private val colors = darkColorScheme(
    primary = Teal,
    onPrimary = Bg,
    background = Bg,
    onBackground = TextMain,
    surface = Surface,
    onSurface = TextMain,
    secondaryContainer = Teal,
    onSecondaryContainer = Bg,
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = colors) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Bg)
                        .statusBarsPadding()
                ) {
                    App()
                }
            }
        }
    }
}

@Composable
fun App() {
    var screen by rememberSaveable { mutableStateOf("home") }
    BackHandler(enabled = screen != "home") { screen = "home" }
    when (screen) {
        "meditate" -> MeditateScreen { screen = "home" }
        "breathe" -> BreatheScreen { screen = "home" }
        else -> HomeScreen { screen = it }
    }
}

@Composable
fun KeepScreenOn() {
    val activity = LocalContext.current as Activity
    DisposableEffect(Unit) {
        activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
}

@Composable
fun HomeScreen(onOpen: (String) -> Unit) {
    val context = LocalContext.current
    Column(
        Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text("Медитация", fontSize = 36.sp, fontWeight = FontWeight.Bold)
        Text("Без рекламы и подписок", color = TextDim, fontSize = 16.sp)
        Spacer(Modifier.height(40.dp))
        HomeCard("Медитация", "Таймер с колокольчиком") { onOpen("meditate") }
        Spacer(Modifier.height(16.dp))
        HomeCard("Дыхание", "Квадратное, 4-7-8 и другие техники") { onOpen("breathe") }
        Spacer(Modifier.height(32.dp))
        OutlinedButton(
            onClick = {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SUPPORT_URL)))
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Поддержать автора", modifier = Modifier.padding(vertical = 6.dp))
        }
    }
}

@Composable
fun HomeCard(title: String, subtitle: String, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Surface),
    ) {
        Column(Modifier.padding(24.dp)) {
            Text(title, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = TextDim, fontSize = 15.sp)
        }
    }
}

@Composable
fun DurationPicker(options: List<Int>, selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { minutes ->
            FilterChip(
                selected = minutes == selected,
                onClick = { onSelect(minutes) },
                label = {
                    Text(
                        "$minutes",
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
fun MeditateScreen(onClose: () -> Unit) {
    var minutes by rememberSaveable { mutableIntStateOf(10) }
    var running by rememberSaveable { mutableStateOf(false) }

    if (running) {
        MeditationSession(minutes) { running = false }
        return
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text("Медитация", fontSize = 30.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("Сколько минут?", color = TextDim)
        Spacer(Modifier.height(16.dp))
        DurationPicker(listOf(5, 10, 15, 20, 30), minutes) { minutes = it }
        Spacer(Modifier.height(40.dp))
        Button(onClick = { running = true }, modifier = Modifier.fillMaxWidth()) {
            Text("Начать", modifier = Modifier.padding(vertical = 8.dp), fontSize = 18.sp)
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onClose, modifier = Modifier.fillMaxWidth()) { Text("Назад") }
    }
}

@Composable
fun MeditationSession(minutes: Int, onDone: () -> Unit) {
    KeepScreenOn()
    var leftMs by remember { mutableLongStateOf(minutes * 60_000L) }

    LaunchedEffect(minutes) {
        val end = SystemClock.elapsedRealtime() + minutes * 60_000L
        Bell.play()
        while (true) {
            val left = end - SystemClock.elapsedRealtime()
            if (left <= 0) break
            leftMs = left
            delay(200)
        }
        Bell.play()
        onDone()
    }

    val totalSeconds = ceil(leftMs / 1000.0).toInt()
    Column(
        Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "%d:%02d".format(totalSeconds / 60, totalSeconds % 60),
            fontSize = 72.sp,
            fontWeight = FontWeight.Light,
        )
        Spacer(Modifier.height(8.dp))
        Text("Дышите спокойно", color = TextDim)
        Spacer(Modifier.height(56.dp))
        OutlinedButton(onClick = onDone) { Text("Завершить") }
    }
}

@Composable
fun BreatheScreen(onClose: () -> Unit) {
    var selected by rememberSaveable { mutableIntStateOf(0) }
    var minutes by rememberSaveable { mutableIntStateOf(3) }
    var running by rememberSaveable { mutableStateOf(false) }

    if (running) {
        BreathingSession(techniques[selected], minutes) { running = false }
        return
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
    ) {
        Text("Дыхание", fontSize = 30.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        techniques.forEachIndexed { index, technique ->
            Card(
                onClick = { selected = index },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Surface),
                border = if (index == selected) BorderStroke(2.dp, Teal) else null,
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(technique.name, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                        Text(technique.pattern, color = Teal)
                    }
                    Text(technique.description, color = TextDim, fontSize = 14.sp)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("Сколько минут?", color = TextDim)
        Spacer(Modifier.height(8.dp))
        DurationPicker(listOf(1, 3, 5, 10), minutes) { minutes = it }
        Spacer(Modifier.height(24.dp))
        Button(onClick = { running = true }, modifier = Modifier.fillMaxWidth()) {
            Text("Начать", modifier = Modifier.padding(vertical = 8.dp), fontSize = 18.sp)
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onClose, modifier = Modifier.fillMaxWidth()) { Text("Назад") }
    }
}

@Composable
fun BreathingSession(technique: Technique, minutes: Int, onDone: () -> Unit) {
    KeepScreenOn()
    val context = LocalContext.current
    val scale = remember { Animatable(SCALE_OUT) }
    var label by remember { mutableStateOf("") }
    var secondsLeft by remember { mutableIntStateOf(0) }
    var totalLeftMs by remember { mutableLongStateOf(minutes * 60_000L) }

    LaunchedEffect(technique, minutes) {
        val end = SystemClock.elapsedRealtime() + minutes * 60_000L
        Bell.play()
        while (SystemClock.elapsedRealtime() < end) {
            for (phase in technique.phases) {
                if (SystemClock.elapsedRealtime() >= end) break
                label = phase.label
                vibrateShort(context)
                val phaseEnd = SystemClock.elapsedRealtime() + phase.ms
                launch {
                    scale.animateTo(phase.scale, tween(phase.ms.toInt(), easing = LinearEasing))
                }
                while (true) {
                    val now = SystemClock.elapsedRealtime()
                    if (now >= phaseEnd || now >= end) break
                    secondsLeft = ceil((phaseEnd - now) / 1000.0).toInt()
                    totalLeftMs = end - now
                    delay(100)
                }
            }
        }
        Bell.play()
        onDone()
    }

    val totalSeconds = ceil(totalLeftMs / 1000.0).toInt()
    Column(
        Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(technique.name, color = TextDim)
        Spacer(Modifier.height(32.dp))
        Box(Modifier.size(280.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .size(280.dp)
                    .graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                    }
                    .background(Teal.copy(alpha = 0.35f), CircleShape)
            )
            Text("$secondsLeft", fontSize = 56.sp, fontWeight = FontWeight.Light)
        }
        Spacer(Modifier.height(32.dp))
        Text(label, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text("Осталось %d:%02d".format(totalSeconds / 60, totalSeconds % 60), color = TextDim)
        Spacer(Modifier.height(40.dp))
        OutlinedButton(onClick = onDone) { Text("Завершить") }
    }
}
