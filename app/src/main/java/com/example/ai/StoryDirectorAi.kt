package com.example.ai

import android.util.Log
import com.example.data.DayChoiceState
import com.example.data.DayEventState
import com.example.data.GameCatalog
import com.example.data.RunSnapshot
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

private const val TAG = "StoryDirectorAi"
private const val REQUEST_TIMEOUT_MS = 25_000L

/**
 * Ultra-low-token narrative generator powered exclusively by gemini-3.5-flash-lite
 * with ThinkingLevel.MINIMAL and concise prompts for daily events across 50+ nights.
 */
class StoryDirectorAi {

    private val eventSchema = com.google.firebase.ai.type.Schema.obj(
        properties = mapOf(
            "title" to com.google.firebase.ai.type.Schema.string(description = "Título corto en español, máx 6 palabras"),
            "speaker" to com.google.firebase.ai.type.Schema.string(description = "Quién habla o transmite"),
            "story" to com.google.firebase.ai.type.Schema.string(description = "2-3 frases intensas estilo zombie retropunk 80s en español"),
            "weather" to com.google.firebase.ai.type.Schema.enumeration(
                values = listOf("DESPEJADO", "LLUVIA_ACIDA", "NIEBLA_DENSA", "APAGON", "TORMENTA_RAD")
            ),
            "choices" to com.google.firebase.ai.type.Schema.array(
                items = com.google.firebase.ai.type.Schema.obj(
                    properties = mapOf(
                        "label" to com.google.firebase.ai.type.Schema.string(description = "Acción breve"),
                        "result" to com.google.firebase.ai.type.Schema.string(description = "1 frase de consecuencia"),
                        "food" to com.google.firebase.ai.type.Schema.integer(description = "-3 a 5"),
                        "water" to com.google.firebase.ai.type.Schema.integer(description = "-3 a 5"),
                        "scrap" to com.google.firebase.ai.type.Schema.integer(description = "-10 a 25"),
                        "ammo" to com.google.firebase.ai.type.Schema.integer(description = "-8 a 18"),
                        "med" to com.google.firebase.ai.type.Schema.integer(description = "-1 a 2"),
                        "barricade" to com.google.firebase.ai.type.Schema.integer(description = "-25 a 35"),
                        "noise" to com.google.firebase.ai.type.Schema.integer(description = "-10 a 20"),
                        "hp" to com.google.firebase.ai.type.Schema.integer(description = "-20 a 15")
                    )
                ),
                description = "Exactamente 3 decisiones"
            )
        )
    )

    private val model: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = eventSchema
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            systemInstruction = content {
                text(
                    "Narrador conciso de supervivencia zombie retropunk 80s en español (50 noches hasta Paciente Cero). " +
                        "Tono serio con humor negro breve. Sin markdown, respuestas cortas."
                )
            }
        )
    }

    suspend fun generateDayEvent(
        run: RunSnapshot,
        onStreamText: ((String) -> Unit)? = null
    ): Result<DayEventState> {
        val crew = run.fighters.joinToString(",") { "${it.name}(${it.roleId.shortCode},HP:${it.hp}/${it.maxHp})" }
        val chapter = GameCatalog.chapterTitle(run.nightNumber)
        val loreHint = GameCatalog.storySnippetForNight(run.nightNumber).take(110)
        // Compact prompt to minimize input tokens on free tier.
        val prompt = """
            Noche ${run.nightNumber}/50 | $chapter
            Refugio: Comida ${run.food}, Agua ${run.water}, Mun ${run.ammo}, Chat ${run.sharedScrap}, Barr ${run.barricadeHp}/${run.barricadeMaxHp}, Ruido ${run.noiseLevel}.
            Grupo: $crew.
            Pista: $loreHint
            Crea evento diario único con 3 opciones.
        """.trimIndent()

        return try {
            val rawJson = withTimeout(REQUEST_TIMEOUT_MS) {
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        sb.append(delta)
                        onStreamText?.invoke("Sintonizando historia... (${sb.length}b)")
                    }
                }
                sb.toString()
            }
            if (rawJson.isBlank()) {
                return Result.failure(IllegalStateException("La señal IA volvió vacía."))
            }
            Result.success(parseEvent(rawJson, run.nightNumber))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Flash-Lite event request timed out", e)
            Result.failure(IllegalStateException("Tiempo agotado contactando Gemini Flash-Lite."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Flash-Lite event generation failed", e)
            Result.failure(e)
        }
    }

    private fun parseEvent(rawJson: String, nightNumber: Int): DayEventState {
        val obj = JSONObject(rawJson)
        val arr = obj.getJSONArray("choices")
        val choices = (0 until arr.length()).map { i ->
            val c = arr.getJSONObject(i)
            DayChoiceState(
                id = "dc_${UUID.randomUUID().toString().take(8)}",
                label = c.getString("label"),
                resultText = c.getString("result"),
                foodDelta = c.optInt("food", 0),
                waterDelta = c.optInt("water", 0),
                scrapDelta = c.optInt("scrap", 0),
                ammoDelta = c.optInt("ammo", 0),
                medDelta = c.optInt("med", 0),
                barricadeDelta = c.optInt("barricade", 0),
                noiseDelta = c.optInt("noise", 0),
                hpDelta = c.optInt("hp", 0),
                xpDelta = 24 + nightNumber * 2
            )
        }
        return DayEventState(
            id = "ev_${UUID.randomUUID().toString().take(8)}",
            nightNumber = nightNumber,
            title = obj.getString("title").uppercase(),
            speakerName = obj.optString("speaker", "Walkie-Talkie 86"),
            story = obj.getString("story"),
            weatherHint = obj.optString("weather", "DESPEJADO"),
            choices = choices
        )
    }
}
