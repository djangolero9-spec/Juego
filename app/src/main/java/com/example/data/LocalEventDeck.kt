package com.example.data

import java.util.UUID
import kotlin.random.Random

data class GeneratedLocalEvent(
    val event: DayEventState,
    val coreKey: String
)

/**
 * Mazo diario estilo Monopoly con 2,400 combinaciones únicas:
 * - Buena Individual (SOLO)
 * - Mala Individual (SOLO)
 * - Buena Grupal (GRUPO)
 * - Mala Grupal (GRUPO)
 */
object LocalEventDeck {

    fun totalPossibleCombinations(): Int = LocalEventCores.totalPossibleCombinations()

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
        random: Random = Random.Default,
        forcedBucket: String? = null
    ): GeneratedLocalEvent {
        val recentSet = run.recentEventKeys.toSet()

        // Balanced Monopoly draw:
        // 30% Buena Individual · 25% Mala Individual · 25% Buena Grupal · 20% Mala Grupal
        val bucket = forcedBucket?.let { name ->
            MonopolyBucket.entries.firstOrNull { it.name.equals(name, ignoreCase = true) }
        } ?: when (random.nextInt(100)) {
            in 0..29 -> MonopolyBucket.SOLO_BUENA
            in 30..54 -> MonopolyBucket.SOLO_MALA
            in 55..79 -> MonopolyBucket.GRUPO_BUENA
            else -> MonopolyBucket.GRUPO_MALA
        }

        val core = LocalEventCores.generateCore(bucket, recentSet, random)
        val out = core.outcome

        val scopeTag = if (core.scope == EventScope.SOLO) {
            "Individual · Solo ${actor.name}"
        } else {
            "Grupal · Todo el equipo"
        }

        val choice = DayChoiceState(
            id = "dc_${UUID.randomUUID().toString().take(8)}",
            label = out.label,
            resultText = out.text,
            foodDelta = out.food,
            waterDelta = out.water,
            energyDelta = 0,
            scrapDelta = out.scrap,
            ammoDelta = out.ammo,
            medDelta = out.med,
            antibioticDelta = out.antibiotic,
            calmDelta = out.iodine,
            petFoodDelta = out.petFood,
            barricadeDelta = out.barricade,
            noiseDelta = 0,
            hpDelta = out.hp,
            stressDelta = out.radSv,
            affinityDelta = out.affinity,
            woundOnPick = out.wound,
            xpReward = out.xp,
            requestHelpItem = ""
        )

        val event = DayEventState(
            id = "ev_${UUID.randomUUID().toString().take(8)}",
            nightNumber = run.nightNumber,
            actorId = actor.id,
            actorName = actor.name,
            actorGender = actor.gender,
            title = core.title.uppercase(),
            speakerName = core.speaker,
            story = core.body,
            weatherHint = run.weather.name,
            conditionTag = "${bucket.badge} · $scopeTag",
            scope = core.scope,
            secondaryActorId = "",
            secondaryActorName = "",
            secondaryActorGender = SurvivorGender.HOMBRE,
            choices = listOf(choice)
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
