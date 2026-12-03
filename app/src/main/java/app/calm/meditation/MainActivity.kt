package app.calm.meditation

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.ceil

// Вставьте ссылку для пожертвований (Boosty, Ko-fi и т. п.). Пока пусто, кнопка скрыта.
const val SUPPORT_URL = ""

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Settings.load(this)
        Journal.load(this)
        Reminder.load(this)
        Reminder.schedule(this)
        setContent { App() }
    }
}

@Composable
fun App() {
    val theme = themeById(Settings.themeId)
    val view = LocalView.current
    SideEffect {
        val window = (view.context as Activity).window
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !theme.dark
        controller.isAppearanceLightNavigationBars = !theme.dark
    }
    MaterialTheme(colorScheme = theme.colorScheme()) {
        CompositionLocalProvider(
            LocalAppTheme provides theme,
            LocalContentColor provides theme.text,
        ) {
            ThemedBackground(theme) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    Router()
                }
            }
        }
    }
}

@Composable
fun Router() {
    var screen by rememberSaveable { mutableStateOf("home") }
    BackHandler(enabled = screen != "home") { screen = "home" }
    when (screen) {
        "meditate" -> MeditateScreen { screen = "home" }
        "breathe" -> BreatheScreen { screen = "home" }
        "journal" -> JournalScreen { screen = "home" }
        "settings" -> SettingsScreen { screen = "home" }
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
fun BackgroundSound() {
    val context = LocalContext.current
    DisposableEffect(Unit) {
        SoundService.start(context, Settings.soundId)
        onDispose { SoundService.stop(context) }
    }
}

/** Записывает в дневник фактическое время сессии, даже если её завершили раньше. */
@Composable
fun RecordSession(kind: String) {
    DisposableEffect(Unit) {
        val start = SystemClock.elapsedRealtime()
        onDispose { Journal.add(kind, (SystemClock.elapsedRealtime() - start) / 1000) }
    }
}

@Composable
fun HomeScreen(onOpen: (String) -> Unit) {
    val context = LocalContext.current
    val theme = LocalAppTheme.current
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CardArt("lotus", theme.accent, Modifier.size(110.dp))
        Spacer(Modifier.height(8.dp))
        Text("Медитация", fontSize = 38.sp, fontWeight = FontWeight.Bold)
        Text("Без рекламы и подписок", color = theme.dim, fontSize = 18.sp)
        Spacer(Modifier.height(28.dp))
        HomeCard("Медитация", "Таймер, фоновые звуки, чаши", "meditate") { onOpen("meditate") }
        Spacer(Modifier.height(12.dp))
        HomeCard("Дыхание", "Квадратное, 4-7-8 и другие", "breathe") { onOpen("breathe") }
        Spacer(Modifier.height(12.dp))
        HomeCard("Дневник", "Календарь и напоминания", "journal") { onOpen("journal") }
        Spacer(Modifier.height(12.dp))
        HomeCard("Оформление", "Цвета, фоны, колокольчик", "settings") { onOpen("settings") }
        if (SUPPORT_URL.isNotBlank()) {
            Spacer(Modifier.height(24.dp))
            SecondaryButton("Поддержать автора", {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SUPPORT_URL)))
            })
        }
    }
}

@Composable
fun DurationPicker(options: List<Int>, selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { minutes ->
            PillChip(
                "$minutes",
                selected = minutes == selected,
                onClick = { onSelect(minutes) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
fun SoundPicker() {
    val theme = LocalAppTheme.current
    Text("Фоновый звук", color = theme.dim, fontSize = 16.sp)
    Spacer(Modifier.height(8.dp))
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        sounds.forEach { (id, name) ->
            PillChip(name, Settings.soundId == id, { Settings.setSound(id) })
        }
    }
    if (Settings.soundId != "none") {
        Spacer(Modifier.height(8.dp))
        VolumeSlider()
    }
}

@Composable
fun VolumeSlider() {
    val theme = LocalAppTheme.current
    Text("Громкость звука", color = theme.dim, fontSize = 16.sp)
    Slider(value = Settings.volume, onValueChange = { Settings.changeVolume(it) })
}

@Composable
fun MeditateScreen(onClose: () -> Unit) {
    val theme = LocalAppTheme.current
    var minutes by rememberSaveable { mutableIntStateOf(10) }
    var running by rememberSaveable { mutableStateOf(false) }

    if (running) {
        MeditationSession(minutes) { running = false }
        return
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text("Медитация", fontSize = 32.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        Text("Сколько минут?", color = theme.dim, fontSize = 16.sp)
        Spacer(Modifier.height(8.dp))
        DurationPicker(listOf(5, 10, 15, 20, 30), minutes) { minutes = it }
        Spacer(Modifier.height(24.dp))
        SoundPicker()
        Spacer(Modifier.height(32.dp))
        PrimaryButton("Начать", { running = true })
        Spacer(Modifier.height(12.dp))
        SecondaryButton("Назад", onClose)
    }
}

@Composable
fun MeditationSession(minutes: Int, onDone: () -> Unit) {
    val theme = LocalAppTheme.current
    KeepScreenOn()
    BackgroundSound()
    RecordSession("meditate")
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
            fontSize = 76.sp,
            fontWeight = FontWeight.Light,
        )
        Spacer(Modifier.height(8.dp))
        Text("Дышите спокойно", color = theme.dim, fontSize = 18.sp)
        if (Settings.soundId != "none") {
            Spacer(Modifier.height(32.dp))
            Column(Modifier.width(280.dp)) { VolumeSlider() }
        }
        Spacer(Modifier.height(40.dp))
        SecondaryButton("Завершить", onDone, Modifier.width(240.dp))
    }
}

@Composable
fun BreatheScreen(onClose: () -> Unit) {
    val theme = LocalAppTheme.current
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
        Text("Дыхание", fontSize = 32.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        techniques.forEachIndexed { index, technique ->
            Card(
                onClick = { selected = index },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = theme.card),
                border = if (index == selected) BorderStroke(2.dp, theme.accent) else null,
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(technique.name, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                        Text(technique.pattern, color = theme.accent, fontSize = 16.sp)
                    }
                    Text(technique.description, color = theme.dim, fontSize = 15.sp)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("Сколько минут?", color = theme.dim, fontSize = 16.sp)
        Spacer(Modifier.height(8.dp))
        DurationPicker(listOf(1, 3, 5, 10), minutes) { minutes = it }
        Spacer(Modifier.height(20.dp))
        SoundPicker()
        Spacer(Modifier.height(24.dp))
        PrimaryButton("Начать", { running = true })
        Spacer(Modifier.height(12.dp))
        SecondaryButton("Назад", onClose)
    }
}

@Composable
fun BreathingSession(technique: Technique, minutes: Int, onDone: () -> Unit) {
    val theme = LocalAppTheme.current
    KeepScreenOn()
    BackgroundSound()
    RecordSession("breathe")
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
        Text(technique.name, color = theme.dim, fontSize = 18.sp)
        Spacer(Modifier.height(28.dp))
        Box(Modifier.size(280.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .size(280.dp)
                    .graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                    }
                    .background(
                        Brush.radialGradient(
                            listOf(theme.accent.copy(alpha = 0.15f), theme.accent.copy(alpha = 0.55f))
                        ),
                        CircleShape,
                    )
                    .border(3.dp, theme.accent, CircleShape)
            )
            Text("$secondsLeft", fontSize = 56.sp, fontWeight = FontWeight.Light)
        }
        Spacer(Modifier.height(28.dp))
        Text(label, fontSize = 30.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text(
            "Осталось %d:%02d".format(totalSeconds / 60, totalSeconds % 60),
            color = theme.dim,
            fontSize = 16.sp,
        )
        if (Settings.soundId != "none") {
            Spacer(Modifier.height(16.dp))
            Column(Modifier.width(280.dp)) { VolumeSlider() }
        }
        Spacer(Modifier.height(24.dp))
        SecondaryButton("Завершить", onDone, Modifier.width(240.dp))
    }
}

@Composable
fun SettingsScreen(onClose: () -> Unit) {
    val context = LocalContext.current
    val theme = LocalAppTheme.current
    val scope = rememberCoroutineScope()
    var imageError by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) { saveCustomBackground(context, uri) }
                imageError = !ok
                if (ok) {
                    Settings.onBackgroundChanged()
                    Settings.setTheme("custom")
                }
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
    ) {
        Text("Оформление", fontSize = 32.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        themes.forEach { item ->
            Card(
                onClick = {
                    if (item.id == "custom" && !Settings.backgroundFile(context).exists()) {
                        picker.launch("image/*")
                    } else {
                        Settings.setTheme(item.id)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = theme.card),
                border = if (item.id == Settings.themeId) BorderStroke(2.dp, theme.accent) else null,
            ) {
                Row(
                    Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(40.dp)
                            .background(Brush.verticalGradient(listOf(item.top, item.bottom)), CircleShape)
                            .border(2.dp, item.accent, CircleShape)
                    )
                    Spacer(Modifier.width(16.dp))
                    Text(item.name, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
        SecondaryButton("Выбрать картинку из галереи", { picker.launch("image/*") })
        if (imageError) {
            Text("Не удалось открыть картинку", color = theme.dim, fontSize = 15.sp)
        }
        Spacer(Modifier.height(24.dp))
        Text("Звук в начале и в конце", color = theme.dim, fontSize = 16.sp)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("bell" to "Колокольчик", "bowl" to "Поющая чаша").forEach { (id, name) ->
                PillChip(name, Settings.bell == id, {
                    Settings.changeBell(id)
                    Bell.play(id)
                })
            }
        }
        Spacer(Modifier.height(24.dp))
        SecondaryButton("Назад", onClose)
    }
}
