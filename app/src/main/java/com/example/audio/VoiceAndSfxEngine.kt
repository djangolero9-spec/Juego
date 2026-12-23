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
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private const val TAG = "VoiceAndSfxEngine"
private const val SAMPLE_RATE = 16000

enum class SfxType {
    GUNSHOT, PISTOL, RIFLE, SHOTGUN, SMG_BURST, MELEE_SWING, MELEE_HIT,
    HIT, CRIT, SKILL, HEAL, ANTIBIOTIC, IODINE, PET_FOOD, PET_BARK,
    ALARM, EXPLOSION, REPAIR, LEVEL_UP, VICTORY, GAME_OVER, CLICK,
    TYPEWRITER, ZOMBIE_GROAN, ZOMBIE_KILL, BITE, WOUND, RADIATION_GEIGER,
    CARD_FLIP, DAWN, LOOT, GOOD_EVENT, RADIO_STATIC, KIDNAP_SIREN
}

class VoiceAndSfxEngine(context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var ambientJob: Job? = null

    @Volatile
    var soundEnabled: Boolean = true

    @Volatile
    var musicEnabled: Boolean = true
        set(value) {
            field = value
            if (value) startAmbient() else stopAmbient()
        }

    // Disabled by default so the app doesn't awkwardly read titles aloud
    @Volatile
    var voiceEnabled: Boolean = false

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
        startAmbient()
    }

    fun startAmbient() {
        if (!musicEnabled || ambientJob?.isActive == true) return
        ambientJob = scope.launch {
            while (isActive && musicEnabled) {
                runCatching {
                    val samples = synthesizeAmbientBar()
                    val track = AudioTrack.Builder()
                        .setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_GAME)
                                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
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
                    delay(samples.size * 1000L / SAMPLE_RATE)
                    track.release()
                }
                delay(1800L)
            }
        }
    }

    fun stopAmbient() {
        ambientJob?.cancel()
        ambientJob = null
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

    fun playWeaponSfx(weaponCategory: String, isMelee: Boolean) {
        val sfx = when {
            isMelee -> SfxType.MELEE_HIT
            weaponCategory.contains("Escopeta", ignoreCase = true) -> SfxType.SHOTGUN
            weaponCategory.contains("Autom", ignoreCase = true) || weaponCategory.contains("Asalto", ignoreCase = true) -> SfxType.SMG_BURST
            weaponCategory.contains("Precis", ignoreCase = true) -> SfxType.RIFLE
            weaponCategory.contains("Pesada", ignoreCase = true) -> SfxType.EXPLOSION
            else -> SfxType.PISTOL
        }
        playSfx(sfx)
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
                delay(durationMs)
                track.release()
            }
        }
    }

    private fun synthesize(type: SfxType): ShortArray {
        return when (type) {
            SfxType.GUNSHOT, SfxType.PISTOL -> makeNoiseBurst(durationMs = 95, amp = 0.42f, startFreq = 420f, endFreq = 85f)
            SfxType.RIFLE -> concat(
                makeNoiseBurst(durationMs = 55, amp = 0.48f, startFreq = 680f, endFreq = 180f),
                makeNoiseBurst(durationMs = 130, amp = 0.34f, startFreq = 220f, endFreq = 58f)
            )
            SfxType.SHOTGUN -> concat(
                makeNoiseBurst(durationMs = 185, amp = 0.52f, startFreq = 240f, endFreq = 48f),
                makeNoiseBurst(durationMs = 90, amp = 0.22f, startFreq = 110f, endFreq = 40f)
            )
            SfxType.SMG_BURST -> concat(
                makeNoiseBurst(durationMs = 60, amp = 0.38f, startFreq = 500f, endFreq = 110f),
                silence(30),
                makeNoiseBurst(durationMs = 60, amp = 0.38f, startFreq = 520f, endFreq = 115f),
                silence(30),
                makeNoiseBurst(durationMs = 70, amp = 0.42f, startFreq = 480f, endFreq = 95f)
            )
            SfxType.MELEE_SWING -> makeNoiseBurst(durationMs = 90, amp = 0.18f, startFreq = 640f, endFreq = 240f)
            SfxType.MELEE_HIT -> concat(
                makeTone(durationMs = 45, f0 = 210f, f1 = 68f, amp = 0.42f),
                makeNoiseBurst(durationMs = 65, amp = 0.32f, startFreq = 300f, endFreq = 90f)
            )
            SfxType.HIT -> makeTone(durationMs = 65, f0 = 180f, f1 = 70f, amp = 0.30f)
            SfxType.CRIT -> makeArpeggio(listOf(620f, 880f, 1175f), stepMs = 42, amp = 0.32f)
            SfxType.SKILL -> makeArpeggio(listOf(330f, 495f, 660f, 990f), stepMs = 60, amp = 0.28f)
            SfxType.HEAL -> makeArpeggio(listOf(392f, 523f, 659f), stepMs = 68, amp = 0.24f)
            SfxType.ANTIBIOTIC -> makeArpeggio(listOf(494f, 622f, 784f), stepMs = 62, amp = 0.24f)
            SfxType.IODINE -> makeArpeggio(listOf(349f, 523f, 698f), stepMs = 58, amp = 0.22f)
            SfxType.PET_FOOD -> makeArpeggio(listOf(523f, 659f), stepMs = 55, amp = 0.20f)
            SfxType.PET_BARK -> concat(
                makeNoiseBurst(durationMs = 70, amp = 0.28f, startFreq = 460f, endFreq = 290f),
                silence(40),
                makeNoiseBurst(durationMs = 65, amp = 0.24f, startFreq = 500f, endFreq = 320f)
            )
            SfxType.ALARM -> makeArpeggio(listOf(580f, 360f, 580f, 360f), stepMs = 95, amp = 0.32f)
            SfxType.EXPLOSION -> concat(
                makeNoiseBurst(durationMs = 240, amp = 0.56f, startFreq = 160f, endFreq = 36f),
                makeNoiseBurst(durationMs = 220, amp = 0.28f, startFreq = 90f, endFreq = 28f)
            )
            SfxType.REPAIR -> concat(
                makeNoiseBurst(durationMs = 75, amp = 0.28f, startFreq = 520f, endFreq = 260f),
                silence(35),
                makeTone(durationMs = 85, f0 = 320f, f1 = 440f, amp = 0.22f)
            )
            SfxType.LEVEL_UP -> makeArpeggio(listOf(440f, 554f, 659f, 880f, 1108f), stepMs = 65, amp = 0.28f)
            SfxType.VICTORY -> makeArpeggio(listOf(392f, 523f, 659f, 784f, 1046f), stepMs = 85, amp = 0.30f)
            SfxType.GAME_OVER -> makeArpeggio(listOf(320f, 246f, 185f, 123f), stepMs = 155, amp = 0.34f)
            SfxType.CLICK -> makeTone(durationMs = 32, f0 = 840f, f1 = 560f, amp = 0.16f)
            SfxType.TYPEWRITER -> makeTone(durationMs = 15, f0 = 1040f, f1 = 820f, amp = 0.06f)
            SfxType.ZOMBIE_GROAN -> concat(
                makeNoiseBurst(durationMs = 180, amp = 0.36f, startFreq = 135f, endFreq = 72f),
                makeNoiseBurst(durationMs = 150, amp = 0.26f, startFreq = 98f, endFreq = 52f)
            )
            SfxType.ZOMBIE_KILL -> concat(
                makeNoiseBurst(durationMs = 90, amp = 0.40f, startFreq = 220f, endFreq = 65f),
                makeTone(durationMs = 95, f0 = 520f, f1 = 220f, amp = 0.20f)
            )
            SfxType.BITE -> concat(
                makeNoiseBurst(durationMs = 80, amp = 0.44f, startFreq = 780f, endFreq = 150f),
                makeTone(durationMs = 110, f0 = 260f, f1 = 92f, amp = 0.34f)
            )
            SfxType.WOUND -> makeNoiseBurst(durationMs = 145, amp = 0.40f, startFreq = 440f, endFreq = 98f)
            SfxType.RADIATION_GEIGER -> concat(
                makeTone(durationMs = 12, f0 = 2400f, f1 = 1800f, amp = 0.22f),
                silence(28),
                makeTone(durationMs = 10, f0 = 2600f, f1 = 1900f, amp = 0.20f),
                silence(45),
                makeTone(durationMs = 14, f0 = 2200f, f1 = 1500f, amp = 0.24f)
            )
            SfxType.CARD_FLIP -> makeNoiseBurst(durationMs = 70, amp = 0.20f, startFreq = 1200f, endFreq = 420f)
            SfxType.DAWN -> makeArpeggio(listOf(293f, 369f, 440f, 587f), stepMs = 110, amp = 0.24f)
            SfxType.LOOT -> makeArpeggio(listOf(523f, 659f, 784f, 1046f), stepMs = 52, amp = 0.24f)
            SfxType.GOOD_EVENT -> makeArpeggio(listOf(440f, 587f, 740f), stepMs = 65, amp = 0.24f)
            SfxType.RADIO_STATIC -> makeNoiseBurst(durationMs = 160, amp = 0.16f, startFreq = 1800f, endFreq = 650f)
            SfxType.KIDNAP_SIREN -> makeArpeggio(listOf(660f, 440f, 660f, 440f), stepMs = 110, amp = 0.32f)
        }
    }

    private fun synthesizeAmbientBar(): ShortArray {
        val count = (SAMPLE_RATE * 2400) / 1000
        val out = ShortArray(count)
        var p1 = 0.0
        var p2 = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val env = sin(t * PI).toFloat()
            p1 += 2.0 * PI * 55.0 / SAMPLE_RATE
            p2 += 2.0 * PI * 82.4 / SAMPLE_RATE
            val wave = (sin(p1) * 0.55 + sin(p2) * 0.45).toFloat()
            out[i] = (wave * env * 0.045f * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun silence(durationMs: Int): ShortArray = ShortArray((SAMPLE_RATE * durationMs) / 1000)

    private fun concat(vararg chunks: ShortArray): ShortArray {
        val total = chunks.sumOf { it.size }
        val out = ShortArray(total)
        var pos = 0
        chunks.forEach {
            System.arraycopy(it, 0, out, pos, it.size)
            pos += it.size
        }
        return out
    }

    private fun makeTone(durationMs: Int, f0: Float, f1: Float, amp: Float): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val freq = f0 + (f1 - f0) * t
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val env = (1f - t) * (if (i < 48) i / 48f else 1f)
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
        val parts = freqs.map { makeTone(stepMs, it, it * 1.02f, amp) }
        return concat(*parts.toTypedArray())
    }

    fun release() {
        stopAmbient()
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        ttsReady = false
    }
}
