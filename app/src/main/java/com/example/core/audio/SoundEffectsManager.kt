package com.example.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.net.Uri
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Low-latency sound effects engine backed by a single reused SoundPool with
 * USAGE_ASSISTANCE_SONIFICATION so UI feedback never leaks onto the voice-call stream.
 *
 * Generates original synthesized PCM WAV cues per theme (no copyrighted OS audio)
 * and safely supports user-selected document URIs with automatic fallback if a file
 * is missing, revoked, or unreadable.
 */
class SoundEffectsManager(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var soundPool: SoundPool? = null
    private val loadedThemeSounds = ConcurrentHashMap<SoundEvent, Int>()
    private val loadedSoundIds = ConcurrentHashMap.newKeySet<Int>()

    @Volatile
    private var currentTheme: SoundTheme? = null

    @Volatile
    private var currentSettings: SoundSettings = SoundSettings()

    @Volatile
    private var customKeypadSoundId: Int? = null
    @Volatile
    private var customKeypadLoadedUri: String? = null

    @Volatile
    private var customButtonSoundId: Int? = null
    @Volatile
    private var customButtonLoadedUri: String? = null

    @Volatile
    private var isReleased = false

    private val soundPoolLock = Any()

    init {
        ensureSoundPool()
    }

    private fun ensureSoundPool(): SoundPool? {
        if (isReleased) return null
        synchronized(soundPoolLock) {
            if (isReleased) return null
            soundPool?.let { return it }
            return runCatching {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                SoundPool.Builder()
                    .setMaxStreams(6)
                    .setAudioAttributes(attrs)
                    .build()
                    .apply {
                        setOnLoadCompleteListener { _, sampleId, status ->
                            if (status == 0) {
                                loadedSoundIds.add(sampleId)
                            } else {
                                loadedSoundIds.remove(sampleId)
                            }
                        }
                    }
            }.getOrNull().also { soundPool = it }
        }
    }

    fun applySettings(settings: SoundSettings) {
        if (isReleased) return
        val previousTheme = currentTheme
        currentSettings = settings

        if (settings.theme != SoundTheme.SILENT && settings.theme != previousTheme) {
            currentTheme = settings.theme
            scope.launch { preloadTheme(settings.theme) }
        } else if (settings.theme == SoundTheme.SILENT) {
            currentTheme = SoundTheme.SILENT
        }

        if (settings.customKeypadSoundUri != customKeypadLoadedUri) {
            scope.launch {
                loadCustomUri(
                    uriString = settings.customKeypadSoundUri,
                    isKeypad = true
                )
            }
        }
        if (settings.customButtonSoundUri != customButtonLoadedUri) {
            scope.launch {
                loadCustomUri(
                    uriString = settings.customButtonSoundUri,
                    isKeypad = false
                )
            }
        }
    }

    fun play(event: SoundEvent, isLiveTelecomCall: Boolean = false) {
        if (isReleased) return
        val settings = currentSettings
        if (!settings.shouldPlay(event, isLiveTelecomCall)) return
        val pool = ensureSoundPool() ?: return
        val volume = settings.effectiveVolume(event)

        val soundId = when (event) {
            SoundEvent.KEYPAD -> customKeypadSoundId?.takeIf { it in loadedSoundIds }
                ?: loadedThemeSounds[SoundEvent.KEYPAD]
            SoundEvent.BUTTON, SoundEvent.SCREEN_TOUCH -> customButtonSoundId?.takeIf { it in loadedSoundIds }
                ?: loadedThemeSounds[event]
            else -> loadedThemeSounds[event]
        } ?: return

        if (soundId !in loadedSoundIds) return
        runCatching {
            pool.play(soundId, volume, volume, 1, 0, 1.0f)
        }
    }

    /**
     * Plays a direct preview regardless of individual category toggle (still respects Silent theme).
     */
    fun preview(event: SoundEvent, themeOverride: SoundTheme? = null) {
        if (isReleased) return
        val settings = currentSettings
        val targetTheme = themeOverride ?: settings.theme
        if (targetTheme == SoundTheme.SILENT) return
        val pool = ensureSoundPool() ?: return
        val vol = settings.masterVolume.coerceIn(0.15f, 1f)

        val soundId = when (event) {
            SoundEvent.KEYPAD -> customKeypadSoundId?.takeIf { it in loadedSoundIds }
                ?: loadedThemeSounds[SoundEvent.KEYPAD]
            SoundEvent.BUTTON -> customButtonSoundId?.takeIf { it in loadedSoundIds }
                ?: loadedThemeSounds[SoundEvent.BUTTON]
            else -> loadedThemeSounds[event]
        }
        if (soundId != null && soundId in loadedSoundIds && targetTheme == currentTheme) {
            runCatching { pool.play(soundId, vol, vol, 1, 0, 1.0f) }
        } else {
            scope.launch {
                val file = synthesizeEventWav(targetTheme, event) ?: return@launch
                val tempId = runCatching { pool.load(file.absolutePath, 1) }.getOrNull() ?: return@launch
                // Small wait to allow SoundPool load callback to finish for immediate preview
                var waited = 0
                while (tempId !in loadedSoundIds && waited < 250 && !isReleased) {
                    Thread.sleep(20L)
                    waited += 20
                }
                if (!isReleased && tempId in loadedSoundIds) {
                    runCatching { pool.play(tempId, vol, vol, 1, 0, 1.0f) }
                }
                Thread.sleep(300L)
                runCatching {
                    pool.unload(tempId)
                    loadedSoundIds.remove(tempId)
                }
            }
        }
    }

    /**
     * Safely validates that a custom sound URI can be opened before saving it to preferences.
     */
    fun isCustomUriReadable(uriString: String?): Boolean {
        if (uriString.isNullOrBlank()) return false
        return runCatching {
            val uri = Uri.parse(uriString)
            context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                pfd.statSize > 0L
            } ?: false
        }.getOrDefault(false)
    }

    private fun preloadTheme(theme: SoundTheme) {
        if (isReleased) return
        val pool = ensureSoundPool() ?: return
        val oldIds = loadedThemeSounds.values.toList()
        loadedThemeSounds.clear()
        oldIds.forEach { id ->
            runCatching { pool.unload(id) }
            loadedSoundIds.remove(id)
        }

        val events = SoundEvent.entries
        for (event in events) {
            if (isReleased || currentTheme != theme) return
            val wavFile = synthesizeEventWav(theme, event) ?: continue
            val sampleId = runCatching { pool.load(wavFile.absolutePath, 1) }.getOrNull()
            if (sampleId != null && sampleId > 0) {
                loadedThemeSounds[event] = sampleId
            }
        }
    }

    private fun loadCustomUri(uriString: String?, isKeypad: Boolean) {
        val pool = ensureSoundPool() ?: return
        val previousId = if (isKeypad) customKeypadSoundId else customButtonSoundId
        if (previousId != null) {
            runCatching { pool.unload(previousId) }
            loadedSoundIds.remove(previousId)
        }
        if (isKeypad) {
            customKeypadSoundId = null
            customKeypadLoadedUri = uriString
        } else {
            customButtonSoundId = null
            customButtonLoadedUri = uriString
        }

        if (uriString.isNullOrBlank()) return

        var pfd: ParcelFileDescriptor? = null
        try {
            val uri = Uri.parse(uriString)
            pfd = context.contentResolver.openFileDescriptor(uri, "r") ?: return
            if (pfd.statSize <= 0L) return
            val loadedId = pool.load(pfd.fileDescriptor, 0L, pfd.statSize, 1)
            if (loadedId > 0) {
                if (isKeypad) customKeypadSoundId = loadedId else customButtonSoundId = loadedId
            }
        } catch (_: Exception) {
            // Gracefully fall back to the built-in theme sound if URI was revoked/deleted/corrupt
        } finally {
            runCatching { pfd?.close() }
        }
    }

    private fun synthesizeEventWav(theme: SoundTheme, event: SoundEvent): File? {
        return runCatching {
            val dir = File(context.cacheDir, "sound_themes/${theme.name.lowercase()}")
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, "${event.name.lowercase()}_v1.wav")
            if (file.exists() && file.length() > 44L) return file

            val sampleRate = 22_050
            val spec = soundSpecFor(theme, event)
            val totalSamples = (sampleRate * spec.durationSec).toInt().coerceAtLeast(180)
            val pcm = ShortArray(totalSamples)

            for (i in 0 until totalSamples) {
                val t = i.toDouble() / sampleRate.toDouble()
                val progress = i.toDouble() / totalSamples.toDouble()
                val attack = (i.toDouble() / (sampleRate * 0.004)).coerceIn(0.0, 1.0)
                val decay = exp(-spec.decayRate * t)
                val env = attack * decay

                val freq = spec.startFreq + (spec.endFreq - spec.startFreq) * progress
                val sampleVal = when (spec.wave) {
                    WaveShape.SINE -> sin(2.0 * PI * freq * t)
                    WaveShape.GLASS -> 0.70 * sin(2.0 * PI * freq * t) + 0.30 * sin(2.0 * PI * (freq * 2.02) * t)
                    WaveShape.CLICK -> (sin(2.0 * PI * freq * t) + 0.45 * sin(2.0 * PI * (freq * 3.1) * t)) * exp(-55.0 * t)
                    WaveShape.DIGITAL -> {
                        val base = sin(2.0 * PI * freq * t)
                        if (base >= 0.0) 0.65 else -0.65
                    }
                    WaveShape.BUBBLE -> sin(2.0 * PI * (spec.startFreq + (spec.endFreq - spec.startFreq) * progress * progress) * t)
                }

                val amplitude = (sampleVal * env * spec.gain * Short.MAX_VALUE)
                    .toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                pcm[i] = amplitude.toShort()
            }

            writePcm16MonoWav(file, pcm, sampleRate)
            file
        }.getOrNull()
    }

    private fun writePcm16MonoWav(file: File, pcm: ShortArray, sampleRate: Int) {
        val dataSize = pcm.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1) // PCM
            putShort(1) // Mono
            putInt(sampleRate)
            putInt(sampleRate * 2)
            putShort(2) // Block align
            putShort(16) // Bits per sample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }
        val body = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
        pcm.forEach { body.putShort(it) }
        FileOutputStream(file).use { out ->
            out.write(header.array())
            out.write(body.array())
        }
    }

    fun release() {
        if (isReleased) return
        isReleased = true
        scope.cancel()
        synchronized(soundPoolLock) {
            runCatching { soundPool?.release() }
            soundPool = null
            loadedThemeSounds.clear()
            loadedSoundIds.clear()
            customKeypadSoundId = null
            customButtonSoundId = null
        }
    }

    private enum class WaveShape { SINE, GLASS, CLICK, DIGITAL, BUBBLE }

    private data class SoundSpec(
        val wave: WaveShape,
        val startFreq: Double,
        val endFreq: Double,
        val durationSec: Double,
        val decayRate: Double,
        val gain: Double
    )

    private fun soundSpecFor(theme: SoundTheme, event: SoundEvent): SoundSpec {
        val pitchShift = when (event) {
            SoundEvent.KEYPAD -> 1.00
            SoundEvent.BUTTON -> 0.92
            SoundEvent.SCREEN_TOUCH -> 0.85
            SoundEvent.NAVIGATION -> 1.08
            SoundEvent.CONFIRM_CALL -> 1.25
            SoundEvent.CANCEL_CALL -> 0.72
            SoundEvent.SPEAKER_TOGGLE -> 1.18
            SoundEvent.MUTE_TOGGLE -> 0.80
            SoundEvent.KEYPAD_OPEN -> 1.12
            SoundEvent.KEYPAD_CLOSE -> 0.88
            SoundEvent.MENU_OPEN -> 1.06
            SoundEvent.MENU_CLOSE -> 0.84
        }
        return when (theme) {
            SoundTheme.DEFAULT -> SoundSpec(
                wave = WaveShape.SINE,
                startFreq = 640.0 * pitchShift,
                endFreq = 520.0 * pitchShift,
                durationSec = 0.055,
                decayRate = 38.0,
                gain = 0.42
            )
            SoundTheme.SOFT_CLICK -> SoundSpec(
                wave = WaveShape.CLICK,
                startFreq = 520.0 * pitchShift,
                endFreq = 320.0 * pitchShift,
                durationSec = 0.032,
                decayRate = 62.0,
                gain = 0.36
            )
            SoundTheme.GLASS_TAP -> SoundSpec(
                wave = WaveShape.GLASS,
                startFreq = 980.0 * pitchShift,
                endFreq = 760.0 * pitchShift,
                durationSec = 0.068,
                decayRate = 42.0,
                gain = 0.34
            )
            SoundTheme.DIGITAL -> SoundSpec(
                wave = WaveShape.DIGITAL,
                startFreq = 780.0 * pitchShift,
                endFreq = 920.0 * pitchShift,
                durationSec = 0.042,
                decayRate = 46.0,
                gain = 0.22
            )
            SoundTheme.BUBBLE -> SoundSpec(
                wave = WaveShape.BUBBLE,
                startFreq = 380.0 * pitchShift,
                endFreq = 860.0 * pitchShift,
                durationSec = 0.070,
                decayRate = 30.0,
                gain = 0.38
            )
            SoundTheme.MINIMAL -> SoundSpec(
                wave = WaveShape.SINE,
                startFreq = 480.0 * pitchShift,
                endFreq = 460.0 * pitchShift,
                durationSec = 0.028,
                decayRate = 68.0,
                gain = 0.24
            )
            SoundTheme.SILENT -> SoundSpec(
                wave = WaveShape.SINE,
                startFreq = 0.0,
                endFreq = 0.0,
                durationSec = 0.01,
                decayRate = 1.0,
                gain = 0.0
            )
        }
    }
}
