package com.example.data

import java.util.UUID
import kotlin.random.Random

data class GeneratedLocalEvent(
    val event: DayEventState,
    val coreKey: String
)

/**
 * 100% offline combinatorial event generator (zero tokens, zero App Check errors, instant response).
 * Combines 60 thematic story cores with the survivor's real health, stress/mood, medical condition,
 * hunger/thirst, dominant stat, role, pet, living companion, and weather — yielding 500,000+ unique
 * coherent Spanish situations while preventing repeats across dozens of consecutive turns.
 */
object LocalEventDeck {

    private enum class ConditionBand(val label: String) {
        CRITICO("Crítico"),
        INFECTADO("Infectado"),
        HERIDO("Herido"),
        HAMBRE_SED("Escasez"),
        COLAPSO("Al límite"),
        TENSO("Tenso"),
        SERENO("Sereno")
    }

    private val openingsByBand: Map<ConditionBand, List<String>> = mapOf(
        ConditionBand.CRITICO to listOf(
            "Apenas logras sostenerte contra la pared fría; cada respiración te cuesta un esfuerzo enorme.",
            "La vista se te nubla por segundos mientras apoyas la mano sobre el concreto húmedo.",
            "Sientes el cuerpo pesado como plomo y el pulso golpeando en las sienes sin descanso.",
            "Te sientas un instante en el suelo metálico para no perder el equilibrio delante del resto."
        ),
        ConditionBand.INFECTADO to listOf(
            "La fiebre te recorre los hombros en oleadas y el sudor frío empapa tu cuello.",
            "Un escalofrío constante te sacude los brazos mientras intentas ocultar la tos seca.",
            "Cada luz parece demasiado brillante para tus ojos ardientes y la sed no da tregua.",
            "Sientes cómo la infección reclama fuerzas hora tras hora dentro del refugio."
        ),
        ConditionBand.HERIDO to listOf(
            "La herida tira bajo la ropa cada vez que giras el torso, recordándote el peligro de afuera.",
            "Una punzada seca te frena al caminar por el pasillo, pero aún mantienes el paso firme.",
            "Te ajustas el vendaje gastado tratando de no dejar marcas frente a tus compañeros.",
            "El dolor sordo no te impide seguir atento, aunque te obliga a medir cada movimiento."
        ),
        ConditionBand.HAMBRE_SED to listOf(
            "El estómago ruge en medio del silencio y la garganta seca hace difícil hasta susurrar.",
            "Notas la boca amarga y las manos algo lentas por la falta de raciones recientes.",
            "Cualquier olor a comida o humedad te despierta un instinto inmediato de supervivencia.",
            "El cuerpo reclama agua y calorías mientras intentas mantener la concentración en el turno."
        ),
        ConditionBand.COLAPSO to listOf(
            "Los nervios están a punto de estallar: cada crujido de metal parece anunciar el final.",
            "Llevas horas sin soltar la respiración y el encierro se siente cada minuto más estrecho.",
            "Las sombras bailan más de lo normal; sabes que si no bajas el estrés cometerás un error.",
            "Tu mente repite una y otra vez el último golpe en la puerta como un disco rayado."
        ),
        ConditionBand.TENSO to listOf(
            "Caminas con los hombros rígidos y el oído pendiente de cualquier ruido en el exterior.",
            "La presión del día te mantiene alerta, midiendo salidas y contando balas de memoria.",
            "Duermes con un ojo abierto; el cansancio se nota en tu mirada pero aún conservas control.",
            "Un cosquilleo de alarma no te suelta mientras recorres las salas del refugio fijo."
        ),
        ConditionBand.SERENO to listOf(
            "Mantienes la cabeza fría y la respiración pausada; hoy notas detalles que otros pasan por alto.",
            "A pesar del desastre exterior, tu pulso sigue estable y transmites calma al equipo.",
            "Despejas la mente revisando tu equipo con orden antes de encarar una nueva jornada.",
            "Con lucidez poco común en estos días, te adelantas a revisar los rincones del búnker."
        )
    )

    private val roleInsights: Map<RoleId, List<String>> = mapOf(
        RoleId.MEDICO to listOf(
            "Tu ojo clínico analiza el estado real del grupo al instante.",
            "Como médico sabes que cada hora de prevención vale diez botiquines."
        ),
        RoleId.FRANCOTIRADOR to listOf(
            "Tu costumbre de observar ángulos y distancias revela detalles ocultos.",
            "Con la paciencia de un tirador estudias el entorno antes de mover un dedo."
        ),
        RoleId.MECANICO to listOf(
            "Notas enseguida vibraciones, tornillos flojos y piezas aún aprovechables.",
            "Tus manos llenas de grasa saben cómo estirar un repuesto diez noches más."
        ),
        RoleId.BOMBERO to listOf(
            "Evalúas rutas de salida, vigas de carga y riesgos de humo casi por reflejo.",
            "Tu instinto protector te empuja a asegurar el búnker antes de pensar en ti."
        ),
        RoleId.POLICIA to listOf(
            "Aplicas protocolo y disciplina para evitar que la tensión rompa al equipo.",
            "Cuentas munición y salidas mientras mantienes la mirada firme sobre el perímetro."
        ),
        RoleId.EXPLORADOR to listOf(
            "Reconoces rastros mínimos, olores nuevos y posibles atajos de escape.",
            "Tu intuición callejera detecta oportunidades donde otros solo ven chatarra."
        ),
        RoleId.COCINERO to listOf(
            "Sabes que un buen bocado y un gesto cálido salvan tanto como un fusil.",
            "Calculas cuánto rinde cada lata sin descuidar el ánimo de los sobrevivientes."
        ),
        RoleId.RADIO to listOf(
            "Tu oído entrenado distingue estática natural de señales provocadas.",
            "Entre el zumbido analógico percibes patrones que nadie más notó."
        ),
        RoleId.ATLETA to listOf(
            "Tus reflejos rápidos te permiten reaccionar antes que el resto del refugio.",
            "Conservas zancada y aire para moverte ágilmente por los pasillos estrechos."
        ),
        RoleId.SAQUEADOR to listOf(
            "Calculas el valor real de cada objeto oxidado antes de que otros lo descarten.",
            "Donde todos ven escombros, tú ves ventaja para sobrevivir otra semana."
        )
    )

    private val weatherClosings: Map<WeatherType, List<String>> = mapOf(
        WeatherType.DESPEJADO to listOf(
            "Fuera, la noche despejada promete una visibilidad fría y engañosa.",
            "El silencio de la calle vacía resulta casi más inquietante que un grito.",
            "Por la rendija entra una brisa helada sin lluvia, pero cargada de olor a ceniza.",
            "La luna pálida recorta sombras largas justo más allá de la barricada."
        ),
        WeatherType.LLUVIA_ACIDA to listOf(
            "Afuera la lluvia ácida chisporrotea sobre las chapas con un rumor implacable.",
            "El agua amarga se escurre por los canalones recordando que salir tiene un precio.",
            "Cada gota pesada sobre el acero oculta los pasos que podrían acercarse.",
            "Un olor metálico a lluvia corrosiva se cuela bajo la puerta sellada."
        ),
        WeatherType.NIEBLA_DENSA to listOf(
            "La niebla densa borra la esquina entera y deja el refugio suspendido en blanco.",
            "No se ve a tres metros de distancia; cualquier silueta aparecerá de golpe.",
            "La humedad pegajosa apaga los sonidos lejanos y multiplica la incertidumbre.",
            "Por la mirilla solo flotan volutas grises moviéndose lentamente."
        ),
        WeatherType.APAGON to listOf(
            "El apagón total envuelve la ciudad en una oscuridad cerrada que pesa sobre los hombros.",
            "Ni una sola luz responde en el exterior; todo se decide por oído y nervio.",
            "Las sombras interiores crecen cada vez que el generador baja de revoluciones.",
            "En plena penumbra, hasta el clic de un cerrojo parece resonar por toda la cuadra."
        ),
        WeatherType.TORMENTA_RAD to listOf(
            "La tormenta radiactiva hace vibrar la antena y enciende chispas en la estática.",
            "El cielo afuera se tiñe de un ámbar enfermizo que nadie se atreve a mirar mucho.",
            "El contador de estática crepita con fuerza recordando la hostilidad del aire.",
            "Ráfagas cálidas y polvo brillante golpean el tragaluz sin descanso."
        )
    )

    private val dominantStatLines: Map<StatKey, String> = mapOf(
        StatKey.VID to "Tu resistencia física aguanta la carga mejor de lo esperado.",
        StatKey.ATQ to "Tu potencia de combate te da margen para actuar con decisión.",
        StatKey.DEF to "Tu firmeza y postura te permiten absorber presión sin ceder.",
        StatKey.PRE to "Tu precisión milimétrica reduce el riesgo de fallar en el peor momento.",
        StatKey.VEL to "Tu rapidez te permite reaccionar un segundo antes que el peligro.",
        StatKey.SUE to "Un extraño presentimiento te indica que hoy la suerte puede sonreírte."
    )

    private fun resolveConditionBand(actor: SurvivorState): ConditionBand {
        val hpRatio = if (actor.maxHp > 0) actor.hp.toFloat() / actor.maxHp else 1f
        return when {
            hpRatio < 0.35f -> ConditionBand.CRITICO
            actor.medicalStatus == MedicalStatus.INFECCION || actor.medicalStatus == MedicalStatus.ENFERMO -> ConditionBand.INFECTADO
            actor.medicalStatus == MedicalStatus.HERIDO -> ConditionBand.HERIDO
            actor.hunger < 38 || actor.thirst < 38 -> ConditionBand.HAMBRE_SED
            actor.stress >= 70 -> ConditionBand.COLAPSO
            actor.stress >= 40 -> ConditionBand.TENSO
            else -> ConditionBand.SERENO
        }
    }

    private fun resolveDominantStat(actor: SurvivorState): StatKey {
        val scores = mapOf(
            StatKey.VID to actor.maxHp / 25,
            StatKey.ATQ to actor.attack / 4,
            StatKey.DEF to actor.defense / 2,
            StatKey.PRE to actor.critChance / 4,
            StatKey.VEL to actor.noiseReduce + actor.roleId.baseVel,
            StatKey.SUE to actor.petBonusLoot / 3 + actor.roleId.baseSue
        )
        return scores.maxByOrNull { it.value }?.key ?: StatKey.VID
    }

    fun buildConditionTag(actor: SurvivorState): String {
        val band = resolveConditionBand(actor)
        val mood = when {
            actor.stress >= 70 -> "Al límite"
            actor.stress >= 40 -> "Tenso"
            else -> "Sereno"
        }
        return if (band.label.equals(mood, ignoreCase = true)) {
            "${actor.medicalStatus.label} · $mood · ${actor.roleId.shortCode}"
        } else {
            "${band.label} · $mood · ${actor.roleId.shortCode}"
        }
    }

    fun generateEvent(
        run: RunSnapshot,
        actor: SurvivorState,
        random: Random = Random.Default
    ): GeneratedLocalEvent {
        val band = resolveConditionBand(actor)
        val domStat = resolveDominantStat(actor)
        val livingMates = run.livingSurvivors().filter { it.id != actor.id }.shuffled(random)
        val primaryMate = livingMates.firstOrNull()
        val secondaryMate = livingMates.getOrNull(1)
        val mateName = primaryMate?.name ?: "el grupo"
        val mate2Name = secondaryMate?.name ?: mateName

        // Weighted pool favoring themes matching the survivor's REAL condition, bunker scarcity & tension!
        val recentSet = run.recentEventKeys.toSet()
        val eligible = LocalEventCores.ALL.filterNot { it.key in recentSet }
            .ifEmpty { LocalEventCores.ALL }

        val lowestAffinity = livingMates.minOfOrNull { ConsoleTurnEngine.getAffinity(run, actor.id, it.id) } ?: 0

        val weighted = mutableListOf<EventCore>()
        for (core in eligible) {
            var weight = 1
            if ((band == ConditionBand.CRITICO || band == ConditionBand.INFECTADO || band == ConditionBand.HERIDO) && core.theme == EventTheme.MEDICA) weight += 4
            if ((band == ConditionBand.COLAPSO || band == ConditionBand.TENSO) && (core.theme == EventTheme.ESTRES || core.theme == EventTheme.CRUDO)) weight += 4
            if (band == ConditionBand.HAMBRE_SED && (core.theme == EventTheme.RECURSOS || core.theme == EventTheme.CRUDO)) weight += 4
            if (band == ConditionBand.SERENO && (core.theme == EventTheme.HALLAZGO || core.theme == EventTheme.RECUERDOS)) weight += 2
            if (lowestAffinity <= -15 && (core.theme == EventTheme.CRUDO || core.theme == EventTheme.COMPANEROS)) weight += 5
            if (run.betrayalEnabled && core.theme == EventTheme.CRUDO) weight += 2
            if (run.energy <= 14 && core.theme == EventTheme.ENERGIA) weight += 3
            if (run.barricadeHp <= run.barricadeMaxHp * 0.65 && core.theme == EventTheme.PERIMETRO) weight += 3
            if (run.noiseLevel >= 40 && core.theme == EventTheme.PERIMETRO) weight += 2
            if ((run.food <= 6 || run.water <= 6 || run.ammo <= 10) && core.theme == EventTheme.RECURSOS) weight += 3
            if (run.weather != WeatherType.DESPEJADO && core.theme == EventTheme.CLIMA) weight += 2
            if (actor.roleId == RoleId.RADIO && core.theme == EventTheme.RADIO) weight += 2
            repeat(weight) { weighted.add(core) }
        }
        val core = weighted[random.nextInt(weighted.size)]

        val resolvedScope = when {
            core.scope == EventScope.DOS_PERSONAS && primaryMate == null -> EventScope.SOLO
            core.body.contains("{MATE}") && primaryMate != null && core.scope == EventScope.SOLO -> EventScope.DOS_PERSONAS
            else -> core.scope
        }

        val opening = openingsByBand.getValue(band).let { it[random.nextInt(it.size)] }
        val roleLine = roleInsights[actor.roleId]?.let { it[random.nextInt(it.size)] } ?: ""
        val statLine = dominantStatLines.getValue(domStat)
        val closing = weatherClosings.getValue(run.weather).let { it[random.nextInt(it.size)] }
        val petLine = if (!actor.petName.isNullOrBlank()) {
            " A tus pies, ${actor.petName} levanta las orejas en alerta."
        } else ""

        val bodyText = core.body
            .replace("{MATE}", mateName)
            .replace("{MATE2}", mate2Name)
        val scopeHeadline = when (resolvedScope) {
            EventScope.SOLO -> ""
            EventScope.DOS_PERSONAS -> "[Entre ${actor.name} y $mateName] "
            EventScope.GRUPO -> "[Asunto de Todo el Búnker] "
        }
        val story = "$scopeHeadline$opening $bodyText $roleLine $statLine$petLine $closing"

        val choices = core.choices.map { ct ->
            val roleMatched = ct.favoredRole != null && ct.favoredRole == actor.roleId
            val statMatched = ct.favoredStat != null && ct.favoredStat == domStat
            val bonusTag = when {
                roleMatched -> " [${actor.roleId.shortCode}+]"
                statMatched -> " [${domStat.label}+]"
                else -> ""
            }
            val bonusMult = if (roleMatched) 2 else if (statMatched) 1 else 0

            val adjHp = ct.hp + if (bonusMult > 0 && ct.hp >= 0) bonusMult * 2 else 0
            val adjStress = ct.stress - if (bonusMult > 0) bonusMult * 3 else 0
            val adjScrap = ct.scrap + if (bonusMult > 0 && ct.scrap > 0) bonusMult * 2 else 0
            val adjAmmo = ct.ammo + if (bonusMult > 0 && ct.ammo > 0) bonusMult * 2 else 0
            val adjBarricade = ct.barricade + if (bonusMult > 0 && ct.barricade > 0) bonusMult * 4 else 0
            val adjFood = ct.food + if (roleMatched && ct.food > 0) 1 else 0
            val adjWater = ct.water + if (roleMatched && ct.water > 0) 1 else 0
            val adjEnergy = ct.energy + if (bonusMult > 0 && ct.energy > 0) bonusMult * 2 else 0
            val adjAffinity = when {
                ct.affinity != 0 -> ct.affinity
                resolvedScope != EventScope.SOLO && ct.stress <= -12 -> 6
                resolvedScope != EventScope.SOLO && ct.stress >= 9 -> -6
                else -> 0
            }

            val resultSuffix = if (bonusMult > 0) {
                " Ventaja de ${if (roleMatched) actor.roleId.displayName else domStat.label} aplicada."
            } else ""

            DayChoiceState(
                id = "dc_${UUID.randomUUID().toString().take(8)}",
                label = "${ct.label.replace("{MATE}", mateName).replace("{MATE2}", mate2Name)}$bonusTag",
                resultText = ct.result.replace("{MATE}", mateName).replace("{MATE2}", mate2Name) + resultSuffix,
                foodDelta = adjFood,
                waterDelta = adjWater,
                energyDelta = adjEnergy,
                scrapDelta = adjScrap,
                ammoDelta = adjAmmo,
                medDelta = ct.med,
                antibioticDelta = ct.antibiotic,
                calmDelta = ct.calm,
                barricadeDelta = adjBarricade,
                noiseDelta = ct.noise,
                hpDelta = adjHp,
                stressDelta = adjStress,
                affinityDelta = adjAffinity,
                requestHelpItem = ct.requestItem
            )
        }

        val event = DayEventState(
            id = "ev_${UUID.randomUUID().toString().take(8)}",
            nightNumber = run.nightNumber,
            actorId = actor.id,
            actorName = actor.name,
            title = core.title.uppercase(),
            speakerName = core.speaker.replace("{MATE}", mateName).replace("{MATE2}", mate2Name),
            story = story,
            weatherHint = run.weather.name,
            conditionTag = "${buildConditionTag(actor)} · ${resolvedScope.label}",
            scope = resolvedScope,
            secondaryActorId = if (resolvedScope == EventScope.DOS_PERSONAS) primaryMate?.id.orEmpty() else "",
            secondaryActorName = if (resolvedScope == EventScope.DOS_PERSONAS) mateName else "",
            choices = choices
        )
        return GeneratedLocalEvent(event = event, coreKey = core.key)
    }
}
