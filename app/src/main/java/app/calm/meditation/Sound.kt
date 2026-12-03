package app.calm.meditation

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import java.util.Random
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/** Фоновые звуки создаются в коде в реальном времени, поэтому файлы не нужны. */
object SoundEngine {
    private const val RATE = 22050

    @Volatile
    private var running = false
    private var track: AudioTrack? = null

    @Volatile
    var volume = 0.6f
        set(value) {
            field = value
            track?.setVolume(value)
        }

    fun start(kind: String) {
        stop()
        running = true
        val minBuffer = AudioTrack.getMinBufferSize(
            RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT
        )
        val audioTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(maxOf(minBuffer, 16384))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
        audioTrack.setVolume(volume)
        track = audioTrack
        audioTrack.play()
        Thread {
            val generator = Generator(kind)
            val buffer = ShortArray(1024)
            while (running && track === audioTrack) {
                for (i in buffer.indices) {
                    val v = (generator.next() * Short.MAX_VALUE).toInt()
                    buffer[i] = v.coerceIn(-32768, 32767).toShort()
                }
                audioTrack.write(buffer, 0, buffer.size)
            }
            audioTrack.stop()
            audioTrack.release()
        }.start()
    }

    fun stop() {
        running = false
        track = null
    }

    /** Самоиграющие чаши: случайные удары разной высоты, которые звучат вместе и с эхом. */
    private class BowlMusic(kind: String) {
        private val rnd = Random()

        private class Voice(val freq: Double, val amp: Float, detune: Double) {
            var age = 0
            val phases = DoubleArray(4)
            val ratios = doubleArrayOf(1.0, 1.0 + detune, 2.71, 5.15)
            val gains = doubleArrayOf(1.0, 0.7, 0.45, 0.18)
            private val decaySteps = doubleArrayOf(0.30, 0.30, 0.6, 1.2).map { exp(-it / RATE) }
            private val env = doubleArrayOf(1.0, 1.0, 1.0, 1.0)

            val done get() = age > RATE * 25

            fun next(): Float {
                val attack = minOf(1.0, age / (0.02 * RATE))
                age++
                var sum = 0.0
                for (i in 0..3) {
                    phases[i] += 2 * PI * freq * ratios[i] / RATE
                    if (phases[i] > 2 * PI) phases[i] -= 2 * PI
                    env[i] *= decaySteps[i]
                    sum += sin(phases[i]) * gains[i] * env[i]
                }
                return (sum * amp * attack).toFloat()
            }
        }

        private val deep = doubleArrayOf(130.81, 146.83, 164.81, 196.0, 220.0)
        private val bright = doubleArrayOf(261.63, 293.66, 329.63, 392.0, 440.0, 523.25)
        private val notes = when (kind) {
            "bowls_deep" -> deep
            "bowls_bright" -> bright
            else -> deep + bright
        }
        private val voices = ArrayList<Voice>()
        private var samples = 0
        private var nextStrike = (0.5 * RATE).toInt()
        private var lastNote = -1

        private val delay = FloatArray(RATE)
        private var delayPos = 0
        private val tap1 = (0.43 * RATE).toInt()
        private val tap2 = (0.71 * RATE).toInt()

        fun next(): Float {
            if (samples >= nextStrike) {
                var index = rnd.nextInt(notes.size)
                if (index == lastNote) index = (index + 1) % notes.size
                lastNote = index
                voices.add(
                    Voice(
                        notes[index],
                        0.12f + rnd.nextFloat() * 0.07f,
                        0.002 + rnd.nextDouble() * 0.004,
                    )
                )
                nextStrike = samples + ((6 + rnd.nextFloat() * 8) * RATE).toInt()
            }
            samples++
            var dry = 0f
            val iterator = voices.iterator()
            while (iterator.hasNext()) {
                val voice = iterator.next()
                dry += voice.next()
                if (voice.done) iterator.remove()
            }
            val echo1 = delay[(delayPos - tap1 + delay.size) % delay.size]
            val echo2 = delay[(delayPos - tap2 + delay.size) % delay.size]
            delay[delayPos] = dry + 0.35f * echo1
            delayPos = (delayPos + 1) % delay.size
            return dry + 0.3f * echo1 + 0.2f * echo2
        }
    }

    private class Generator(private val kind: String) {
        private val rnd = Random()
        private val bowls = if (kind.startsWith("bowls")) BowlMusic(kind) else null
        private var time = 0.0
        private var b0 = 0f
        private var b1 = 0f
        private var b2 = 0f
        private var b3 = 0f
        private var b4 = 0f
        private var b5 = 0f
        private var b6 = 0f
        private var brown = 0f
        private var low = 0f
        private var dropEnv = 0f
        private val phases = DoubleArray(5)
        private val freqs = doubleArrayOf(110.0, 164.81, 220.0, 261.63, 329.63)
        private val periods = doubleArrayOf(13.0, 17.0, 11.0, 19.0, 23.0)

        private fun white() = rnd.nextFloat() * 2f - 1f

        private fun pink(): Float {
            val w = white()
            b0 = 0.99886f * b0 + w * 0.0555179f
            b1 = 0.99332f * b1 + w * 0.0750759f
            b2 = 0.96900f * b2 + w * 0.1538520f
            b3 = 0.86650f * b3 + w * 0.3104856f
            b4 = 0.55000f * b4 + w * 0.5329522f
            b5 = -0.7616f * b5 - w * 0.0168980f
            val out = (b0 + b1 + b2 + b3 + b4 + b5 + b6 + w * 0.5362f) * 0.11f
            b6 = w * 0.115926f
            return out
        }

        private fun brown(): Float {
            brown = (brown + 0.02f * white()) / 1.02f
            return brown * 3.5f
        }

        fun next(): Float {
            time += 1.0 / RATE
            return when (kind) {
                "white" -> white() * 0.3f
                "pink" -> pink() * 0.7f
                "brown" -> brown() * 0.8f
                "rain" -> rain()
                "ocean" -> ocean()
                "ambient" -> ambient()
                "bowls_deep", "bowls_bright", "bowls_mixed" -> bowls?.next() ?: 0f
                else -> 0f
            }
        }

        private fun rain(): Float {
            val w = white()
            low += 0.3f * (w - low)
            val hiss = (w - low) * 0.3f
            if (rnd.nextInt(6000) == 0) dropEnv = 1f
            dropEnv *= 0.996f
            return hiss + pink() * 0.25f + dropEnv * white() * 0.35f
        }

        private fun ocean(): Float {
            val wave = 0.5 + 0.5 * sin(2 * PI * time / 9.0)
            val amp = (0.25 + 0.75 * wave * wave).toFloat()
            low += (0.03f + 0.12f * amp) * (pink() - low)
            return low * amp * 3f
        }

        private fun ambient(): Float {
            var sum = 0.0
            for (i in freqs.indices) {
                phases[i] += 2 * PI * freqs[i] / RATE
                if (phases[i] > 2 * PI) phases[i] -= 2 * PI
                val amp = 0.5 + 0.5 * sin(2 * PI * time / periods[i] + i)
                sum += sin(phases[i]) * amp
            }
            return (sum * 0.14).toFloat()
        }
    }
}

class SoundService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val kind = intent?.getStringExtra(EXTRA_KIND)
        if (kind == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "Фоновый звук", NotificationManager.IMPORTANCE_LOW)
        )
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat)
            .setContentTitle("Медитация")
            .setContentText("Играет фоновый звук")
            .setContentIntent(open)
            .setOngoing(true)
            .build()
        ServiceCompat.startForeground(
            this, 1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        )
        SoundEngine.start(kind)
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        SoundEngine.stop()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL = "sound"
        private const val EXTRA_KIND = "kind"

        fun start(context: Context, kind: String) {
            if (kind == "none") return
            ContextCompat.startForegroundService(
                context,
                Intent(context, SoundService::class.java).putExtra(EXTRA_KIND, kind),
            )
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, SoundService::class.java))
        }
    }
}
