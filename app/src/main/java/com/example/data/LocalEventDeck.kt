package com.example.data

import java.util.UUID
import kotlin.random.Random

data class GeneratedLocalEvent(
    val event: DayEventState,
    val coreKey: String
)

/**
 * Generador narrativo offline tipo novela corta de supervivencia (1986).
 * Combina ~100 escenas humanas con estado físico real (sangrado, fracturas, trauma, infección),
 * género gramatical real del protagonista y compañeros, clase (12 roles), clima y afinidades.
 */
object LocalEventDeck {

    private enum class ConditionBand(val label: String) {
        CRITICO("Crítico"),
        INFECTADO("Infección"),
        HERIDO("Herido"),
        HAMBRE_SED("Escasez"),
        COLAPSO("Al límite"),
        TENSO("Tenso"),
        SERENO("Sereno")
    }

    private val openingsByBand: Map<ConditionBand, List<String>> = mapOf(
        ConditionBand.CRITICO to listOf(
            "Te apoyas contra la pared húmeda intentando recuperar el aliento; cada latido golpea las sienes como un martillo.",
            "La vista te tiembla unos segundos antes de fijarse en el pasillo amarillo del búnker, agotad{OA} hasta los huesos."
        ),
        ConditionBand.INFECTADO to listOf(
            "Un sudor helado te empapa la nuca mientras intentas disimular el temblor de la mordida bajo la manga.",
            "La fiebre avanza en silencio por los hombros y la garganta seca te pide agua o antibiótico a gritos."
        ),
        ConditionBand.HERIDO to listOf(
            "Cada movimiento tira de la herida bajo la ropa, recordándote demasiado bien lo que costó la última salida.",
            "Te ajustas la tela manchada alrededor de la lesión tratando de no flaquear delante de tus compañeros."
        ),
        ConditionBand.HAMBRE_SED to listOf(
            "El estómago vacío ruge en medio del silencio y la boca amarga hace que cada minuto parezca el doble de largo.",
            "Notas los reflejos algo lentos por la falta de agua y raciones mientras recorres las estanterías del refugio."
        ),
        ConditionBand.COLAPSO to listOf(
            "Llevas demasiadas horas sin soltar la respiración; cada chirrido del portón de acero te tensa los nervios al límite.",
            "Las sombras del corredor bailan más de la cuenta bajo la bombilla parpadeante y el encierro empieza a asfixiar."
        ),
        ConditionBand.TENSO to listOf(
            "Recorres el refugio con los hombros rígidos, midiendo en silencio las balas que quedan y la calma del grupo.",
            "Duermes a medias con un oído puesto en el hormigón exterior mientras preparas la rutina del turno."
        ),
        ConditionBand.SERENO to listOf(
            "A pesar de los días bajo tierra, mantienes la cabeza fría y la mirada atenta a detalles que el resto pasa por alto.",
            "Con el pulso sorprendentemente firme para una ciudad muerta, revisas tu equipo antes de encarar la jornada."
        )
    )

    private val weatherWhispers: Map<WeatherType, List<String>> = mapOf(
        WeatherType.DESPEJADO to listOf(
            "Al otro lado del acero, el silencio de la calle vacía resulta más inquietante que un grito.",
            "Apenas entra una brisa helada cargada de ceniza por las rendijas del conducto."
        ),
        WeatherType.LLUVIA_ACIDA to listOf(
            "Afuera la lluvia ácida chisporrotea sobre las chapas con un rumor corrosivo sin tregua.",
            "Un olor metálico a agua amarga se cuela bajo el portón sellado."
        ),
        WeatherType.NIEBLA_DENSA to listOf(
            "Una niebla espesa borra la acera de enfrente y deja el búnker suspendido en un muro blanco.",
            "La humedad pegajosa apaga los sonidos de la calle; cualquier sombra podría estar a dos metros."
        ),
        WeatherType.APAGON to listOf(
            "El apagón total envuelve el barrio entero en una boca de lobo donde solo mandan el oído y el instinto.",
            "Cuando las bombillas bajan un punto de intensidad, hasta el clic de un cerrojo resuena en todo el sótano."
        ),
        WeatherType.TORMENTA_RAD to listOf(
            "La tormenta eléctrica arrastra polvo ámbar contra la antena y hace crepitar la estática de la radio.",
            "Chispazos secos saltan por el techo metálico mientras afuera el aire quema los pulmones."
        )
    )

    private val roleInsights: Map<RoleId, String> = mapOf(
        RoleId.MEDICO to "Tu ojo clínico evalúa enseguida el costo físico real para el grupo.",
        RoleId.FRANCOTIRADOR to "Acostumbrad{OA} a leer ángulos y distancias, detectas lo que otros ignoran.",
        RoleId.MECANICO to "Tus manos manchadas de grasa calculan al vuelo qué pieza puede salvar el día.",
        RoleId.BOMBERO to "Por reflejo evalúas salidas de carga, humo y aguante estructural antes de moverte.",
        RoleId.POLICIA to "El instinto de orden te obliga a mantener la calma y la munición bajo control.",
        RoleId.EXPLORADOR to "Tu olfato callejero distingue entre una trampa mortal y una oportunidad real.",
        RoleId.COCINERO to "Sabes que la moral y una ración digna sostienen un refugio tanto como las balas.",
        RoleId.RADIO to "Tu oído entrenado separa enseguida la estática natural de una señal humana.",
        RoleId.ATLETA to "Tus reflejos te permiten reaccionar un segundo antes que nadie en el pasillo.",
        RoleId.SAQUEADOR to "Calculas rápido el valor real de cada objeto entre el óxido y el miedo.",
        RoleId.QUIMICO to "Tu instinto de laboratorio te hace desconfiar de cualquier fluido, olor o reactivo.",
        RoleId.VIGILANTE to "Conoces cada cerradura y ángulo ciego del perímetro como la palma de tu mano."
    )

    private fun resolveConditionBand(actor: SurvivorState): ConditionBand {
        val hpRatio = if (actor.maxHp > 0) actor.hp.toFloat() / actor.maxHp else 1f
        return when {
            hpRatio < 0.35f -> ConditionBand.CRITICO
            actor.medicalStatus.isToxicCondition() -> ConditionBand.INFECTADO
            actor.medicalStatus.isPhysicalWound() -> ConditionBand.HERIDO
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
        val medLabel = if (actor.medicalStatus != MedicalStatus.SANO) actor.medicalStatus.label else band.label
        return "$medLabel · $mood · ${actor.roleId.shortCode}"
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
        val mateGender = primaryMate?.gender ?: SurvivorGender.HOMBRE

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
            if (core.choices.any { it.favoredRole == actor.roleId }) weight += 2
            repeat(weight) { weighted.add(core) }
        }
        val core = weighted[random.nextInt(weighted.size)]

        val resolvedScope = when {
            core.scope == EventScope.DOS_PERSONAS && primaryMate == null -> EventScope.SOLO
            core.body.contains("{MATE}") && primaryMate != null && core.scope == EventScope.SOLO -> EventScope.DOS_PERSONAS
            else -> core.scope
        }

        val opening = openingsByBand.getValue(band).let { it[random.nextInt(it.size)] }
        val weatherLine = weatherWhispers.getValue(run.weather).let { it[random.nextInt(it.size)] }
        val roleLine = if (random.nextInt(100) < 55) (roleInsights[actor.roleId] ?: "") else ""
        val petLine = if (!actor.petName.isNullOrBlank() && random.nextInt(100) < 50) {
            " A tu lado, ${actor.petName} endereza las orejas hacia la puerta."
        } else ""

        val rawP1 = listOf(opening, weatherLine).joinToString(" ")
        val rawBody = core.body
            .replace("{MATE}", mateName)
            .replace("{MATE2}", mate2Name)
        val rawP2 = listOf(rawBody, roleLine).filter { it.isNotBlank() }.joinToString(" ") + petLine

        val paragraph1 = inflectSpanish(rawP1, actor.gender, mateGender)
        val paragraph2 = inflectSpanish(rawP2, actor.gender, mateGender)
        val story = "$paragraph1\n\n$paragraph2"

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
                " (Ventaja de ${if (roleMatched) actor.roleId.displayName else domStat.label})."
            } else ""

            val rawLabel = ct.label.replace("{MATE}", mateName).replace("{MATE2}", mate2Name) + bonusTag
            val rawResult = ct.result.replace("{MATE}", mateName).replace("{MATE2}", mate2Name) + resultSuffix

            DayChoiceState(
                id = "dc_${UUID.randomUUID().toString().take(8)}",
                label = inflectSpanish(rawLabel, actor.gender, mateGender),
                resultText = inflectSpanish(rawResult, actor.gender, mateGender),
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
            actorGender = actor.gender,
            title = core.title.uppercase(),
            speakerName = inflectSpanish(
                core.speaker.replace("{MATE}", mateName).replace("{MATE2}", mate2Name),
                actor.gender,
                mateGender
            ),
            story = story,
            weatherHint = run.weather.name,
            conditionTag = "${buildConditionTag(actor)} · ${resolvedScope.label}",
            scope = resolvedScope,
            secondaryActorId = if (resolvedScope == EventScope.DOS_PERSONAS) primaryMate?.id.orEmpty() else "",
            secondaryActorName = if (resolvedScope == EventScope.DOS_PERSONAS) mateName else "",
            secondaryActorGender = mateGender,
            choices = choices
        )
        return GeneratedLocalEvent(event = event, coreKey = core.key)
    }

    /**
     * Genera 2–3 micro-escenas atmosféricas por zona para que el jugador viva la incursión antes
     * de recibir el parte de combate, heridas y botín.
     */
    fun generateExplorationMicroScenes(
        zone: ExpeditionZoneState,
        tier: Int,
        team: List<SurvivorState>,
        random: Random = Random.Default
    ): List<String> {
        val lead = team.firstOrNull() ?: return emptyList()
        val partner = team.getOrNull(1)
        val tierMood = when (tier) {
            1 -> "Avanzáis pegados a las fachadas en un sector casi despejado, midiendo cada paso sobre vidrios."
            2 -> "La calle huele a humo frío y humedad; cada puerta entreabierta obliga a levantar el arma."
            3 -> "El sector está caliente: sombras encorvadas rondan entre coches calcinados y la niebla tapa las esquinas."
            4 -> "Territorio hostil de alto riesgo: sirenas lejanas y barricadas saqueadas anuncian emboscadas."
            else -> "Zona roja de Nivel 5: infectados veloces y saqueadores armados patrullan cada metro cuadrado."
        }
        val zoneScene = when (zone.id) {
            "clinica_dental" -> "En la recepción de ${zone.name}, sillas volcadas bloquean el pasillo mientras armarios metálicos brillan entre cristales rotos."
            "potabilizadora" -> "El eco húmedo de ${zone.name} amplifica cada pisada sobre las pasarelas oxidadas junto a los depósitos de agua."
            "ferreteria" -> "Entre estanterías vencidas de ${zone.name}, cajas de clavos, palancas y baterías reflejan la luz estrecha de vuestras linternas."
            "ambulancias" -> "Las puertas traseras de dos ambulancias siguen abiertas en ${zone.name}; luces rojas muertas y maletines médicos asoman bajo las camillas."
            "hospital" -> "En ${zone.name}, el pasillo de urgencias huele a lejía quemada y pus; desde la UCI llegan gemidos lentos arrastrándose."
            "bomberos" -> "Un camión atascado corta la entrada de ${zone.name}; el aire huele a hollín y botas gruesas yacen junto a las taquillas."
            "armeria" -> "En ${zone.name}, rejas forzadas a soplete guardan cajas de cartuchos y trampas de alambre tendidas a la altura del tobillo."
            "comisaria" -> "Tras los mostradores destrozados de ${zone.name}, alguien montó sacos de arena reciente frente a la armería."
            "base_militar" -> "Al cruzar la garita de ${zone.name}, alambradas rotas y casquillos de alto calibre cubren el asfalto mojado."
            else -> "Entráis en ${zone.name} con el corazón golpeando contra las costillas, barriendo cada sombra del interior."
        }
        val tensionBeat = if (partner != null) {
            val tpl = listOf(
                "${lead.name} hace una seña silenciosa a ${partner.name} para revisar la sala trasera mientras el metal cruje al fondo.",
                "${partner.name} cubre la salida con el pulso tenso mientras ${lead.name} fuerza una gaveta cerrada bajo la luz mínima."
            )[random.nextInt(2)]
            inflectSpanish(tpl, lead.gender, partner.gender)
        } else {
            inflectSpanish(
                "${lead.name} avanza sol{OA}, conteniendo el aliento cuando algo se mueve detrás del mostrador.",
                lead.gender
            )
        }
        return listOf("$tierMood $zoneScene", tensionBeat)
    }
}
