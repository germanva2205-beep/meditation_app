package app.calm.meditation

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.exifinterface.media.ExifInterface
import java.io.File
import kotlin.math.max

val music = listOf(
    Triple("music_almost_floating", "Почти невесомость", R.raw.almost_floating),
    Triple("music_aurora_on_mute", "Северное сияние", R.raw.aurora_on_mute),
    Triple("music_drifting_through_fog", "Дрейф в тумане", R.raw.drifting_through_fog),
    Triple("music_first_light_on_the_ridge", "Первый свет на хребте", R.raw.first_light_on_the_ridge),
    Triple("music_moonlit_moss", "Мох в лунном свете", R.raw.moonlit_moss),
    Triple("music_soft_weightless_hours", "Мягкие часы", R.raw.soft_weightless_hours),
    Triple("music_underwater_dreamscape", "Подводный сон", R.raw.underwater_dreamscape),
    Triple("music_bells_before_sunrise", "Колокола перед рассветом", R.raw.bells_before_sunrise),
    Triple("music_temple_at_dawn", "Храм на рассвете", R.raw.temple_at_dawn),
    Triple("music_moon_through_bamboo", "Луна сквозь бамбук", R.raw.moon_through_bamboo),
    Triple("music_teacup_morning_fog", "Чай и утренний туман", R.raw.teacup_morning_fog),
)

val sounds = listOf(
    "none" to "Без звука",
    "rain" to "Дождь",
    "ocean" to "Океан",
    "ambient" to "Эмбиент",
    "pink" to "Розовый шум",
    "brown" to "Коричневый шум",
    "white" to "Белый шум",
)

object Settings {
    private lateinit var prefs: SharedPreferences

    var themeId by mutableStateOf("light")
        private set
    var bell by mutableStateOf("bell")
        private set
    var soundId by mutableStateOf("none")
        private set
    var volume by mutableFloatStateOf(0.6f)
        private set
    var bgVersion by mutableIntStateOf(0)
        private set

    fun load(context: Context) {
        prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
        themeId = prefs.getString("theme", "light") ?: "light"
        bell = prefs.getString("bell", "bell") ?: "bell"
        soundId = prefs.getString("sound", "none") ?: "none"
        if (soundId != "none" && sounds.none { it.first == soundId } && music.none { it.first == soundId }) soundId = "none"
        volume = prefs.getFloat("volume", 0.6f)
        SoundEngine.volume = volume
    }

    fun setTheme(id: String) {
        themeId = id
        prefs.edit().putString("theme", id).apply()
    }

    fun changeBell(id: String) {
        bell = id
        prefs.edit().putString("bell", id).apply()
    }

    fun setSound(id: String) {
        soundId = id
        prefs.edit().putString("sound", id).apply()
    }

    fun changeVolume(value: Float) {
        volume = value
        SoundEngine.volume = value
        prefs.edit().putFloat("volume", value).apply()
    }

    fun backgroundFile(context: Context) = File(context.filesDir, "bg.jpg")

    fun onBackgroundChanged() {
        bgVersion++
    }
}

/** Уменьшает выбранную картинку и сохраняет её в память приложения. */
fun saveCustomBackground(context: Context, uri: Uri): Boolean {
    return try {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / sample > 2000) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        var bitmap = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: return false
        val rotation = resolver.openInputStream(uri)?.use { ExifInterface(it).rotationDegrees } ?: 0
        if (rotation != 0) {
            val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
            bitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }
        Settings.backgroundFile(context).outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.JPEG, 88, it)
        }
        true
    } catch (e: Exception) {
        false
    }
}
