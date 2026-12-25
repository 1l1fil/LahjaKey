package com.abdulrahman.lahjakey.ime.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import com.abdulrahman.lahjakey.data.preferences.KeyboardSoundProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class KeySoundRole {
    LETTER,
    SPACE,
    BACKSPACE,
    ENTER
}

/**
 * Pure-Kotlin PCM/WAV synthesizer creating distinct, crisp, studio-tuned keyboard acoustics
 * with zero copyrighted audio assets and tiny footprint.
 */
object SoundSynthesizer {
    const val SAMPLE_RATE = 22050

    fun synthesizeWavBytes(profile: KeyboardSoundProfile, role: KeySoundRole): ByteArray {
        if (profile == KeyboardSoundProfile.SILENT) return ByteArray(0)
        val samples = synthesizePcm16(profile, role)
        return encodeWav16BitMono(samples, SAMPLE_RATE)
    }

    fun synthesizePcm16(profile: KeyboardSoundProfile, role: KeySoundRole): ShortArray {
        val rolePitchMult = when (role) {
            KeySoundRole.LETTER -> 1.0
            KeySoundRole.SPACE -> 0.72
            KeySoundRole.BACKSPACE -> 1.24
            KeySoundRole.ENTER -> 0.88
        }
        val durationMs = when (profile) {
            KeyboardSoundProfile.SOFT_CLASSIC -> if (role == KeySoundRole.SPACE) 26 else 19
            KeyboardSoundProfile.MECHANICAL_THOCK -> if (role == KeySoundRole.SPACE) 48 else 36
            KeyboardSoundProfile.MECHANICAL_CLICKY -> if (role == KeySoundRole.SPACE) 38 else 28
            KeyboardSoundProfile.TYPEWRITER -> if (role == KeySoundRole.ENTER) 62 else 40
            KeyboardSoundProfile.WATER_DROP -> if (role == KeySoundRole.SPACE) 58 else 44
            KeyboardSoundProfile.WARM_WOOD -> if (role == KeySoundRole.SPACE) 42 else 30
            KeyboardSoundProfile.SILENT -> 0
        }
        val count = ((SAMPLE_RATE * durationMs) / 1000.0).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        val rng = Random(profile.ordinal * 31 + role.ordinal * 7 + 13)

        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE.toDouble()
            val sample: Double = when (profile) {
                KeyboardSoundProfile.SILENT -> 0.0

                KeyboardSoundProfile.SOFT_CLASSIC -> {
                    val env = exp(-t * 210.0)
                    val tone = sin(2.0 * PI * (460.0 * rolePitchMult) * t)
                    val click = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 720.0) * 0.28
                    (tone * 0.58 + click) * env
                }

                KeyboardSoundProfile.MECHANICAL_THOCK -> {
                    val bodyEnv = exp(-t * 95.0)
                    val thockFreq = (170.0 * rolePitchMult) * (1.0 + 0.65 * exp(-t * 140.0))
                    val body = sin(2.0 * PI * thockFreq * t)
                    val housing = sin(2.0 * PI * (410.0 * rolePitchMult) * t) * exp(-t * 280.0) * 0.25
                    val tick = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 950.0) * 0.30
                    (body * 0.72 + housing + tick) * bodyEnv
                }

                KeyboardSoundProfile.MECHANICAL_CLICKY -> {
                    val transient = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 1050.0) * 0.65
                    val snap = sin(2.0 * PI * (2150.0 * rolePitchMult) * t) * exp(-t * 480.0) * 0.52
                    val low = sin(2.0 * PI * (310.0 * rolePitchMult) * t) * exp(-t * 160.0) * 0.38
                    val doubleClick = if (t in 0.008..0.020) {
                        sin(2.0 * PI * (2700.0 * rolePitchMult) * (t - 0.008)) * exp(-(t - 0.008) * 650.0) * 0.32
                    } else 0.0
                    transient + snap + low + doubleClick
                }

                KeyboardSoundProfile.TYPEWRITER -> {
                    val strike = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 420.0) * 0.68
                    val metalFreq = if (role == KeySoundRole.ENTER) 1320.0 else 940.0 * rolePitchMult
                    val metal = sin(2.0 * PI * metalFreq * t) * exp(-t * (if (role == KeySoundRole.ENTER) 65.0 else 210.0)) * 0.45
                    val thud = sin(2.0 * PI * 145.0 * t) * exp(-t * 115.0) * 0.40
                    strike + metal + thud
                }

                KeyboardSoundProfile.WATER_DROP -> {
                    val base = 520.0 * rolePitchMult
                    val sweepFreq = base + 920.0 * (1.0 - exp(-t * 58.0))
                    val env = sin((i.toDouble() / count.toDouble()).coerceIn(0.0, 1.0) * PI) * exp(-t * 46.0)
                    sin(2.0 * PI * sweepFreq * t) * env * 0.90
                }

                KeyboardSoundProfile.WARM_WOOD -> {
                    val env = exp(-t * 135.0)
                    val fundamental = sin(2.0 * PI * (340.0 * rolePitchMult) * t)
                    val overtone = sin(2.0 * PI * (980.0 * rolePitchMult) * t) * exp(-t * 260.0) * 0.30
                    val softAir = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 900.0) * 0.16
                    (fundamental * 0.72 + overtone + softAir) * env
                }
            }
            val scaled = (sample * 24000.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i] = scaled.toShort()
        }
        return out
    }

    private fun encodeWav16BitMono(samples: ShortArray, sampleRate: Int): ByteArray {
        val dataBytes = samples.size * 2
        val totalBytes = 44 + dataBytes
        val out = ByteArrayOutputStream(totalBytes)
        fun writeAscii(s: String) = out.write(s.toByteArray(Charsets.US_ASCII))
        fun writeIntLE(v: Int) {
            out.write(v and 0xFF)
            out.write((v shr 8) and 0xFF)
            out.write((v shr 16) and 0xFF)
            out.write((v shr 24) and 0xFF)
        }
        fun writeShortLE(v: Int) {
            out.write(v and 0xFF)
            out.write((v shr 8) and 0xFF)
        }

        writeAscii("RIFF")
        writeIntLE(36 + dataBytes)
        writeAscii("WAVE")
        writeAscii("fmt ")
        writeIntLE(16) // PCM chunk size
        writeShortLE(1) // PCM format
        writeShortLE(1) // Mono
        writeIntLE(sampleRate)
        writeIntLE(sampleRate * 2) // byte rate
        writeShortLE(2) // block align
        writeShortLE(16) // bits per sample
        writeAscii("data")
        writeIntLE(dataBytes)
        for (s in samples) {
            writeShortLE(s.toInt())
        }
        return out.toByteArray()
    }
}

/**
 * Low-latency SoundPool keyboard sound engine (maxStreams = 6) with silent/vibrate ringer respect.
 */
class KeyboardSoundEngine(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(6)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val loadedIds = ConcurrentHashMap<Pair<KeyboardSoundProfile, KeySoundRole>, Int>()

    @Volatile
    private var prepared = false

    fun prewarm() {
        if (prepared) return
        prepared = true
        scope.launch(Dispatchers.IO) {
            val cacheDir = File(context.cacheDir, "key_sounds").apply { mkdirs() }
            for (profile in KeyboardSoundProfile.entries) {
                if (profile == KeyboardSoundProfile.SILENT) continue
                for (role in KeySoundRole.entries) {
                    runCatching {
                        val file = File(cacheDir, "${profile.id}_${role.name.lowercase()}.wav")
                        if (!file.exists() || file.length() < 100L) {
                            file.writeBytes(SoundSynthesizer.synthesizeWavBytes(profile, role))
                        }
                        val sampleId = soundPool.load(file.absolutePath, 1)
                        if (sampleId != 0) {
                            loadedIds[profile to role] = sampleId
                        }
                    }
                }
            }
        }
    }

    fun play(
        profile: KeyboardSoundProfile,
        role: KeySoundRole,
        volume: Float,
        respectSilentRinger: Boolean
    ) {
        if (profile == KeyboardSoundProfile.SILENT) return
        if (respectSilentRinger && audioManager != null && audioManager.ringerMode != AudioManager.RINGER_MODE_NORMAL) {
            return
        }
        prewarm()
        val id = loadedIds[profile to role] ?: return
        val vol = volume.coerceIn(0.05f, 1.0f)
        runCatching {
            soundPool.play(id, vol, vol, 1, 0, 1.0f)
        }
    }

    fun playPreview(profile: KeyboardSoundProfile, volume: Float) {
        play(profile, KeySoundRole.LETTER, volume, respectSilentRinger = false)
    }

    fun release() {
        runCatching { soundPool.release() }
        loadedIds.clear()
        prepared = false
    }
}
