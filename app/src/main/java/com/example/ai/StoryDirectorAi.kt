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
            "title" to com.google.firebase.ai.type.Schema.string(description = "Título evocador en español, máx 6 palabras"),
            "speaker" to com.google.firebase.ai.type.Schema.string(description = "Quién transmite o protagoniza"),
            "story" to com.google.firebase.ai.type.Schema.string(description = "4 a 6 frases intensas y atmosféricas de supervivencia en búnker fijo 1986 en español, con detalles sensoriales (radio, frío, olor a óxido, pasos tras la puerta) y tensión entre los sobrevivientes"),
            "weather" to com.google.firebase.ai.type.Schema.enumeration(
                values = listOf("DESPEJADO", "LLUVIA_ACIDA", "NIEBLA_DENSA", "APAGON", "TORMENTA_RAD")
            ),
            "choices" to com.google.firebase.ai.type.Schema.array(
                items = com.google.firebase.ai.type.Schema.obj(
                    properties = mapOf(
                        "label" to com.google.firebase.ai.type.Schema.string(description = "Acción clara y breve"),
                        "result" to com.google.firebase.ai.type.Schema.string(description = "2 a 3 frases descriptivas con la consecuencia dramática y cómo afecta al grupo"),
                        "food" to com.google.firebase.ai.type.Schema.integer(description = "-2 a 4"),
                        "water" to com.google.firebase.ai.type.Schema.integer(description = "-2 a 4"),
                        "energy" to com.google.firebase.ai.type.Schema.integer(description = "-5 a 8"),
                        "scrap" to com.google.firebase.ai.type.Schema.integer(description = "-8 a 22"),
                        "ammo" to com.google.firebase.ai.type.Schema.integer(description = "-6 a 14"),
                        "med" to com.google.firebase.ai.type.Schema.integer(description = "-1 a 2"),
                        "antibiotic" to com.google.firebase.ai.type.Schema.integer(description = "-1 a 1"),
                        "calm" to com.google.firebase.ai.type.Schema.integer(description = "-1 a 2"),
                        "barricade" to com.google.firebase.ai.type.Schema.integer(description = "-20 a 30"),
                        "noise" to com.google.firebase.ai.type.Schema.integer(description = "-8 a 18"),
                        "hp" to com.google.firebase.ai.type.Schema.integer(description = "-18 a 12"),
                        "stress" to com.google.firebase.ai.type.Schema.integer(description = "-15 a 20"),
                        "requestItem" to com.google.firebase.ai.type.Schema.enumeration(
                            values = listOf("NINGUNO", "COMIDA", "AGUA", "BOTIQUIN", "ANTIBIOTICO", "CALMANTE", "MUNICION")
                        )
                    )
                ),
                description = "Exactamente 3 decisiones contrastadas"
            )
        )
    )

    private val model: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = eventSchema
                maxOutputTokens = 1536
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            systemInstruction = content {
                text(
                    "Eres el narrador de Frecuencia Cero, una crónica interactiva de supervivencia en un refugio fijo de 1986 en español (8 sobrevivientes, 50 noches). " +
                        "Escribe escenas envolventes, largas, tensas y humanas, estilo novela ochentera de terror y radio analógica, con consecuencias reales sobre recursos y compañeros. Sin markdown ni menciones a IA."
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
        val mates = run.livingSurvivors().filter { it.id != actor.id }.take(3).joinToString(", ") { "${it.name}(${it.roleId.shortCode})" }
        val prompt = """
            Noche ${run.nightNumber}/50 | ${GameCatalog.chapterTitle(run.nightNumber)}
            Protagonista: ${actor.name} (${actor.roleId.displayName}, HP:${actor.hp}/${actor.maxHp}, Estrés:${actor.stress}, Hambre:${actor.hunger}, Sed:${actor.thirst}, Med:${actor.medicalStatus.label}).
            Compañeros cerca: ${mates.ifBlank { "ninguno" }}.
            Refugio fijo ($alive/8 vivos): Comida:${run.food}, Agua:${run.water}, Energía:${run.energy}, Munición:${run.ammo}, Chatarra:${run.sharedScrap}, Botiquines:${run.medkits}, Antibióticos:${run.antibiotics}, Calmantes:${run.calmingItems}, Barricada:${run.barricadeHp}/${run.barricadeMaxHp}.
            Narra un suceso rico y tenso (4-6 frases) dentro del refugio fijo con 3 decisiones muy distintas; usa requestItem='NINGUNO' cuando no requiera pedir ayuda, o el recurso exacto en al menos una opción para pedir apoyo a compañeros.
        """.trimIndent()

        return try {
            val rawJson = withTimeout(REQUEST_TIMEOUT_MS) {
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        sb.append(delta)
                        onStreamText?.invoke("Sintonizando FM-86... (${sb.length} bytes)")
                    }
                }
                sb.toString()
            }
            if (rawJson.isBlank()) {
                return Result.failure(IllegalStateException("La transmisión de radio llegó en silencio."))
            }
            Result.success(parseEvent(rawJson, run.nightNumber, actor))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Turn event AI timed out", e)
            Result.failure(IllegalStateException("La frecuencia FM-86 tardó demasiado. Reintenta."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Turn event AI failed", e)
            val raw = e.localizedMessage.orEmpty()
            val friendly = when {
                raw.contains("app check", ignoreCase = true) || raw.contains("attestation", ignoreCase = true) ->
                    "El APK de depuración no tiene el token de App Check registrado en Firebase. Pulsa 'Ir directo a Acción →' para seguir jugando o prueba las transmisiones desde la vista previa de AI Studio."
                raw.contains("network", ignoreCase = true) || raw.contains("unable to resolve host", ignoreCase = true) ->
                    "Sin conexión a internet para sintonizar FM-86. Puedes continuar con 'Ir directo a Acción →'."
                else -> raw.ifBlank { "No se pudo recibir la transmisión de hoy. Reintenta." }
            }
            Result.failure(IllegalStateException(friendly, e))
        }
    }

    private fun parseEvent(rawJson: String, nightNumber: Int, actor: SurvivorState): DayEventState {
        val obj = JSONObject(rawJson)
        val arr = obj.getJSONArray("choices")
        val choices = (0 until arr.length()).map { i ->
            val c = arr.getJSONObject(i)
            val rawReq = c.optString("requestItem", "NINGUNO").trim().uppercase()
            val mappedReq = if (rawReq == "NINGUNO" || rawReq.isBlank()) "" else rawReq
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
                requestHelpItem = mappedReq
            )
        }
        return DayEventState(
            id = "ev_${UUID.randomUUID().toString().take(8)}",
            nightNumber = nightNumber,
            actorId = actor.id,
            actorName = actor.name,
            title = obj.getString("title").uppercase(),
            speakerName = obj.optString("speaker", "FM-86"),
            story = obj.getString("story"),
            weatherHint = obj.optString("weather", "DESPEJADO"),
            choices = choices
        )
    }
}
