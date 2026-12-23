package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.speech.tts.TextToSpeech
import android.util.Log
import com.example.data.RoleId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private const val TAG = "VoiceAndSfxEngine"
private const val SAMPLE_RATE = 16000

enum class SfxType {
    GUNSHOT, SHOTGUN, HIT, CRIT, SKILL, HEAL, ALARM, REPAIR, LEVEL_UP, VICTORY, GAME_OVER, CLICK,
    TYPEWRITER, ZOMBIE_GROAN, WOUND, LOOT, GOOD_EVENT, RADIO_STATIC, KIDNAP_SIREN
}

class VoiceAndSfxEngine(context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    @Volatile
    var soundEnabled: Boolean = true

    @Volatile
    var voiceEnabled: Boolean = true

    private var lastVoiceMs = 0L

    init {
        runCatching {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val esLoc = listOf(Locale("es", "MX"), Locale("es", "ES"), Locale("es", "US"))
                        .firstOrNull { (tts?.isLanguageAvailable(it) ?: -1) >= TextToSpeech.LANG_AVAILABLE }
                        ?: Locale("es")
                    tts?.language = esLoc
                    ttsReady = true
                } else {
                    Log.w(TAG, "TTS unavailable with status=$status")
                }
            }
        }.onFailure { Log.w(TAG, "Failed to init TTS", it) }
    }

    fun speakCharacter(role: RoleId, phrase: String, force: Boolean = false) {
        if (!voiceEnabled || !ttsReady || phrase.isBlank()) return
        val now = System.currentTimeMillis()
        if (!force && now - lastVoiceMs < 2400L) return
        lastVoiceMs = now

        val (pitch, rate) = when (role) {
            RoleId.MEDICO -> 1.08f to 0.96f
            RoleId.FRANCOTIRADOR -> 0.86f to 0.88f
            RoleId.MECANICO -> 0.78f to 0.95f
            RoleId.BOMBERO -> 0.74f to 0.92f
            RoleId.POLICIA -> 0.90f to 1.02f
            RoleId.EXPLORADOR -> 1.02f to 1.06f
            RoleId.COCINERO -> 0.95f to 1.00f
            RoleId.RADIO -> 1.15f to 1.10f
            RoleId.ATLETA -> 1.12f to 1.14f
            RoleId.SAQUEADOR -> 0.92f to 1.08f
            RoleId.QUIMICO -> 1.04f to 0.98f
            RoleId.VIGILANTE -> 0.80f to 0.94f
        }
        runCatching {
            tts?.setPitch(pitch)
            tts?.setSpeechRate(rate)
            tts?.speak(phrase, TextToSpeech.QUEUE_FLUSH, null, "fc_${role.name}_$now")
        }
    }

    fun playSfx(type: SfxType) {
        if (!soundEnabled) return
        scope.launch {
            runCatching {
                val samples = synthesize(type)
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(samples.size * 2)
                    .build()
                track.write(samples, 0, samples.size)
                track.play()
                val durationMs = (samples.size * 1000L / SAMPLE_RATE) + 40L
                kotlinx.coroutines.delay(durationMs)
                track.release()
            }
        }
    }

    private fun synthesize(type: SfxType): ShortArray {
        return when (type) {
            SfxType.GUNSHOT -> makeNoiseBurst(durationMs = 85, amp = 0.35f, startFreq = 320f, endFreq = 90f)
            SfxType.SHOTGUN -> makeNoiseBurst(durationMs = 150, amp = 0.45f, startFreq = 190f, endFreq = 55f)
            SfxType.HIT -> makeTone(durationMs = 60, f0 = 180f, f1 = 75f, amp = 0.25f)
            SfxType.CRIT -> makeTone(durationMs = 130, f0 = 620f, f1 = 980f, amp = 0.28f)
            SfxType.SKILL -> makeTone(durationMs = 260, f0 = 330f, f1 = 880f, amp = 0.28f)
            SfxType.HEAL -> makeTone(durationMs = 220, f0 = 440f, f1 = 660f, amp = 0.22f)
            SfxType.ALARM -> makeTone(durationMs = 280, f0 = 520f, f1 = 290f, amp = 0.28f)
            SfxType.REPAIR -> makeNoiseBurst(durationMs = 110, amp = 0.24f, startFreq = 480f, endFreq = 260f)
            SfxType.LEVEL_UP -> makeArpeggio(listOf(440f, 554f, 659f, 880f), stepMs = 70, amp = 0.26f)
            SfxType.VICTORY -> makeArpeggio(listOf(392f, 523f, 659f, 784f), stepMs = 95, amp = 0.28f)
            SfxType.GAME_OVER -> makeArpeggio(listOf(320f, 250f, 195f, 130f), stepMs = 140, amp = 0.30f)
            SfxType.CLICK -> makeTone(durationMs = 35, f0 = 780f, f1 = 540f, amp = 0.16f)
            SfxType.TYPEWRITER -> makeTone(durationMs = 18, f0 = 980f, f1 = 760f, amp = 0.08f)
            SfxType.ZOMBIE_GROAN -> makeNoiseBurst(durationMs = 240, amp = 0.34f, startFreq = 140f, endFreq = 62f)
            SfxType.WOUND -> makeNoiseBurst(durationMs = 135, amp = 0.38f, startFreq = 420f, endFreq = 110f)
            SfxType.LOOT -> makeArpeggio(listOf(523f, 659f, 784f), stepMs = 55, amp = 0.22f)
            SfxType.GOOD_EVENT -> makeArpeggio(listOf(440f, 587f, 740f), stepMs = 65, amp = 0.22f)
            SfxType.RADIO_STATIC -> makeNoiseBurst(durationMs = 160, amp = 0.18f, startFreq = 1800f, endFreq = 650f)
            SfxType.KIDNAP_SIREN -> makeArpeggio(listOf(660f, 440f, 660f, 440f), stepMs = 110, amp = 0.30f)
        }
    }

    private fun makeTone(durationMs: Int, f0: Float, f1: Float, amp: Float): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val freq = f0 + (f1 - f0) * t
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val env = (1f - t) * (if (i < 60) i / 60f else 1f)
            out[i] = (sin(phase) * env * amp * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun makeNoiseBurst(durationMs: Int, amp: Float, startFreq: Float, endFreq: Float): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val freq = startFreq + (endFreq - startFreq) * t
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val env = (1f - t) * (1f - t)
            val noise = Random.nextFloat() * 2f - 1f
            val mixed = noise * 0.65f + sin(phase).toFloat() * 0.35f
            out[i] = (mixed * env * amp * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun makeArpeggio(freqs: List<Float>, stepMs: Int, amp: Float): ShortArray {
        val parts = freqs.map { makeTone(stepMs, it, it * 1.03f, amp) }
        val total = parts.sumOf { it.size }
        val out = ShortArray(total)
        var offset = 0
        parts.forEach { p ->
            System.arraycopy(p, 0, out, offset, p.size)
            offset += p.size
        }
        return out
    }

    fun release() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        ttsReady = false
    }
}
