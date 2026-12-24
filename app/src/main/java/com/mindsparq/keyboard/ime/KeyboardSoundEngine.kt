package com.mindsparq.keyboard.ime

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import com.mindsparq.keyboard.core.data.KeySoundProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Low-latency synthesized keyboard sound effects powered by SoundPool + tiny cached WAV clips.
 * Works identically in both the system InputMethodService and the companion Live Playground,
 * independent of Android's hidden system touch-sounds flag.
 */
class KeyboardSoundEngine(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var soundPool: SoundPool? = null

    @Volatile
    private var isInitialized = false

    private val loadedMap = ConcurrentHashMap<String, Int>()
    private val readySet = Collections.synchronizedSet(mutableSetOf<Int>())

    private fun ensureLoaded() {
        if (isInitialized) return
        synchronized(this) {
            if (isInitialized) return
            isInitialized = true
            scope.launch {
                runCatching {
                    val attrs = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    val pool = SoundPool.Builder()
                        .setMaxStreams(6)
                        .setAudioAttributes(attrs)
                        .build()

                    pool.setOnLoadCompleteListener { _, sampleId, status ->
                        if (status == 0) {
                            readySet.add(sampleId)
                        }
                    }

                    val dir = File(context.cacheDir, "sfx_v2").apply { mkdirs() }
                    KeySoundProfile.entries.forEach { profile ->
                        val normalFile = File(dir, "${profile.id}_normal.wav")
                        if (!normalFile.exists() || normalFile.length() < 64L) {
                            writeSynthesizedClickWav(normalFile, profile, isSpecial = false)
                        }
                        val specialFile = File(dir, "${profile.id}_special.wav")
                        if (!specialFile.exists() || specialFile.length() < 64L) {
                            writeSynthesizedClickWav(specialFile, profile, isSpecial = true)
                        }
                        val idNormal = pool.load(normalFile.absolutePath, 1)
                        val idSpecial = pool.load(specialFile.absolutePath, 1)
                        loadedMap["${profile.id}_normal"] = idNormal
                        loadedMap["${profile.id}_special"] = idSpecial
                    }
                    soundPool = pool
                }
            }
        }
    }

    fun playKey(
        profile: KeySoundProfile,
        volume: Float,
        isSpecialKey: Boolean = false
    ) {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        if (audio != null && audio.ringerMode != AudioManager.RINGER_MODE_NORMAL) {
            return
        }
        ensureLoaded()
        val vol = volume.coerceIn(0.05f, 1.0f)
        val key = if (isSpecialKey) "${profile.id}_special" else "${profile.id}_normal"
        val sampleId = loadedMap[key]
        val pool = soundPool
        val isReady = sampleId != null && readySet.contains(sampleId)

        if (pool != null && sampleId != null && isReady) {
            val pitchJitter = if (isSpecialKey) 0.94f else (0.98f + Random.nextFloat() * 0.05f)
            runCatching {
                pool.play(sampleId, vol, vol, 1, 0, pitchJitter)
            }
        } else {
            // Immediate system fallback during first ~100ms while SoundPool finishes loading
            runCatching {
                audio?.playSoundEffect(
                    if (isSpecialKey) AudioManager.FX_KEYPRESS_SPACEBAR else AudioManager.FX_KEY_CLICK,
                    vol
                )
            }
        }
    }

    fun release() {
        synchronized(this) {
            runCatching { soundPool?.release() }
            soundPool = null
            loadedMap.clear()
            readySet.clear()
            isInitialized = false
        }
    }

    private fun writeSynthesizedClickWav(file: File, profile: KeySoundProfile, isSpecial: Boolean) {
        val sampleRate = 22050
        val durationMs = when (profile) {
            KeySoundProfile.IOS_POP -> if (isSpecial) 26 else 18
            KeySoundProfile.MECHANICAL -> if (isSpecial) 34 else 26
            KeySoundProfile.WATER_DROP -> if (isSpecial) 38 else 30
            KeySoundProfile.TYPEWRITER -> if (isSpecial) 40 else 30
        }
        val numSamples = (sampleRate * durationMs) / 1000
        val pcm = ShortArray(numSamples)
        val rng = Random(profile.ordinal * 31 + if (isSpecial) 7 else 3)

        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * when (profile) {
                KeySoundProfile.IOS_POP -> 240.0
                KeySoundProfile.MECHANICAL -> 170.0
                KeySoundProfile.WATER_DROP -> 130.0
                KeySoundProfile.TYPEWRITER -> 140.0
            })
            val signal = when (profile) {
                KeySoundProfile.IOS_POP -> {
                    val f1 = if (isSpecial) 560.0 else 920.0
                    val f2 = if (isSpecial) 240.0 else 410.0
                    val click = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 600.0) * 0.35
                    (sin(2.0 * PI * f1 * t) * 0.55 + sin(2.0 * PI * f2 * t) * 0.45) * env + click
                }
                KeySoundProfile.MECHANICAL -> {
                    val base = if (isSpecial) 420.0 else 680.0
                    val snap = if (t < 0.005) (rng.nextDouble() * 2.0 - 1.0) * 0.8 else 0.0
                    val secondClick = if (t in 0.010..0.015) sin(2.0 * PI * 1450.0 * t) * 0.65 else 0.0
                    sin(2.0 * PI * base * t) * env * 0.6 + snap + secondClick
                }
                KeySoundProfile.WATER_DROP -> {
                    val startFreq = if (isSpecial) 420.0 else 650.0
                    val sweepFreq = startFreq + (t / (durationMs / 1000.0)) * 520.0
                    sin(2.0 * PI * sweepFreq * t) * env * 0.85
                }
                KeySoundProfile.TYPEWRITER -> {
                    val metallic = sin(2.0 * PI * (if (isSpecial) 780.0 else 1320.0) * t)
                    val thud = sin(2.0 * PI * 190.0 * t)
                    val burst = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 320.0)
                    (metallic * 0.4 + thud * 0.35 + burst * 0.45) * env
                }
            }
            pcm[i] = (signal.coerceIn(-1.0, 1.0) * Short.MAX_VALUE * 0.88).toInt().toShort()
        }

        val baos = ByteArrayOutputStream(44 + pcm.size * 2)
        val dataSize = pcm.size * 2
        val totalSize = 36 + dataSize

        fun writeStr(s: String) = baos.write(s.toByteArray(Charsets.US_ASCII))
        fun writeIntLe(v: Int) {
            baos.write(v and 0xFF)
            baos.write((v ushr 8) and 0xFF)
            baos.write((v ushr 16) and 0xFF)
            baos.write((v ushr 24) and 0xFF)
        }
        fun writeShortLe(v: Int) {
            baos.write(v and 0xFF)
            baos.write((v ushr 8) and 0xFF)
        }

        writeStr("RIFF")
        writeIntLe(totalSize)
        writeStr("WAVE")
        writeStr("fmt ")
        writeIntLe(16) // PCM subchunk size
        writeShortLe(1) // PCM format
        writeShortLe(1) // Mono
        writeIntLe(sampleRate)
        writeIntLe(sampleRate * 2) // Byte rate
        writeShortLe(2) // Block align
        writeShortLe(16) // Bits per sample
        writeStr("data")
        writeIntLe(dataSize)
        pcm.forEach { sample ->
            val v = sample.toInt()
            baos.write(v and 0xFF)
            baos.write((v ushr 8) and 0xFF)
        }
        FileOutputStream(file).use { it.write(baos.toByteArray()) }
    }
}
