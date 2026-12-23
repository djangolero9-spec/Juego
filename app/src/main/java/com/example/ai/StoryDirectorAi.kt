package com.example.ai

import android.util.Log
import com.example.data.DayChoiceState
import com.example.data.DayEventState
import com.example.data.GameCatalog
import com.example.data.RunSnapshot
import com.example.data.SurvivorState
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
 * Ultra-low-token turn event & request generator powered exclusively by
 * gemini-3.5-flash-lite with ThinkingLevel.MINIMAL.
 */
class StoryDirectorAi {

    private val eventSchema = com.google.firebase.ai.type.Schema.obj(
        properties = mapOf(
            "title" to com.google.firebase.ai.type.Schema.string(description = "Título corto en español, máx 6 palabras"),
            "speaker" to com.google.firebase.ai.type.Schema.string(description = "Quién habla"),
            "story" to com.google.firebase.ai.type.Schema.string(description = "2-3 frases estilo consola zombie 1986 en español"),
            "weather" to com.google.firebase.ai.type.Schema.enumeration(
                values = listOf("DESPEJADO", "LLUVIA_ACIDA", "NIEBLA_DENSA", "APAGON", "TORMENTA_RAD")
            ),
            "choices" to com.google.firebase.ai.type.Schema.array(
                items = com.google.firebase.ai.type.Schema.obj(
                    properties = mapOf(
                        "label" to com.google.firebase.ai.type.Schema.string(description = "Acción breve"),
                        "result" to com.google.firebase.ai.type.Schema.string(description = "1 frase de consecuencia"),
                        "food" to com.google.firebase.ai.type.Schema.integer(description = "-2 a 4"),
                        "water" to com.google.firebase.ai.type.Schema.integer(description = "-2 a 4"),
                        "energy" to com.google.firebase.ai.type.Schema.integer(description = "-4 a 8"),
                        "scrap" to com.google.firebase.ai.type.Schema.integer(description = "-8 a 20"),
                        "ammo" to com.google.firebase.ai.type.Schema.integer(description = "-6 a 14"),
                        "med" to com.google.firebase.ai.type.Schema.integer(description = "-1 a 2"),
                        "antibiotic" to com.google.firebase.ai.type.Schema.integer(description = "-1 a 1"),
                        "calm" to com.google.firebase.ai.type.Schema.integer(description = "-1 a 2"),
                        "barricade" to com.google.firebase.ai.type.Schema.integer(description = "-20 a 30"),
                        "noise" to com.google.firebase.ai.type.Schema.integer(description = "-8 a 18"),
                        "hp" to com.google.firebase.ai.type.Schema.integer(description = "-18 a 12"),
                        "stress" to com.google.firebase.ai.type.Schema.integer(description = "-15 a 20"),
                        "requestItem" to com.google.firebase.ai.type.Schema.enumeration(
                            values = listOf("", "COMIDA", "AGUA", "BOTIQUIN", "ANTIBIOTICO", "CALMANTE", "MUNICION")
                        )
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
                    "Narrador conciso de consola zombie en refugio fijo 1986 en español (8 sobrevivientes, 50 noches). " +
                        "Usa tono tenso, directo y con consecuencias hacia otros compañeros. Sin markdown."
                )
            }
        )
    }

    suspend fun generateTurnEvent(
        run: RunSnapshot,
        actor: SurvivorState,
        onStreamText: ((String) -> Unit)? = null
    ): Result<DayEventState> {
        val alive = run.livingSurvivors().size
        val prompt = """
            Noche ${run.nightNumber}/50 | ${GameCatalog.chapterTitle(run.nightNumber)}
            Turno: ${actor.name}(${actor.roleId.shortCode},HP:${actor.hp}/${actor.maxHp},Estres:${actor.stress},Med:${actor.medicalStatus.label}).
            Bunker($alive/8 vivos): Com:${run.food},Ag:${run.water},En:${run.energy},Mun:${run.ammo},Ch:${run.sharedScrap},Bot:${run.medkits},Ant:${run.antibiotics},Calm:${run.calmingItems},Barr:${run.barricadeHp}/${run.barricadeMaxHp}.
            Crea un evento de turno en búnker fijo con 3 opciones; al menos una puede usar requestItem para pedir ayuda a compañeros.
        """.trimIndent()

        return try {
            val rawJson = withTimeout(REQUEST_TIMEOUT_MS) {
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        sb.append(delta)
                        onStreamText?.invoke("Sintonizando consola IA... (${sb.length}b)")
                    }
                }
                sb.toString()
            }
            if (rawJson.isBlank()) {
                return Result.failure(IllegalStateException("La señal IA volvió vacía."))
            }
            Result.success(parseEvent(rawJson, run.nightNumber, actor))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Turn event AI timed out", e)
            Result.failure(IllegalStateException("Tiempo agotado contactando Gemini Flash-Lite."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Turn event AI failed", e)
            Result.failure(e)
        }
    }

    private fun parseEvent(rawJson: String, nightNumber: Int, actor: SurvivorState): DayEventState {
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
                energyDelta = c.optInt("energy", 0),
                scrapDelta = c.optInt("scrap", 0),
                ammoDelta = c.optInt("ammo", 0),
                medDelta = c.optInt("med", 0),
                antibioticDelta = c.optInt("antibiotic", 0),
                calmDelta = c.optInt("calm", 0),
                barricadeDelta = c.optInt("barricade", 0),
                noiseDelta = c.optInt("noise", 0),
                hpDelta = c.optInt("hp", 0),
                stressDelta = c.optInt("stress", 0),
                requestHelpItem = c.optString("requestItem", "")
            )
        }
        return DayEventState(
            id = "ev_${UUID.randomUUID().toString().take(8)}",
            nightNumber = nightNumber,
            actorId = actor.id,
            actorName = actor.name,
            title = obj.getString("title").uppercase(),
            speakerName = obj.optString("speaker", "Radio 86"),
            story = obj.getString("story"),
            weatherHint = obj.optString("weather", "DESPEJADO"),
            choices = choices
        )
    }
}
