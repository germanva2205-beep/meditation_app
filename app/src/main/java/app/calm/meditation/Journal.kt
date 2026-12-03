package app.calm.meditation

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val ru = Locale("ru")

/** Сколько секунд занимались: [0] медитация, [1] дыхание. Всё хранится только на телефоне. */
object Journal {
    private lateinit var prefs: SharedPreferences
    private val data = HashMap<String, LongArray>()

    var version by mutableIntStateOf(0)
        private set

    fun load(context: Context) {
        prefs = context.getSharedPreferences("journal", Context.MODE_PRIVATE)
        data.clear()
        prefs.all.forEach { (key, value) ->
            val parts = (value as? String)?.split(",")
            if (parts != null && parts.size == 2) {
                data[key] = longArrayOf(parts[0].toLongOrNull() ?: 0, parts[1].toLongOrNull() ?: 0)
            }
        }
    }

    fun add(kind: String, seconds: Long) {
        if (seconds < 10) return
        val key = LocalDate.now().toString()
        val entry = data.getOrPut(key) { LongArray(2) }
        entry[if (kind == "meditate") 0 else 1] += seconds
        prefs.edit().putString(key, "${entry[0]},${entry[1]}").apply()
        version++
    }

    fun day(date: LocalDate): LongArray = data[date.toString()] ?: LongArray(2)

    fun total(date: LocalDate): Long = day(date).sum()

    fun lastDays(count: Int): Long =
        (0 until count).sumOf { total(LocalDate.now().minusDays(it.toLong())) }

    fun streak(): Int {
        var date = LocalDate.now()
        if (total(date) == 0L) date = date.minusDays(1)
        var count = 0
        while (total(date) > 0) {
            count++
            date = date.minusDays(1)
        }
        return count
    }
}

fun formatDuration(seconds: Long): String {
    if (seconds <= 0) return "0 мин"
    if (seconds < 60) return "$seconds сек"
    val minutes = seconds / 60
    return if (minutes < 60) "$minutes мин" else "${minutes / 60} ч ${minutes % 60} мин"
}

object Reminder {
    private lateinit var prefs: SharedPreferences
    private const val CHANNEL = "reminder"

    var enabled by mutableStateOf(false)
        private set
    var hour by mutableIntStateOf(20)
        private set
    var minute by mutableIntStateOf(0)
        private set
    var days by mutableIntStateOf(127)
        private set

    fun load(context: Context) {
        prefs = context.getSharedPreferences("reminder", Context.MODE_PRIVATE)
        enabled = prefs.getBoolean("enabled", false)
        hour = prefs.getInt("hour", 20)
        minute = prefs.getInt("minute", 0)
        days = prefs.getInt("days", 127)
    }

    private fun save() {
        prefs.edit().putBoolean("enabled", enabled).putInt("hour", hour)
            .putInt("minute", minute).putInt("days", days).apply()
    }

    fun turn(context: Context, on: Boolean) {
        enabled = on
        save()
        schedule(context)
    }

    fun changeTime(context: Context, h: Int, m: Int) {
        hour = h
        minute = m
        save()
        schedule(context)
    }

    fun toggleDay(context: Context, index: Int) {
        val updated = days xor (1 shl index)
        if (updated == 0) return
        days = updated
        save()
        schedule(context)
    }

    private fun nextTrigger(): Long? {
        val now = LocalDateTime.now()
        for (i in 0..7) {
            val date = now.toLocalDate().plusDays(i.toLong())
            if (days and (1 shl (date.dayOfWeek.value - 1)) == 0) continue
            val time = date.atTime(hour, minute)
            if (time.isAfter(now)) {
                return time.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            }
        }
        return null
    }

    private fun pending(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context, 100, Intent(context, ReminderReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    fun schedule(context: Context) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val intent = pending(context)
        alarms.cancel(intent)
        if (!enabled) return
        val trigger = nextTrigger() ?: return
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, intent)
    }

    fun show(context: Context) {
        if (!enabled) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "Напоминания", NotificationManager.IMPORTANCE_DEFAULT)
        )
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat)
            .setContentTitle("Время для паузы")
            .setContentText("Пора помедитировать или подышать")
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        manager.notify(2, notification)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        Reminder.load(context)
        Reminder.show(context)
        Reminder.schedule(context)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        Reminder.load(context)
        Reminder.schedule(context)
    }
}

@Composable
fun JournalScreen(onClose: () -> Unit) {
    Journal.version
    val theme = LocalAppTheme.current
    var month by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    var selected by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    val yearMonth = YearMonth.parse(month)
    val selectedDate = LocalDate.parse(selected)
    val today = LocalDate.now()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
    ) {
        Text("Дневник", fontSize = 32.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard("Сегодня", formatDuration(Journal.total(today)), Modifier.weight(1f))
            StatCard("7 дней", formatDuration(Journal.lastDays(7)), Modifier.weight(1f))
            StatCard("Серия", "${Journal.streak()} дн.", Modifier.weight(1f))
        }
        Spacer(Modifier.height(20.dp))

        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            PillChip("‹", false, { month = yearMonth.minusMonths(1).toString() })
            val name = yearMonth.month.getDisplayName(TextStyle.FULL_STANDALONE, ru)
            Text(
                "${name.replaceFirstChar { it.uppercase() }} ${yearMonth.year}",
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
            )
            PillChip("›", false, { month = yearMonth.plusMonths(1).toString() })
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth()) {
            listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс").forEach {
                Text(
                    it, Modifier.weight(1f), color = theme.dim, fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }
        Spacer(Modifier.height(4.dp))

        val offset = yearMonth.atDay(1).dayOfWeek.value - 1
        val rows = (offset + yearMonth.lengthOfMonth() + 6) / 7
        for (row in 0 until rows) {
            Row(Modifier.fillMaxWidth()) {
                for (col in 0 until 7) {
                    val dayNumber = row * 7 + col - offset + 1
                    if (dayNumber < 1 || dayNumber > yearMonth.lengthOfMonth()) {
                        Box(Modifier.weight(1f).aspectRatio(1f))
                        continue
                    }
                    val date = yearMonth.atDay(dayNumber)
                    val minutes = Journal.total(date) / 60.0
                    val strength = if (Journal.total(date) > 0) {
                        0.35f + 0.65f * (minOf(minutes, 30.0) / 30.0).toFloat()
                    } else {
                        0f
                    }
                    var cell = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .padding(3.dp)
                        .clip(CircleShape)
                        .background(theme.accent.copy(alpha = strength))
                    if (date == selectedDate) cell = cell.border(2.dp, theme.text, CircleShape)
                    else if (date == today) cell = cell.border(1.5.dp, theme.dim, CircleShape)
                    Box(
                        cell.clickable { selected = date.toString() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "$dayNumber",
                            fontSize = 15.sp,
                            color = if (strength > 0.6f) theme.onAccent else theme.text,
                            fontWeight = if (date == today) FontWeight.Bold else FontWeight.Normal,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        val entry = Journal.day(selectedDate)
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(theme.card)
                .padding(16.dp)
        ) {
            Text(
                selectedDate.format(DateTimeFormatter.ofPattern("d MMMM", ru)),
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(6.dp))
            Text("Медитация: ${formatDuration(entry[0])}", fontSize = 16.sp)
            Text("Дыхание: ${formatDuration(entry[1])}", fontSize = 16.sp)
        }

        Spacer(Modifier.height(20.dp))
        ReminderSection()
        Spacer(Modifier.height(24.dp))
        SecondaryButton("Назад", onClose)
    }
}

@Composable
fun ReminderSection() {
    val context = LocalContext.current
    val theme = LocalAppTheme.current
    val permission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(theme.card)
            .padding(16.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Напоминание", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Switch(
                checked = Reminder.enabled,
                onCheckedChange = { on ->
                    if (on && Build.VERSION.SDK_INT >= 33 &&
                        ContextCompat.checkSelfPermission(
                            context, Manifest.permission.POST_NOTIFICATIONS
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    Reminder.turn(context, on)
                },
            )
        }
        if (Reminder.enabled) {
            Spacer(Modifier.height(12.dp))
            SecondaryButton("Время: %02d:%02d".format(Reminder.hour, Reminder.minute), {
                TimePickerDialog(
                    context,
                    { _, h, m -> Reminder.changeTime(context, h, m) },
                    Reminder.hour, Reminder.minute, true,
                ).show()
            })
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс").forEachIndexed { index, name ->
                    PillChip(
                        name,
                        selected = Reminder.days and (1 shl index) != 0,
                        onClick = { Reminder.toggleDay(context, index) },
                        modifier = Modifier.weight(1f),
                        compact = true,
                    )
                }
            }
        }
    }
}
