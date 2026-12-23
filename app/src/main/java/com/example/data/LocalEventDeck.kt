package com.example.data

import java.util.UUID
import kotlin.random.Random

data class GeneratedLocalEvent(
    val event: DayEventState,
    val coreKey: String
)

/**
 * Mazo de cartas estilo Monopoly: tarjetas cortas y directas con efecto claro
 * (positiva, negativa o decisión rápida). Se usa tanto para humanos como para IA.
 */
object LocalEventDeck {

    fun buildConditionTag(actor: SurvivorState): String {
        val med = if (actor.medicalStatus != MedicalStatus.SANO) actor.medicalStatus.label else "Sano"
        val rad = when {
            actor.radiationSv >= 60 -> "Rad. alta"
            actor.radiationSv >= 30 -> "Expuesto"
            else -> null
        }
        return listOfNotNull(med, rad, actor.roleId.displayName).distinct().joinToString(" · ")
    }

    fun generateEvent(
        run: RunSnapshot,
        actor: SurvivorState,
        random: Random = Random.Default
    ): GeneratedLocalEvent {
        val livingMates = run.livingSurvivors().filter { it.id != actor.id }.shuffled(random)
        val primaryMate = livingMates.firstOrNull()
        val mateName = primaryMate?.name ?: "el grupo"
        val mateGender = primaryMate?.gender ?: SurvivorGender.HOMBRE

        val recentSet = run.recentEventKeys.toSet()
        val eligible = LocalEventCores.ALL.filterNot { it.key in recentSet }
            .ifEmpty { LocalEventCores.ALL }

        // Balanced Monopoly draw: ~35% Positiva, ~30% Negativa, ~35% Decisión rápida
        val desiredTheme = when (random.nextInt(100)) {
            in 0..34 -> EventTheme.POSITIVA
            in 35..64 -> EventTheme.NEGATIVA
            else -> EventTheme.DECISION
        }
        val pool = eligible.filter { it.theme == desiredTheme }.ifEmpty { eligible }
        val core = pool[random.nextInt(pool.size)]

        val resolvedScope = if (core.scope == EventScope.DOS_PERSONAS && primaryMate == null) {
            EventScope.SOLO
        } else {
            core.scope
        }

        val typeBadge = when (core.theme) {
            EventTheme.POSITIVA -> "Carta Positiva"
            EventTheme.NEGATIVA -> "Carta Negativa"
            EventTheme.DECISION -> "Decisión Rápida"
        }

        val bodyText = inflectSpanish(
            core.body.replace("{MATE}", mateName),
            actor.gender,
            mateGender
        )

        val choices = core.choices.map { ct ->
            val roleBonus = ct.favoredRole != null && ct.favoredRole == actor.roleId
            val effectiveFailPct = when {
                ct.riskFailPct <= 0 -> 0
                roleBonus -> (ct.riskFailPct - 20).coerceAtLeast(10)
                else -> ct.riskFailPct
            }
            val failed = effectiveFailPct > 0 && random.nextInt(100) < effectiveFailPct

            val rawLabel = ct.label.replace("{MATE}", mateName) +
                (if (roleBonus) " [${actor.roleId.displayName}+]" else "")

            val chosenResult = if (failed) ct.failResult else ct.result
            val adjHp = if (failed) ct.failHp else ct.hp
            val adjRad = if (failed) ct.failRadSv else ct.radSv
            val adjScrap = if (failed) 0 else ct.scrap + (if (roleBonus && ct.scrap > 0) 4 else 0)
            val adjAmmo = if (failed) 0 else ct.ammo
            val adjFood = if (failed) 0 else ct.food
            val adjWater = if (failed) 0 else ct.water
            val adjMed = if (failed) 0 else ct.med
            val adjAb = if (failed) 0 else ct.antibiotic
            val adjIodine = if (failed) 0 else ct.iodine
            val adjPetFood = if (failed) 0 else ct.petFood
            val adjBarricade = if (failed) 0 else ct.barricade
            val adjAffinity = if (failed) -2 else ct.affinity

            DayChoiceState(
                id = "dc_${UUID.randomUUID().toString().take(8)}",
                label = inflectSpanish(rawLabel, actor.gender, mateGender),
                resultText = inflectSpanish(chosenResult.replace("{MATE}", mateName), actor.gender, mateGender),
                foodDelta = adjFood,
                waterDelta = adjWater,
                energyDelta = 0,
                scrapDelta = adjScrap,
                ammoDelta = adjAmmo,
                medDelta = adjMed,
                antibioticDelta = adjAb,
                calmDelta = adjIodine,
                petFoodDelta = adjPetFood,
                barricadeDelta = adjBarricade,
                noiseDelta = 0,
                hpDelta = adjHp,
                stressDelta = adjRad,
                affinityDelta = adjAffinity,
                woundOnPick = if (!failed) ct.woundOnPick else null,
                xpReward = if (failed) ct.xp / 2 else ct.xp,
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
            speakerName = core.speaker,
            story = bodyText,
            weatherHint = run.weather.name,
            conditionTag = "$typeBadge · ${resolvedScope.label}",
            scope = resolvedScope,
            secondaryActorId = if (resolvedScope == EventScope.DOS_PERSONAS) primaryMate?.id.orEmpty() else "",
            secondaryActorName = if (resolvedScope == EventScope.DOS_PERSONAS) mateName else "",
            secondaryActorGender = mateGender,
            choices = choices
        )
        return GeneratedLocalEvent(event = event, coreKey = core.key)
    }

    fun generateExplorationMicroScenes(
        zone: ExpeditionZoneState,
        tier: Int,
        team: List<SurvivorState>,
        random: Random = Random.Default
    ): List<String> {
        val lead = team.firstOrNull() ?: return emptyList()
        return if (team.size == 1) {
            listOf("${lead.name} · ${lead.roleId.displayName} explora en solitario → ${zone.name} (Nv.$tier).")
        } else {
            val names = team.joinToString(", ") { it.name }
            listOf("Expedición grupal ($names) hacia ${zone.name} (Nv.$tier).")
        }
    }
}
