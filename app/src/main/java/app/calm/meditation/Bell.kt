package app.calm.meditation

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.VibrationEffect
import android.os.Vibrator
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/** Колокольчик и поющая чаша синтезируются в коде, аудиофайлы не нужны. */
object Bell {
    private const val RATE = 22050

    private fun synth(seconds: Int, tone: (Double) -> Double): ShortArray =
        ShortArray(RATE * seconds) { i ->
            val t = i / RATE.toDouble()
            val fadeIn = minOf(1.0, t / 0.005)
            (tone(t) * fadeIn * 0.5 * Short.MAX_VALUE).toInt().toShort()
        }

    private val bell: ShortArray by lazy {
        synth(4) { t ->
            sin(2 * PI * 528 * t) * exp(-1.2 * t) +
                0.4 * sin(2 * PI * 528 * 2.76 * t) * exp(-3.0 * t) +
                0.2 * sin(2 * PI * 528 * 5.4 * t) * exp(-5.0 * t)
        }
    }

    // Близкие частоты дают медленное биение, как у настоящей чаши.
    private val bowl: ShortArray by lazy {
        synth(9) { t ->
            (sin(2 * PI * 196.0 * t) + 0.8 * sin(2 * PI * 197.2 * t)) * 0.5 * exp(-0.45 * t) +
                0.5 * sin(2 * PI * 196.0 * 2.71 * t) * exp(-0.9 * t) +
                0.2 * sin(2 * PI * 196.0 * 5.15 * t) * exp(-1.6 * t)
        }
    }

    fun play(kind: String = Settings.bell) {
        val samples = if (kind == "bowl") bowl else bell
        Thread {
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(samples.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep(samples.size * 1000L / RATE + 200)
            track.release()
        }.start()
    }
}

@Suppress("DEPRECATION")
fun vibrateShort(context: Context) {
    val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
    vibrator.vibrate(VibrationEffect.createOneShot(40, VibrationEffect.DEFAULT_AMPLITUDE))
}
