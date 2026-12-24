package com.example.data

import java.util.UUID
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random

data class LootOutcome(
    val weaponId: String? = null,
    val weaponRarity: ItemRarity? = null,
    val armorId: String? = null,
    val armorRarity: ItemRarity? = null,
    val foundPetOffer: PendingPetOffer? = null,
    val xpGain: Int = 0,
    val personalScrapGain: Int = 0,
    val killedById: String? = null,
    val rescuedCount: Int = 0
)

data class TurnResult(
    val run: RunSnapshot,
    val lootOutcome: LootOutcome = LootOutcome()
)

/**
 * Turn-based 1986 console survival engine for 4 survivors in a fixed bunker.
 * - Strict linear Day flow: 1. Situación -> 2. Suministros + 1 Acción Principal -> 3. Cierre.
 * - Pairwise Affinity / Discord (-100..+100) with critical sabotage & request refusals.
 * - 10 zones × 5 exponential difficulty tiers (Tier 1 cautious -> Tier 5 lethal/high-loot).
 * - Step-by-step AI day turn execution so AI invites humans to expeditions and pauses live.
 * - Explicit numeric delta reporting in every console line.
 */
object ConsoleTurnEngine {

    private const val MAX_LOG_ENTRIES = 180
    const val SKILL_ENERGY_COST = 8
    const val CRITICAL_DISCORD_THRESHOLD = -35

    fun affinityKey(idA: String, idB: String): String =
        if (idA <= idB) "$idA|$idB" else "$idB|$idA"

    fun getAffinity(run: RunSnapshot, idA: String, idB: String): Int {
        if (idA == idB) return 100
        return run.affinities[affinityKey(idA, idB)] ?: 0
    }

    fun adjustAffinity(run: RunSnapshot, idA: String, idB: String, delta: Int): RunSnapshot {
        if (idA.isBlank() || idB.isBlank() || idA == idB || delta == 0) return run
        val key = affinityKey(idA, idB)
        val curVal = run.affinities[key] ?: 0
        val nextVal = (curVal + delta).coerceIn(-100, 100)
        val nextMap = run.affinities.toMutableMap().apply { put(key, nextVal) }
        return run.copy(affinities = nextMap)
    }

    fun averageAffinityFor(run: RunSnapshot, actorId: String): Int {
        val others = run.livingSurvivors().filter { it.id != actorId }
        if (others.isEmpty()) return 0
        return others.map { getAffinity(run, actorId, it.id) }.average().roundToInt()
    }

    fun affinityLabel(score: Int): String = when {
        score >= 45 -> "Leal (+$score)"
        score >= 15 -> "Cordial (+$score)"
        score > CRITICAL_DISCORD_THRESHOLD -> if (score >= 0) "Neutral (+$score)" else "Tenso ($score)"
        score > -65 -> "Hostil ($score)"
        else -> "Saboteador ($score)"
    }

    fun log(
        run: RunSnapshot,
        tag: ConsoleTag,
        author: String,
        text: String,
        tone: String = ""
    ): RunSnapshot {
        val entry = ConsoleEntry(
            id = "log_${UUID.randomUUID().toString().take(8)}",
            nightNumber = run.nightNumber,
            phase = run.phase,
            tag = tag,
            author = author,
            text = text,
            tone = tone
        )
        return run.copy(consoleLog = (listOf(entry) + run.consoleLog).take(MAX_LOG_ENTRIES))
    }

    private fun syncRunAmmoDisplay(run: RunSnapshot): RunSnapshot {
        val primaryAmmo = run.survivors.firstOrNull { it.isHuman && it.lifeStatus == LifeStatus.VIVO }?.ammo
            ?: run.livingSurvivors().firstOrNull()?.ammo
            ?: run.ammo
        return if (run.ammo == primaryAmmo) run else run.copy(ammo = primaryAmmo)
    }

    private fun logColorSummary(
        run: RunSnapshot,
        title: String,
        gains: List<String>,
        losses: List<String>,
        totals: List<Pair<String, Int>>
    ): RunSnapshot {
        var cur = log(run, ConsoleTag.TOTAL, title, "══ $title ══")
        if (gains.isNotEmpty()) {
            cur = log(cur, ConsoleTag.GANANCIA, "GANASTE", gains.joinToString(" · "), tone = "GAIN")
        }
        if (losses.isNotEmpty()) {
            cur = log(cur, ConsoleTag.PERDIDA, "PERDISTE", losses.joinToString(" · "), tone = "LOSS")
        }
        totals.filter { it.second != 0 }.forEach { (label, net) ->
            val sign = if (net > 0) "+" else ""
            val tone = if (net > 0) "TOTAL_POS" else "TOTAL_NEG"
            cur = log(cur, ConsoleTag.TOTAL, "BALANCE", "BALANCE $label: $sign$net", tone = tone)
        }
        return cur
    }

    fun startNewRun(
        roomName: String,
        isMultiplayer: Boolean,
        betrayalEnabled: Boolean,
        humanSurvivors: List<SurvivorState>,
        lockedRoleId: RoleId = humanSurvivors.firstOrNull()?.roleId ?: RoleId.MEDICO,
        random: Random = Random.Default
    ): RunSnapshot {
        val neededAi = (GameCatalog.TOTAL_SURVIVORS - humanSurvivors.size).coerceAtLeast(0)
        val excludeIds = humanSurvivors.map { it.id }.toSet()
        val excludeRoles = humanSurvivors.map { it.roleId }.toSet()
        val avgHumanLvl = humanSurvivors.map { it.level }.average().roundToInt().coerceAtLeast(1)
        val avgHumanAtk = humanSurvivors.map { it.attack }.average().roundToInt().coerceAtLeast(0)
        val avgHumanDef = humanSurvivors.map { it.defense }.average().roundToInt().coerceAtLeast(0)
        val avgHumanHp = humanSurvivors.map { it.maxHp }.average().roundToInt().coerceAtLeast(0)
        val aiList = GameCatalog.buildAiSurvivors(
            excludeIds = excludeIds,
            neededCount = neededAi,
            excludedRoles = excludeRoles,
            targetLevel = avgHumanLvl,
            targetAttack = avgHumanAtk,
            targetDefense = avgHumanDef,
            targetMaxHp = avgHumanHp,
            random = random
        )
        val all = (humanSurvivors + aiList).take(GameCatalog.TOTAL_SURVIVORS)

        val initAffinities = mutableMapOf<String, Int>()
        for (i in all.indices) {
            for (j in i + 1 until all.size) {
                initAffinities[affinityKey(all[i].id, all[j].id)] = 0
            }
        }

        val base = RunSnapshot(
            sessionId = UUID.randomUUID().toString(),
            roomName = roomName,
            lockedRoleId = lockedRoleId,
            isMultiplayer = isMultiplayer,
            betrayalEnabled = true,
            prologueDismissed = false,
            nightNumber = 1,
            phase = GamePhase.DIA,
            dayStage = DayStage.SITUACION,
            mainActionTaken = false,
            aiStepStage = 0,
            turnSummaryLines = emptyList(),
            weather = GameCatalog.weatherForNight(1),
            food = 11,
            water = 11,
            ammo = all.firstOrNull { it.isHuman }?.ammo ?: (all.firstOrNull()?.ammo ?: 16),
            sharedScrap = 30,
            medkits = 2,
            antibiotics = 1,
            iodineTablets = 3,
            petFood = 2,
            noiseLevel = 0,
            barricadeHp = 210,
            barricadeMaxHp = 210,
            rooms = GameCatalog.initialRooms(),
            survivors = all,
            turnIndex = 0,
            affinities = initAffinities
        )
        val rosterNotes = all.joinToString(", ") { "${it.name} · ${it.roleId.displayName} (Nv.${it.level})" }
        val withIntro = log(
            base,
            ConsoleTag.HISTORIA,
            "FM-86",
            "═══ DÍA 1 / 50 · ${roomName.uppercase()} ═══\n${GameCatalog.storySnippetForNight(1)}"
        )
        val withRoster = log(
            withIntro,
            ConsoleTag.SISTEMA,
            "BÚNKER",
            "Sobrevivientes: $rosterNotes."
        )
        val first = all.first()
        return log(
            withRoster,
            ConsoleTag.TURNO,
            first.name,
            "▶ TURNO DE ${first.name.uppercase()} · ${first.roleId.displayName}."
        )
    }

    fun dismissPrologue(run: RunSnapshot): RunSnapshot =
        if (run.prologueDismissed) run else run.copy(prologueDismissed = true)

    fun roomUpgradeCost(room: ShelterRoomState, actor: SurvivorState?): Int {
        val discount = if (actor?.roleId == RoleId.MECANICO) 0.75f else 1f
        return ((room.level * room.level * 26 + 22) * discount).roundToInt()
    }

    fun upgradeRoom(run: RunSnapshot, actorId: String, roomId: String): RunSnapshot {
        val actor = run.survivors.firstOrNull { it.id == actorId } ?: return run
        if (run.phase == GamePhase.DIA && actor.isHuman && run.mainActionTaken) {
            return log(run, ConsoleTag.SISTEMA, actor.name, "Ya realizaste tu acción principal de este turno.")
        }
        val room = run.rooms.firstOrNull { it.id == roomId } ?: return run
        if (room.level >= room.maxLevel) return run
        val cost = roomUpgradeCost(room, actor)
        if (run.sharedScrap < cost) {
            return log(run, ConsoleTag.SISTEMA, actor.name, "Falta chatarra para ${room.name} (cuesta $cost, tienes ${run.sharedScrap}).")
        }
        val nextRooms = run.rooms.map { if (it.id == roomId) it.copy(level = it.level + 1) else it }
        val addBarr = if (roomId == "barricadas") 80 else 0
        val summary = "Sala ${room.name} Nv.${room.level + 1}: -$cost Chatarra, +12 XP"
        val isHumanDay = run.phase == GamePhase.DIA && actor.isHuman
        val next = run.copy(
            sharedScrap = run.sharedScrap - cost,
            rooms = nextRooms,
            barricadeMaxHp = run.barricadeMaxHp + addBarr,
            barricadeHp = run.barricadeHp + addBarr,
            mainActionTaken = if (isHumanDay) true else run.mainActionTaken,
            dayStage = if (isHumanDay) DayStage.CIERRE else run.dayStage,
            turnSummaryLines = if (isHumanDay) run.turnSummaryLines + summary else run.turnSummaryLines,
            survivors = markActionDone(run.survivors, actorId)
        )
        return log(
            next,
            ConsoleTag.ACCION,
            actor.name,
            "mejoró ${room.name} a Nv.${room.level + 1} (-$cost Chatarra${if (addBarr > 0) ", +$addBarr Barricada máx" else ""}, +12 XP)."
        )
    }

    fun repairBarricade(run: RunSnapshot, actorId: String): RunSnapshot {
        val actor = run.survivors.firstOrNull { it.id == actorId } ?: return run
        if (run.phase == GamePhase.DIA && actor.isHuman && run.mainActionTaken) {
            return log(run, ConsoleTag.SISTEMA, actor.name, "Ya realizaste tu acción principal de este turno.")
        }
        val cost = if (actor.roleId == RoleId.MECANICO) 9 else 12
        if (run.sharedScrap < cost || run.barricadeHp >= run.barricadeMaxHp) {
            return log(run, ConsoleTag.SISTEMA, actor.name, "La barricada ya está al máximo o falta chatarra ($cost Chatarra).")
        }
        val repaired = if (actor.roleId == RoleId.MECANICO) 72 else 50
        val nextBarr = (run.barricadeHp + repaired).coerceAtMost(run.barricadeMaxHp)
        val gain = nextBarr - run.barricadeHp
        val isHumanDay = run.phase == GamePhase.DIA && actor.isHuman
        val summary = "Barricada reforzada: +$gain HP Portón, -$cost Chatarra, +8 XP"
        val next = run.copy(
            sharedScrap = run.sharedScrap - cost,
            barricadeHp = nextBarr,
            mainActionTaken = if (isHumanDay) true else run.mainActionTaken,
            dayStage = if (isHumanDay) DayStage.CIERRE else run.dayStage,
            turnSummaryLines = if (isHumanDay) run.turnSummaryLines + summary else run.turnSummaryLines,
            survivors = markActionDone(run.survivors, actorId)
        )
        return log(next, ConsoleTag.ACCION, actor.name, "reforzó la barricada fija (+$gain HP Barricada, -$cost Chatarra, +8 XP).")
    }

    fun restInShelter(run: RunSnapshot, actorId: String): TurnResult {
        val actor = run.survivors.firstOrNull { it.id == actorId } ?: return TurnResult(run)
        if (run.phase != GamePhase.DIA || actor.lifeStatus != LifeStatus.VIVO) return TurnResult(run)
        if (actor.isHuman && run.mainActionTaken) {
            return TurnResult(log(run, ConsoleTag.SISTEMA, actor.name, "Ya realizaste tu acción principal de este turno."))
        }
        val descLvl = run.rooms.firstOrNull { it.id == "sala_descanso" }?.level ?: 1
        // Bounded modest recovery so resting never breaks survival balance!
        val baseHeal = 8 + (descLvl - 1) * 2
        val radFlush = 6 + (descLvl - 1) * 2 + actor.radiationResistance / 5
        val targetHp = (actor.hp + baseHeal).coerceAtMost(actor.maxHp)
        val actualHeal = targetHp - actor.hp
        val targetRad = (actor.radiationSv - radFlush).coerceAtLeast(0)
        val actualRadDrop = actor.radiationSv - targetRad
        val hungerLoss = 4
        val thirstLoss = 4
        val xp = 6

        val summary = "Descanso en búnker: +$actualHeal HP, -$actualRadDrop Sv, -$hungerLoss Hambre, -$thirstLoss Sed, +$xp XP"
        val updated = actor.copy(
            hp = targetHp,
            radiationSv = targetRad,
            hunger = (actor.hunger - hungerLoss).coerceAtLeast(0),
            thirst = (actor.thirst - thirstLoss).coerceAtLeast(0),
            turnActionDone = true
        )
        val next = run.copy(
            survivors = run.survivors.map { if (it.id == actorId) updated else it },
            mainActionTaken = if (actor.isHuman) true else run.mainActionTaken,
            dayStage = if (actor.isHuman) DayStage.CIERRE else run.dayStage,
            turnSummaryLines = if (actor.isHuman) run.turnSummaryLines + summary else run.turnSummaryLines
        )
        val logged = log(
            next,
            ConsoleTag.ACCION,
            actor.name,
            "descansó en el búnker (+$actualHeal HP, -$actualRadDrop Sv, -$hungerLoss Hambre, -$thirstLoss Sed, +$xp XP)."
        )
        return TurnResult(logged, LootOutcome(xpGain = xp))
    }

    fun guardPerimeter(run: RunSnapshot, actorId: String): TurnResult {
        val actor = run.survivors.firstOrNull { it.id == actorId } ?: return TurnResult(run)
        if (run.phase != GamePhase.DIA || actor.lifeStatus != LifeStatus.VIVO) return TurnResult(run)
        if (actor.isHuman && run.mainActionTaken) {
            return TurnResult(log(run, ConsoleTag.SISTEMA, actor.name, "Ya realizaste tu acción principal de este turno."))
        }
        val barrBonus = (run.barricadeHp + 18).coerceAtMost(run.barricadeMaxHp) - run.barricadeHp
        val xp = 8
        val summary = "Guardia en el portón: +$barrBonus Barricada, +$xp XP"
        val next = run.copy(
            barricadeHp = run.barricadeHp + barrBonus,
            survivors = run.survivors.map {
                if (it.id == actorId) it.copy(
                    isGuarding = true,
                    turnActionDone = true
                ) else it
            },
            mainActionTaken = if (actor.isHuman) true else run.mainActionTaken,
            dayStage = if (actor.isHuman) DayStage.CIERRE else run.dayStage,
            turnSummaryLines = if (actor.isHuman) run.turnSummaryLines + summary else run.turnSummaryLines
        )
        val logged = log(
            next,
            ConsoleTag.ACCION,
            actor.name,
            "montó guardia en el portón (+$barrBonus Barricada, +$xp XP).",
            tone = "GAIN"
        )
        return TurnResult(logged, LootOutcome(xpGain = xp))
    }

    fun useConsumable(run: RunSnapshot, actorId: String, item: ResourceItemType): RunSnapshot {
        val actor = run.survivors.firstOrNull { it.id == actorId } ?: return run
        var food = run.food
        var water = run.water
        var med = run.medkits
        var anti = run.antibiotics
        var yodo = run.iodineTablets
        var petFood = run.petFood
        var updated = actor
        val msg: String
        val summaryLine: String

        when (item) {
            ResourceItemType.COMIDA -> {
                if (food <= 0) return log(run, ConsoleTag.SISTEMA, actor.name, "No queda Comida en el almacén.")
                food -= 1
                val mult = if (actor.roleId == RoleId.COCINERO) 1.35f else 1.0f
                val nhp = (actor.hp + (10 * mult).roundToInt()).coerceAtMost(actor.maxHp)
                val nhung = (actor.hunger + (35 * mult).roundToInt()).coerceAtMost(100)
                updated = actor.copy(hunger = nhung, hp = nhp)
                msg = "comió 1 ración (-1 Comida, +${nhung - actor.hunger} Saciedad, +${nhp - actor.hp} HP)."
                summaryLine = "Consumo: -1 Comida, +${nhp - actor.hp} HP"
            }
            ResourceItemType.AGUA -> {
                if (water <= 0) return log(run, ConsoleTag.SISTEMA, actor.name, "No queda Agua potable.")
                water -= 1
                val mult = if (actor.roleId == RoleId.COCINERO) 1.35f else 1.0f
                val nthirst = (actor.thirst + (40 * mult).roundToInt()).coerceAtMost(100)
                val nrad = (actor.radiationSv - (10 * mult).roundToInt()).coerceAtLeast(0)
                updated = actor.copy(thirst = nthirst, radiationSv = nrad)
                msg = "bebió 1 Agua (-1 Agua, +${nthirst - actor.thirst} Hidratación, -${actor.radiationSv - nrad} Sv)."
                summaryLine = "Consumo: -1 Agua, -${actor.radiationSv - nrad} Sv"
            }
            ResourceItemType.BOTIQUIN -> {
                if (med <= 0) return log(run, ConsoleTag.SISTEMA, actor.name, "No quedan Botiquines.")
                med -= 1
                val heal = if (actor.roleId == RoleId.MEDICO || actor.roleId == RoleId.QUIMICO) (60 * 1.35f).roundToInt() else 60
                val nhp = (actor.hp + heal).coerceAtMost(actor.maxHp)
                val curedWound = actor.medicalStatus.isPhysicalWound()
                val nextMed = if (curedWound) MedicalStatus.SANO else actor.medicalStatus
                val nextTurns = if (curedWound) 0 else actor.woundSeverityTurns
                updated = actor.copy(hp = nhp, medicalStatus = nextMed, woundSeverityTurns = nextTurns)
                val woundNote = if (curedWound) ", ${actor.medicalStatus.label} tratado y cerrado" else ""
                msg = "usó 1 Botiquín (-1 Botiquín, +${nhp - actor.hp} HP$woundNote)."
                summaryLine = "Consumo: -1 Botiquín, +${nhp - actor.hp} HP"
            }
            ResourceItemType.ANTIBIOTICO -> {
                if (anti <= 0) return log(run, ConsoleTag.SISTEMA, actor.name, "No quedan Antibióticos.")
                anti -= 1
                val chemBonus = if (actor.roleId == RoleId.QUIMICO || actor.roleId == RoleId.MEDICO) (10 * 1.35f).roundToInt() else 6
                val nhp = (actor.hp + chemBonus).coerceAtMost(actor.maxHp)
                val wasToxic = actor.medicalStatus.isToxicCondition()
                val nextMed = if (wasToxic) MedicalStatus.SANO else actor.medicalStatus
                val nextTurns = if (wasToxic) 0 else actor.woundSeverityTurns
                updated = actor.copy(hp = nhp, medicalStatus = nextMed, woundSeverityTurns = nextTurns)
                msg = "tomó 1 Antibiótico (-1 Antibiótico, +${nhp - actor.hp} HP)."
                summaryLine = "Consumo: -1 Antibiótico, ${nextMed.label}"
            }
            ResourceItemType.PASTILLAS_YODO -> {
                if (yodo <= 0) return log(run, ConsoleTag.SISTEMA, actor.name, "No quedan Pastillas de Yodo.")
                yodo -= 1
                val drop = 45 + actor.radiationResistance + if (actor.roleId == RoleId.QUIMICO) 15 else 0
                val nrad = (actor.radiationSv - drop).coerceAtLeast(0)
                updated = actor.copy(radiationSv = nrad)
                msg = "tomó Pastillas de Yodo (-1 Pastillas de Yodo, -${actor.radiationSv - nrad} Sv de radiación)."
                summaryLine = "Consumo: -1 Pastillas de Yodo, -${actor.radiationSv - nrad} Sv"
            }
            ResourceItemType.ALIMENTO_MASCOTA -> {
                if (petFood <= 0) return log(run, ConsoleTag.SISTEMA, actor.name, "No queda Alimento de Mascota.")
                petFood -= 1
                val nhp = (actor.hp + 20).coerceAtMost(actor.maxHp)
                updated = actor.copy(hp = nhp)
                msg = "usó Alimento de Mascota (-1 Alimento de Mascota, +${nhp - actor.hp} HP para ${actor.name})."
                summaryLine = "Consumo: -1 Alimento de Mascota, +${nhp - actor.hp} HP"
            }
            else -> return run
        }

        val isHumanDay = run.phase == GamePhase.DIA && actor.isHuman
        val next = run.copy(
            food = food, water = water, medkits = med, antibiotics = anti, iodineTablets = yodo, petFood = petFood,
            turnSummaryLines = if (isHumanDay) run.turnSummaryLines + summaryLine else run.turnSummaryLines,
            survivors = run.survivors.map { if (it.id == actorId) updated else it }
        )
        return log(next, ConsoleTag.ACCION, actor.name, msg)
    }

    /**
     * Progressive untreated injury mechanics: bleeding, trauma, fractures, and active bite infections
     * worsen each turn if the survivor was not patched up with a Botiquín or Antibiótico!
     */
    fun applyPendingWoundConsequences(run: RunSnapshot, actorId: String): RunSnapshot {
        val actor = run.survivors.firstOrNull { it.id == actorId } ?: return run
        if (actor.lifeStatus != LifeStatus.VIVO || actor.medicalStatus == MedicalStatus.SANO) return run
        val sev = actor.woundSeverityTurns + 1
        var hpLoss = 0
        var radAdd = 0
        val warningText: String

        when (actor.medicalStatus) {
            MedicalStatus.SANGRADO -> {
                hpLoss = 7 + actor.woundSeverityTurns * 3
                warningText = "La hemorragia de ${actor.name} empeora (-$hpLoss HP). Sin Botiquín perderá aún más sangre en el próximo turno."
            }
            MedicalStatus.TRAUMA -> {
                hpLoss = 4 + actor.woundSeverityTurns * 2
                warningText = "El trauma interno agota a ${actor.name} (-$hpLoss HP, ataque debilitado). Requiere Botiquín."
            }
            MedicalStatus.FRACTURA -> {
                hpLoss = 4 + actor.woundSeverityTurns
                warningText = "La fractura sin inmovilizar castiga a ${actor.name} (-$hpLoss HP, defensa reducida). Requiere Botiquín."
            }
            MedicalStatus.HERIDO -> {
                hpLoss = 5 + actor.woundSeverityTurns * 2
                warningText = "La herida abierta de ${actor.name} supura sin vendas (-$hpLoss HP). Aplica Botiquín."
            }
            MedicalStatus.ENFERMO -> {
                hpLoss = 6 + actor.woundSeverityTurns * 2
                radAdd = 4
                warningText = "La fiebre tóxica debilita a ${actor.name} (-$hpLoss HP, +$radAdd Sv). Requiere Antibiótico."
            }
            MedicalStatus.INFECCION -> {
                hpLoss = 9 + actor.woundSeverityTurns * 4
                radAdd = 6
                warningText = "¡MORDIDA SIN TRATAR! La infección avanza en ${actor.name} (-$hpLoss HP, +$radAdd Sv, daño recibido agravado ×${sev}). Necesita Antibiótico urgente."
            }
            MedicalStatus.SANO -> return run
        }

        val nhp = (actor.hp - hpLoss).coerceAtLeast(0)
        val died = nhp <= 0
        val updated = actor.copy(
            hp = nhp,
            radiationSv = (actor.radiationSv + radAdd).coerceAtMost(100),
            woundSeverityTurns = sev,
            lifeStatus = if (died) LifeStatus.MUERTO else LifeStatus.VIVO
        )
        var next = run.copy(
            survivors = run.survivors.map { if (it.id == actorId) updated else it },
            totalDeaths = run.totalDeaths + if (died) 1 else 0
        )
        next = log(next, ConsoleTag.INFECCION, actor.name, warningText)
        if (died) {
            next = log(next, ConsoleTag.MUERTE, actor.name, inflectSpanish("${actor.name} no sobrevivió a su ${actor.medicalStatus.label} sin tratar y murió en el refugio.", actor.gender))
        }
        return next
    }

    /**
     * Creates an interactive request routed sequentially to teammates.
     */
    fun createRequest(
        run: RunSnapshot,
        fromId: String,
        kind: RequestKind,
        itemType: ResourceItemType? = null,
        amount: Int = 1,
        targetId: String? = null,
        zoneId: String? = null,
        difficultyTier: Int = 1,
        customTitle: String? = null,
        customDesc: String? = null,
        riskText: String = "",
        exclusive: Boolean = true
    ): RunSnapshot {
        val from = run.survivors.firstOrNull { it.id == fromId } ?: return run
        if (kind == RequestKind.EXPEDICION_GRUPAL && from.isHuman && run.phase == GamePhase.DIA && run.mainActionTaken) {
            return log(run, ConsoleTag.SISTEMA, from.name, "Ya completaste tu acción principal en este turno.")
        }
        val safeTier = difficultyTier.coerceIn(1, 3)
        val candidates = if (targetId != null) {
            listOf(targetId).filter { cid -> cid != fromId && run.survivors.any { it.id == cid && it.lifeStatus == LifeStatus.VIVO } }
        } else {
            // Put humans first if an AI originates a request so the human sees incoming invitations promptly!
            val others = run.survivors.filter { it.id != fromId && it.lifeStatus == LifeStatus.VIVO }
            if (!from.isHuman) {
                (others.filter { it.isHuman } + others.filter { !it.isHuman }).map { it.id }
            } else {
                others.map { it.id }
            }
        }
        if (candidates.isEmpty()) {
            return log(run, ConsoleTag.SISTEMA, from.name, "No hay compañeros disponibles para responder la solicitud.")
        }
        val firstTarget = candidates.first()
        val firstTargetName = run.survivors.firstOrNull { it.id == firstTarget }?.name ?: "grupo"
        val invitedNames = candidates.mapNotNull { cid -> run.survivors.firstOrNull { it.id == cid }?.name }.joinToString(", ")
        val zone = GameCatalog.zoneById(zoneId.orEmpty())
        val reqAmount = if (itemType == ResourceItemType.MUNICION && amount <= 1) 4 else amount
        val title = customTitle ?: when (kind) {
            RequestKind.ARTICULO -> if (itemType == ResourceItemType.MUNICION) {
                "${from.name} pide +$reqAmount Munición"
            } else "${from.name} pide ${itemType?.label ?: "ayuda"}"
            RequestKind.EXPEDICION_GRUPAL -> "${from.name} invita a ${zone.name} (Nv.$safeTier)"
            RequestKind.RESCATE_SECUESTRO -> inflectSpanish("¡RESCATE! ${from.name} fue {SECUESTRADO_A}", from.gender)
            RequestKind.AYUDA_EVENTO -> "${from.name} solicita apoyo"
        }
        val desc = customDesc ?: when (kind) {
            RequestKind.ARTICULO -> {
                val medDetail = if (from.medicalStatus != MedicalStatus.SANO) " (sufre ${from.medicalStatus.label} y empeorará sin ayuda)" else ""
                val extra = if (itemType == ResourceItemType.MUNICION) " (de tu reserva individual de Munición)" else ""
                "Necesita $reqAmount× ${itemType?.label ?: "recurso"}$extra$medDetail."
            }
            RequestKind.EXPEDICION_GRUPAL -> "Incursión Nivel $safeTier en ${zone.name}. Unirse suma +${6 + safeTier} Afinidad, reduce secuestro y multiplica el botín."
            RequestKind.RESCATE_SECUESTRO -> inflectSpanish("Asaltantes retienen a ${from.name}. Si nadie acude a rescatarl{OA}, morirá.", from.gender)
            RequestKind.AYUDA_EVENTO -> "Aceptar comparte el riesgo pero mejora el resultado."
        }
        val computedRisk = riskText.ifBlank {
            if (kind == RequestKind.EXPEDICION_GRUPAL) {
                "Zona ${"★".repeat(zone.danger)} · Amenaza Nv.$safeTier · Secuestro ~${zone.kidnapChancePct}%"
            } else ""
        }
        val req = PendingRequest(
            id = "req_${UUID.randomUUID().toString().take(7)}",
            kind = kind,
            fromId = fromId,
            fromName = from.name,
            title = title,
            description = desc,
            itemType = itemType,
            amount = reqAmount,
            zoneId = zoneId,
            difficultyTier = safeTier,
            exclusive = exclusive,
            candidateQueue = candidates,
            currentTargetId = firstTarget,
            riskText = computedRisk,
            createdNight = run.nightNumber
        )
        val lockHumanAction = kind == RequestKind.EXPEDICION_GRUPAL && from.isHuman && run.phase == GamePhase.DIA
        val next = run.copy(
            pendingRequests = listOf(req) + run.pendingRequests,
            mainActionTaken = if (lockHumanAction) true else run.mainActionTaken,
            dayStage = if (lockHumanAction) DayStage.CIERRE else run.dayStage,
            turnSummaryLines = if (lockHumanAction) {
                run.turnSummaryLines + "Invitación grupal enviada a $invitedNames: ${zone.name} Nv.$safeTier"
            } else run.turnSummaryLines
        )
        val logMsg = if (kind == RequestKind.EXPEDICION_GRUPAL) {
            "Invitación grupal enviada a: $invitedNames (${candidates.size} compañeros) · Consultando a $firstTargetName."
        } else {
            "$title → consultando a $firstTargetName (${candidates.size} en cola)."
        }
        return log(
            next,
            if (kind == RequestKind.RESCATE_SECUESTRO) ConsoleTag.SECUESTRO else ConsoleTag.PETICION,
            from.name,
            logMsg
        )
    }

    /**
     * Pairwise Affinity & Discord directly govern AI willingness to help:
     * Critical Discord (<= -35) causes outright refusal!
     */
    fun decideAiRequestResponse(
        run: RunSnapshot,
        req: PendingRequest,
        responderId: String,
        random: Random = Random.Default
    ): Boolean {
        val responder = run.survivors.firstOrNull { it.id == responderId } ?: return false
        if (responder.isHuman || responder.lifeStatus != LifeStatus.VIVO || responderId == req.fromId) return false
        val pairAff = getAffinity(run, responderId, req.fromId)
        if (pairAff <= CRITICAL_DISCORD_THRESHOLD) {
            return false
        }

        val hpRatio = if (responder.maxHp > 0) responder.hp.toFloat() / responder.maxHp else 1f
        val requester = run.survivors.firstOrNull { it.id == req.fromId }

        return when (req.kind) {
            RequestKind.RESCATE_SECUESTRO -> {
                var chance = 64 + pairAff / 2
                if (hpRatio < 0.35f) chance -= 22
                if (responder.medicalStatus.isToxicCondition()) chance -= 16
                if (responder.radiationSv >= 70) chance -= 14
                random.nextInt(100) < chance.coerceIn(15, 95)
            }
            RequestKind.EXPEDICION_GRUPAL -> {
                val danger = GameCatalog.zoneById(req.zoneId.orEmpty()).danger
                var chance = 56 + pairAff / 2 - (danger - 1) * 6 - (req.difficultyTier - 1) * 5
                if (hpRatio < 0.45f) chance -= 22
                if (responder.medicalStatus.isPhysicalWound()) chance -= 14
                if (responder.medicalStatus.isToxicCondition()) chance -= 24
                if (responder.radiationSv >= 65) chance -= 18
                if (responder.roleId == RoleId.EXPLORADOR || responder.roleId == RoleId.SAQUEADOR || responder.roleId == RoleId.ATLETA || responder.roleId == RoleId.VIGILANTE) chance += 12
                random.nextInt(100) < chance.coerceIn(12, 92)
            }
            RequestKind.ARTICULO, RequestKind.AYUDA_EVENTO -> {
                val item = req.itemType ?: ResourceItemType.BOTIQUIN
                val hasStock = when (item) {
                    ResourceItemType.COMIDA -> run.food >= req.amount
                    ResourceItemType.AGUA -> run.water >= req.amount
                    ResourceItemType.MUNICION -> responder.ammo >= maxOf(2, req.amount)
                    ResourceItemType.CHATARRA -> run.sharedScrap >= req.amount
                    ResourceItemType.BOTIQUIN -> run.medkits >= req.amount
                    ResourceItemType.ANTIBIOTICO -> run.antibiotics >= req.amount
                    ResourceItemType.PASTILLAS_YODO -> run.iodineTablets >= req.amount
                    ResourceItemType.ALIMENTO_MASCOTA -> run.petFood >= req.amount
                }
                if (!hasStock) return false
                var chance = 62 + pairAff / 2
                if (requester != null && (requester.medicalStatus != MedicalStatus.SANO || requester.hp < requester.maxHp * 0.5f)) {
                    chance += 16
                }
                if (item == ResourceItemType.MUNICION && responder.ammo >= 8) chance += 15
                if (responder.radiationSv >= 75) chance -= 12
                random.nextInt(100) < chance.coerceIn(18, 95)
            }
        }
    }

    fun respondToRequest(
        run: RunSnapshot,
        responderId: String,
        requestId: String,
        accept: Boolean,
        random: Random = Random.Default
    ): TurnResult {
        val req = run.pendingRequests.firstOrNull { it.id == requestId && !it.resolved } ?: return TurnResult(run)
        if (responderId == req.fromId) return TurnResult(run)
        if (req.currentTargetId != null && req.currentTargetId != responderId) return TurnResult(run)
        val responder = run.survivors.firstOrNull { it.id == responderId } ?: return TurnResult(run)
        var cur = run

        if (accept) {
            val affGain = if (req.kind == RequestKind.RESCATE_SECUESTRO) 14 else 8
            cur = adjustAffinity(cur, responderId, req.fromId, affGain)
            cur = cur.copy(
                survivors = cur.survivors.map { s ->
                    if (s.id == responderId) s.copy(trustScore = (s.trustScore + 6).coerceAtMost(100)) else s
                }
            )
            when (req.kind) {
                RequestKind.ARTICULO, RequestKind.AYUDA_EVENTO -> {
                    val item = req.itemType ?: ResourceItemType.BOTIQUIN
                    if (item == ResourceItemType.MUNICION) {
                        val freshResponder = cur.survivors.firstOrNull { it.id == responderId } ?: responder
                        val transfer = minOf(req.amount.coerceAtLeast(1), freshResponder.ammo)
                        if (transfer <= 0) {
                            cur = log(cur, ConsoleTag.RECHAZADA, responder.name, "quiso prestar Munición a ${req.fromName}, pero no tiene balas propias.")
                        } else {
                            cur = cur.copy(
                                survivors = cur.survivors.map { s ->
                                    when (s.id) {
                                        responderId -> s.copy(ammo = (s.ammo - transfer).coerceAtLeast(0))
                                        req.fromId -> s.copy(ammo = s.ammo + transfer)
                                        else -> s
                                    }
                                }
                            )
                            cur = syncRunAmmoDisplay(cur)
                            cur = log(
                                cur,
                                ConsoleTag.ACEPTADA,
                                responder.name,
                                "transfirió +$transfer Munición de su reserva a ${req.fromName} (-$transfer Munición propia, +$affGain Afinidad con ${req.fromName}, +5 XP).",
                                tone = "GAIN"
                            )
                        }
                    } else {
                        val hasStock = when (item) {
                            ResourceItemType.COMIDA -> cur.food >= req.amount
                            ResourceItemType.AGUA -> cur.water >= req.amount
                            ResourceItemType.CHATARRA -> cur.sharedScrap >= req.amount
                            ResourceItemType.BOTIQUIN -> cur.medkits >= req.amount
                            ResourceItemType.ANTIBIOTICO -> cur.antibiotics >= req.amount
                            ResourceItemType.PASTILLAS_YODO -> cur.iodineTablets >= req.amount
                            ResourceItemType.ALIMENTO_MASCOTA -> cur.petFood >= req.amount
                            ResourceItemType.MUNICION -> false
                        }
                        if (!hasStock) {
                            cur = log(cur, ConsoleTag.RECHAZADA, responder.name, "quiso ayudar a ${req.fromName}, pero no queda ${item.label}.")
                        } else {
                            cur = useConsumable(cur, req.fromId, item)
                            cur = log(
                                cur,
                                ConsoleTag.ACEPTADA,
                                responder.name,
                                "aceptó ayudar a ${req.fromName} con ${item.label} (+$affGain Afinidad con ${req.fromName}, +5 XP)."
                            )
                        }
                    }
                    val nextReqs = cur.pendingRequests.map { if (it.id == req.id) it.copy(resolved = true, acceptedIds = it.acceptedIds + responderId) else it }
                    val summary = if (responder.isHuman && cur.phase == GamePhase.DIA) {
                        cur.turnSummaryLines + "Ayudaste a ${req.fromName}: +$affGain Afinidad, +5 XP"
                    } else cur.turnSummaryLines
                    return TurnResult(cur.copy(pendingRequests = nextReqs, turnSummaryLines = summary), LootOutcome(xpGain = 5))
                }
                RequestKind.EXPEDICION_GRUPAL -> {
                    val accepted = (req.acceptedIds + responderId).distinct()
                    val remaining = req.candidateQueue.filterNot { it == responderId || it in accepted || it in req.rejectedIds }
                    cur = log(
                        cur,
                        ConsoleTag.ACEPTADA,
                        responder.name,
                        "se suma a la expedición de ${req.fromName} (${accepted.size + 1} en grupo, +$affGain Afinidad)."
                    )
                    // Invite ALL living survivors in candidateQueue without capping at 3!
                    if (remaining.isEmpty()) {
                        val zone = GameCatalog.zoneById(req.zoneId ?: "residencial")
                        val nextReqs = cur.pendingRequests.map { if (it.id == req.id) it.copy(resolved = true, acceptedIds = accepted) else it }
                        val teamIds = (listOf(req.fromId) + accepted).distinct()
                        val hasHumanInTeam = cur.survivors.any { it.id in teamIds && it.isHuman && it.lifeStatus == LifeStatus.VIVO }
                        return if (hasHumanInTeam) {
                            TurnResult(
                                startExpeditionCombat(
                                    cur.copy(pendingRequests = nextReqs),
                                    zone = zone,
                                    participantIds = teamIds,
                                    soloMode = false,
                                    difficultyTier = req.difficultyTier.coerceIn(1, 3),
                                    bypassActionLock = true
                                )
                            )
                        } else {
                            resolveExpedition(
                                cur.copy(pendingRequests = nextReqs),
                                zone = zone,
                                participantIds = teamIds,
                                soloMode = false,
                                difficultyTier = req.difficultyTier.coerceIn(1, 3),
                                bypassActionLock = true,
                                random = random
                            )
                        }
                    } else {
                        val nextTarget = remaining.first()
                        val nextReqs = cur.pendingRequests.map {
                            if (it.id == req.id) it.copy(acceptedIds = accepted, currentTargetId = nextTarget) else it
                        }
                        return TurnResult(cur.copy(pendingRequests = nextReqs))
                    }
                }
                RequestKind.RESCATE_SECUESTRO -> {
                    val accepted = (req.acceptedIds + responderId).distinct()
                    val remaining = req.candidateQueue.filterNot { it == responderId || it in accepted || it in req.rejectedIds }
                    cur = log(cur, ConsoleTag.ACEPTADA, responder.name, "¡Se une al rescate de ${req.fromName} (+$affGain Afinidad)!")
                    if (remaining.isEmpty()) {
                        val nextReqs = cur.pendingRequests.map { if (it.id == req.id) it.copy(resolved = true, acceptedIds = accepted) else it }
                        return resolveRescueMission(cur.copy(pendingRequests = nextReqs), req.fromId, accepted, random)
                    } else {
                        val nextTarget = remaining.first()
                        val nextReqs = cur.pendingRequests.map {
                            if (it.id == req.id) it.copy(acceptedIds = accepted, currentTargetId = nextTarget) else it
                        }
                        return TurnResult(cur.copy(pendingRequests = nextReqs))
                    }
                }
            }
        } else {
            val pairAffBefore = getAffinity(cur, responderId, req.fromId)
            val affDrop = if (req.kind == RequestKind.RESCATE_SECUESTRO) -18 else -10
            cur = adjustAffinity(cur, responderId, req.fromId, affDrop)
            val rejected = (req.rejectedIds + responderId).distinct()
            val remaining = req.candidateQueue.filterNot { it in rejected || it in req.acceptedIds }
            cur = cur.copy(
                survivors = cur.survivors.map { s ->
                    when (s.id) {
                        responderId -> s.copy(trustScore = (s.trustScore - 7).coerceAtLeast(0))
                        else -> s
                    }
                }
            )
            val hostileReason = if (!responder.isHuman && pairAffBefore <= CRITICAL_DISCORD_THRESHOLD) {
                " por discordia crítica ($pairAffBefore)"
            } else ""
            if (remaining.isNotEmpty()) {
                val nextTargetId = remaining.first()
                val nextName = cur.survivors.firstOrNull { it.id == nextTargetId }?.name ?: "?"
                cur = log(
                    cur,
                    ConsoleTag.RECHAZADA,
                    responder.name,
                    "rechazó ayudar a ${req.fromName}$hostileReason ($affDrop Afinidad). Pasa a $nextName."
                )
                val nextReqs = cur.pendingRequests.map {
                    if (it.id == req.id) it.copy(rejectedIds = rejected, currentTargetId = nextTargetId) else it
                }
                return TurnResult(cur.copy(pendingRequests = nextReqs))
            } else {
                cur = log(
                    cur,
                    ConsoleTag.RECHAZADA,
                    responder.name,
                    "rechazó ayudar a ${req.fromName}$hostileReason ($affDrop Afinidad)."
                )
                val nextReqs = cur.pendingRequests.map { if (it.id == req.id) it.copy(resolved = true, rejectedIds = rejected) else it }
                cur = cur.copy(pendingRequests = nextReqs)
                return when (req.kind) {
                    RequestKind.EXPEDICION_GRUPAL -> {
                        val zone = GameCatalog.zoneById(req.zoneId ?: "residencial")
                        val teamIds = if (req.acceptedIds.isNotEmpty()) {
                            (listOf(req.fromId) + req.acceptedIds).distinct()
                        } else {
                            listOf(req.fromId)
                        }
                        val solo = req.acceptedIds.isEmpty()
                        val hasHumanInTeam = cur.survivors.any { it.id in teamIds && it.isHuman && it.lifeStatus == LifeStatus.VIVO }
                        if (!solo) {
                            cur = log(cur, ConsoleTag.SISTEMA, req.fromName, "Sale en grupo (${teamIds.size}) hacia ${zone.name} Nv.${req.difficultyTier.coerceIn(1, 3)}.")
                        } else {
                            cur = log(cur, ConsoleTag.RECHAZADA, req.fromName, "Nadie quiso acompañarlo$hostileReason. ¡Sale SOLO hacia ${zone.name} Nv.${req.difficultyTier.coerceIn(1, 3)}!")
                        }
                        if (hasHumanInTeam) {
                            TurnResult(
                                startExpeditionCombat(
                                    cur,
                                    zone,
                                    teamIds,
                                    soloMode = solo,
                                    difficultyTier = req.difficultyTier.coerceIn(1, 3),
                                    bypassActionLock = true
                                )
                            )
                        } else {
                            resolveExpedition(cur, zone, teamIds, soloMode = solo, difficultyTier = req.difficultyTier.coerceIn(1, 3), bypassActionLock = true, random = random)
                        }
                    }
                    RequestKind.RESCATE_SECUESTRO -> {
                        if (req.acceptedIds.isNotEmpty()) {
                            resolveRescueMission(cur, req.fromId, req.acceptedIds, random)
                        } else {
                            val nextSurv = cur.survivors.map {
                                if (it.id == req.fromId) it.copy(hp = 0, lifeStatus = LifeStatus.MUERTO) else it
                            }
                            cur = cur.copy(survivors = nextSurv, totalDeaths = cur.totalDeaths + 1)
                            cur = log(cur, ConsoleTag.MUERTE, req.fromName, "Nadie acudió al rescate$hostileReason. ${req.fromName} ha MUERTO definitivamente.")
                            TurnResult(cur, LootOutcome(killedById = req.fromId))
                        }
                    }
                    else -> {
                        cur = log(cur, ConsoleTag.RECHAZADA, req.fromName, "Nadie aceptó ayudar ($affDrop Afinidad). ${req.fromName} asume el costo solo.")
                        TurnResult(cur)
                    }
                }
            }
        }
    }

    /**
     * Resolves an expedition across 10 zones × 5 exponential Difficulty Tiers (1..5):
     * - Tier 1: meager loot (0.65x), low damage on Tier 1 zones, rare gear scarce.
     * - Tiers 2–5: exponential loot (up to 3.3x), guaranteed combat/hazard damage, heavy ammo burn,
     *   elevated infection & kidnapping danger!
     * - Logs exact numeric HP loss, ammo cost, loot, XP, and group affinity gains.
     */
    fun resolveExpedition(
        run: RunSnapshot,
        zone: ExpeditionZoneState,
        participantIds: List<String>,
        soloMode: Boolean,
        difficultyTier: Int = 1,
        bypassActionLock: Boolean = false,
        random: Random = Random.Default,
        profileLuck: Int = 0,
        allowPetOfferNight: Int = 1,
        hasPetAlready: Boolean = false
    ): TurnResult {
        val tier = difficultyTier.coerceIn(1, 3)
        val team = run.survivors.filter { it.id in participantIds && it.lifeStatus == LifeStatus.VIVO }
        if (team.isEmpty()) return TurnResult(run)
        val leader = team.first()
        if (!bypassActionLock && run.phase == GamePhase.DIA && leader.isHuman && run.mainActionTaken) {
            return TurnResult(log(run, ConsoleTag.SISTEMA, leader.name, "Ya completaste tu acción principal en este turno."))
        }

        val ammoSpent = if (leader.isMelee) 0 else minOf(leader.ammo, 2 + tier * 2)

        var cur = run.copy(
            survivors = run.survivors.map { s ->
                if (s.id == leader.id) s.copy(turnActionDone = true, ammo = (s.ammo - ammoSpent).coerceAtLeast(0)) else s
            }
        )
        cur = syncRunAmmoDisplay(cur)

        val microScenes = LocalEventDeck.generateExplorationMicroScenes(zone, tier, team, random)
        microScenes.forEach { sceneLine ->
            cur = log(cur, ConsoleTag.HISTORIA, zone.name.uppercase(), sceneLine)
        }

        val avgPower = team.map { it.attack + it.defense }.average().toFloat()
        val hasExplorador = team.any { it.roleId == RoleId.EXPLORADOR }
        val hasSaqueador = team.any { it.roleId == RoleId.SAQUEADOR }
        val hasRadio = team.any { it.roleId == RoleId.RADIO }
        val luckBonus = profileLuck + team.sumOf { it.petBonusLoot } / 4 + if (soloMode && hasSaqueador) 15 else 0
        val tierLootMult = when (tier) {
            1 -> 0.85f
            2 -> 1.45f
            else -> 2.35f
        }
        val modeMult = if (soloMode) 1.25f else 1.0f + (team.size - 1) * 0.25f
        val lootMult = tierLootMult * modeMult * if (hasExplorador) 1.25f else 1.0f

        val ambushChance = (zone.danger * 9 + tier * 10 + if (soloMode) 14 else -team.size * 5) - (avgPower / 7).roundToInt()
        val ambushHit = random.nextInt(100) < ambushChance.coerceIn(10, 88)
        val kidnapBase = if (soloMode) {
            (zone.kidnapChancePct + (tier - 1) * 4).coerceAtMost(45)
        } else {
            ((zone.kidnapChancePct + (tier - 1) * 3) / (team.size + 1)).coerceAtLeast(3)
        }
        val kidnapChance = if (hasExplorador) (kidnapBase * 0.65f).roundToInt().coerceAtLeast(2) else kidnapBase

        if (random.nextInt(100) < kidnapChance && cur.livingSurvivors().size > 1) {
            val victim = leader
            cur = cur.copy(
                mainActionTaken = if (leader.isHuman) true else cur.mainActionTaken,
                dayStage = if (leader.isHuman) DayStage.CIERRE else cur.dayStage,
                turnSummaryLines = if (leader.isHuman) cur.turnSummaryLines + "Secuestro en ${zone.name} Nv.$tier: -$ammoSpent Munición" else cur.turnSummaryLines,
                survivors = cur.survivors.map {
                    if (it.id == victim.id) it.copy(lifeStatus = LifeStatus.SECUESTRADO, kidnappedNight = cur.nightNumber, radiationSv = (it.radiationSv + 12).coerceAtMost(100)) else it
                }
            )
            cur = log(
                cur,
                ConsoleTag.SECUESTRO,
                victim.name,
                inflectSpanish("¡EMBOSCADA EN ${zone.name.uppercase()} Nv.$tier! Secuestraron a ${victim.name} (-$ammoSpent Munición, +12 Sv).", victim.gender),
                tone = "LOSS"
            )
            cur = createRequest(
                run = cur,
                fromId = victim.id,
                kind = RequestKind.RESCATE_SECUESTRO,
                zoneId = zone.id,
                difficultyTier = tier,
                exclusive = false,
                customTitle = "¡RESCATAR A ${victim.name.uppercase()}!",
                customDesc = inflectSpanish("Retenid{OA} por asaltantes en ${zone.name} (Nv.$tier). Acudir arriesga heridas graves o muerte.", victim.gender),
                riskText = "Amenaza Nv.$tier · Peligro ${"★".repeat(zone.danger)} · Muerte posible si nadie ayuda"
            )
            return TurnResult(cur)
        }

        val scaleByTeam = 0.60f + 0.40f * team.size
        val expHostiles = ((4 + zone.danger * 2 + tier * 2 + cur.nightNumber / 5) * scaleByTeam).roundToInt().coerceAtLeast(3)
        val expRunners = (expHostiles * 0.28f).roundToInt().coerceAtLeast(1)
        val expMutants = (expHostiles * 0.22f).roundToInt().coerceAtLeast(0)
        val expNormals = (expHostiles - expRunners - expMutants).coerceAtLeast(1)
        val avgTeamAtk = team.map { it.attack }.average().toFloat()
        val kills120m = ((avgTeamAtk / 14f) * team.size * (if (ammoSpent > 0) 1.25f else 0.7f)).roundToInt().coerceIn(1, expHostiles)
        val remAfter120m = (expHostiles - kills120m).coerceAtLeast(0)
        val killsClose = ((avgTeamAtk / 15f) * team.size).roundToInt().coerceIn(0, remAfter120m)
        val remClose = (remAfter120m - killsClose).coerceAtLeast(0)

        cur = log(
            cur,
            ConsoleTag.COMBATE,
            zone.name.uppercase(),
            "Enemigos (grupo de ${team.size}): $expHostiles hostiles ($expNormals caminantes, $expRunners corredores, $expMutants irradiados) a 120m."
        )
        cur = log(
            cur,
            ConsoleTag.COMBATE,
            zone.name.uppercase(),
            "Ronda 1 · 120m: disparo (${leader.weaponName}) → -$ammoSpent Munición · ¡$kills120m abatidos!"
        )
        if (remAfter120m > 0) {
            cur = log(
                cur,
                ConsoleTag.COMBATE,
                zone.name.uppercase(),
                "Ronda 2 · 30m: golpe (${leader.secondaryWeaponName}) → ¡$killsClose abatidos!${if (remClose > 0) " ($remClose llegan al contacto)." else " Zona despejada."}"
            )
        }

        val foodGain = if (zone.foodWaterWeight > 0) ((1 + random.nextInt(zone.foodWaterWeight + 1)) * lootMult * 0.65f).roundToInt() else 0
        val waterGain = if (zone.foodWaterWeight > 0) ((1 + random.nextInt(zone.foodWaterWeight + 1)) * lootMult * 0.65f).roundToInt() else 0
        val medGain = if (random.nextInt(10) < zone.medWeight) maxOf(1, ((0.6f + tier * 0.4f) * (if (zone.medWeight >= 6) 1.25f else 0.85f)).roundToInt()) else 0
        val antiGain = if (zone.id == "farmacia" || random.nextInt(12) < zone.medWeight) {
            maxOf(if (zone.id == "farmacia" || tier >= 3) 1 else 0, ((tier * 0.4f) + if (zone.id == "farmacia") 0.8f else 0f).roundToInt())
        } else 0
        val iodineGain = if (random.nextInt(10) < zone.stressItemWeight || zone.id == "farmacia") maxOf(1, (tier * 0.55f).roundToInt()) else 0
        val petFoodGain = if (zone.id == "tienda_mascotas" || random.nextInt(10) < 3) maxOf(1, (tier * 0.6f).roundToInt()) else 0
        val scrapBase = ((5 + zone.energyScrapWeight * 2 + random.nextInt(6)) * lootMult).roundToInt()
        val scrapGain = if (hasSaqueador) (scrapBase * 1.35f).roundToInt() else scrapBase
        val ammoGain = ((zone.ammoWeight * 1.25f + random.nextInt(4)) * lootMult).roundToInt()

        var weaponDropId: String? = null
        var weaponRarity: ItemRarity? = null
        var armorDropId: String? = null
        var armorRarity: ItemRarity? = null
        var petOffer: PendingPetOffer? = null

        val effectiveGearDanger = ((zone.danger + tier) / 2.0f).roundToInt().coerceIn(1, 5)
        val tierDropFactor = 1.0f + (tier - 1) * 0.12f
        val weaponChance = ((zone.weaponDropPct * tierDropFactor).roundToInt() + luckBonus / 2).coerceAtMost(98)
        val armorChance = ((zone.armorDropPct * tierDropFactor).roundToInt() + luckBonus / 2).coerceAtMost(98)
        if (random.nextInt(100) < weaponChance) {
            weaponDropId = GameCatalog.pickThematicWeapon(zone.lootTheme, effectiveGearDanger, random).id
            weaponRarity = ProfileProgression.rollRarity(effectiveGearDanger, profileLuck, random)
        }
        if (random.nextInt(100) < armorChance) {
            armorDropId = GameCatalog.pickThematicArmor(zone.lootTheme, effectiveGearDanger, random).id
            armorRarity = ProfileProgression.rollRarity(effectiveGearDanger, profileLuck, random)
        }
        if (!hasPetAlready && cur.nightNumber >= allowPetOfferNight && random.nextInt(100) < 35) {
            petOffer = ProfileProgression.rollPetOffer(cur.nightNumber, profileLuck, random)
        }

        // Deep realistic combat, radiation & injury simulation per survivor
        val dmgReports = mutableListOf<String>()
        val narrativeWounds = mutableListOf<String>()
        val survivorsAfter = cur.survivors.map { s ->
            if (s.id !in participantIds || s.lifeStatus != LifeStatus.VIVO) return@map s
            val expRisk = (zone.danger * 4.0f + (tier * tier) * 2.1f + remClose * 0.9f).roundToInt()
            val guaranteedFloor = if (tier == 1 && zone.danger == 1) 3 else (zone.danger * 3 + (tier - 1) * 5).coerceAtLeast(5)
            val ambushExtra = if (ambushHit) (zone.danger * 5 + tier * 6 + random.nextInt(10)) else random.nextInt(4 + tier * 2)
            val untreatedAmp = s.woundSeverityTurns * 5 + if (s.medicalStatus == MedicalStatus.INFECCION) 6 else 0
            val fracPenalty = if (s.medicalStatus == MedicalStatus.FRACTURA) 4 else 0
            val rawDmg = (expRisk + ambushExtra + untreatedAmp - (s.defense - fracPenalty) / 2).coerceAtLeast(guaranteedFloor)
            val nhp = (s.hp - rawDmg).coerceAtLeast(0)

            val biteBase = zone.danger * 4 + tier * 4 + (if (zone.id == "hospital") 8 else 0) + (if (ambushHit) 10 else 0) - when (s.roleId) {
                RoleId.BOMBERO -> 9
                RoleId.ATLETA -> 6
                RoleId.QUIMICO -> 5
                else -> 0
            }
            val gotBittenInfected = random.nextInt(100) < biteBase.coerceIn(4, 58) && (ambushHit || tier >= 2 || zone.id == "hospital")
            val woundRoll = random.nextInt(100)
            val newInjury: MedicalStatus = when {
                gotBittenInfected -> MedicalStatus.INFECCION
                s.medicalStatus != MedicalStatus.SANO -> s.medicalStatus
                ambushHit || rawDmg >= 14 || tier >= 2 -> when {
                    zone.id == "armeria" || zone.id == "base_militar" ->
                        if (woundRoll < 55) MedicalStatus.SANGRADO else MedicalStatus.TRAUMA
                    woundRoll < 42 -> MedicalStatus.SANGRADO
                    woundRoll < 74 -> MedicalStatus.TRAUMA
                    else -> MedicalStatus.FRACTURA
                }
                else -> s.medicalStatus
            }

            val radRaw = zone.danger * 4 + tier * 3 + (if (ambushHit) 5 else 0)
            val radMult = if (s.roleId == RoleId.QUIMICO) 0.65f else 1.0f
            val radAdd = (((radRaw - s.radiationResistance / 2) * radMult).roundToInt()).coerceAtLeast(1)
            val nRad = (s.radiationSv + radAdd).coerceAtMost(100)
            val radDmg = if (nRad >= 85) 8 else if (nRad >= 65) 4 else 0
            val finalHp = (nhp - radDmg).coerceAtLeast(0)

            val injuryStory = when {
                gotBittenInfected -> "${s.name} recibió una mordida (-$rawDmg HP, +$radAdd Sv → INFECCIÓN, requiere Antibiótico)"
                newInjury != s.medicalStatus && newInjury == MedicalStatus.SANGRADO -> "${s.name} sufrió un corte profundo (-$rawDmg HP, +$radAdd Sv → SANGRADO, requiere Botiquín)"
                newInjury != s.medicalStatus && newInjury == MedicalStatus.TRAUMA -> "${s.name} recibió un golpe brutal (-$rawDmg HP, +$radAdd Sv → TRAUMA, requiere Botiquín)"
                newInjury != s.medicalStatus && newInjury == MedicalStatus.FRACTURA -> "${s.name} sufrió una torcedura grave (-$rawDmg HP, +$radAdd Sv → FRACTURA, requiere Botiquín)"
                else -> "${s.name}: -$rawDmg HP, +$radAdd Sv"
            }
            narrativeWounds.add(injuryStory)
            dmgReports.add("${s.name}: -${s.hp - finalHp} HP, +$radAdd Sv${if (newInjury != MedicalStatus.SANO) " (${newInjury.label})" else ""}")

            val fatigueMult = if (s.roleId == RoleId.ATLETA) 0.70f else 1.0f
            val hungerLoss = ((9 + tier) * fatigueMult).roundToInt()
            val thirstLoss = ((11 + tier) * fatigueMult).roundToInt()
            val perMemberAmmo = if (ammoGain > 0 && finalHp > 0) maxOf(1, (ammoGain.toFloat() / team.size).roundToInt()) else 0

            s.copy(
                hp = finalHp,
                ammo = s.ammo + perMemberAmmo,
                hunger = (s.hunger - hungerLoss).coerceAtLeast(0),
                thirst = (s.thirst - thirstLoss).coerceAtLeast(0),
                radiationSv = nRad,
                medicalStatus = newInjury,
                woundSeverityTurns = if (newInjury != MedicalStatus.SANO) maxOf(1, s.woundSeverityTurns) else 0,
                lifeStatus = if (finalHp <= 0) LifeStatus.MUERTO else LifeStatus.VIVO
            )
        }

        val diedNow = survivorsAfter.count { it.lifeStatus == LifeStatus.MUERTO } - cur.survivors.count { it.lifeStatus == LifeStatus.MUERTO }

        cur = cur.copy(
            food = cur.food + foodGain,
            water = cur.water + waterGain,
            sharedScrap = cur.sharedScrap + scrapGain,
            medkits = cur.medkits + medGain,
            antibiotics = cur.antibiotics + antiGain,
            iodineTablets = cur.iodineTablets + iodineGain,
            petFood = cur.petFood + petFoodGain,
            survivors = survivorsAfter,
            totalDeaths = cur.totalDeaths + diedNow.coerceAtLeast(0)
        )
        cur = syncRunAmmoDisplay(cur)

        val groupAffBoost = if (!soloMode && team.size >= 2) 6 + tier else 0
        if (groupAffBoost > 0) {
            for (i in team.indices) {
                for (j in i + 1 until team.size) {
                    cur = adjustAffinity(cur, team[i].id, team[j].id, groupAffBoost)
                }
            }
        }

        val baseXpGain = 14 + zone.danger * 6 + tier * 8 + if (soloMode) 8 else 0
        val xpGain = if (hasRadio) (baseXpGain * 1.15f).roundToInt() else baseXpGain
        val totalHpLost = team.sumOf { before ->
            val after = survivorsAfter.firstOrNull { it.id == before.id }
            (before.hp - (after?.hp ?: before.hp)).coerceAtLeast(0)
        }
        val gainList = buildList {
            if (scrapGain > 0) add("+$scrapGain Chatarra")
            if (ammoGain > 0) add("+$ammoGain Munición")
            if (foodGain > 0) add("+$foodGain Comida")
            if (waterGain > 0) add("+$waterGain Agua")
            if (medGain > 0) add("+$medGain Botiquín")
            if (antiGain > 0) add("+$antiGain Antibiótico")
            if (iodineGain > 0) add("+$iodineGain Pastillas de Yodo")
            if (petFoodGain > 0) add("+$petFoodGain Alimento de Mascota")
            if (weaponDropId != null) add("ARMA: ${GameCatalog.weaponById(weaponDropId).name} (${weaponRarity?.label})")
            if (armorDropId != null) add("EQUIPO: ${GameCatalog.armorById(armorDropId).name} (${armorRarity?.label})")
            if (groupAffBoost > 0) add("+$groupAffBoost Afinidad")
            add("+$xpGain XP")
        }
        val lossList = buildList {
            if (ammoSpent > 0) add("-$ammoSpent Munición")
            if (totalHpLost > 0) add("-$totalHpLost HP grupo")
            if (narrativeWounds.isNotEmpty()) add(narrativeWounds.joinToString(" · "))
        }
        cur = logColorSummary(
            cur,
            "RESUMEN EXPEDICIÓN · ${zone.name.uppercase()} Nv.$tier",
            gainList,
            lossList,
            listOf("Munición" to (ammoGain - ammoSpent), "Chatarra" to scrapGain, "HP" to -totalHpLost)
        )
        if (petOffer != null) {
            cur = log(cur, ConsoleTag.MASCOTA, leader.name, "¡Encontró una mascota perdida: ${petOffer.species.speciesName} (${petOffer.rarity.label})! Revisa Ficha.", tone = "GAIN")
        }
        if (diedNow > 0) {
            cur = log(cur, ConsoleTag.MUERTE, "BÚNKER", "¡$diedNow sobreviviente(s) murieron en ${zone.name} Nv.$tier!", tone = "LOSS")
        }

        return TurnResult(
            cur,
            LootOutcome(
                weaponId = weaponDropId,
                weaponRarity = weaponRarity,
                armorId = armorDropId,
                armorRarity = armorRarity,
                foundPetOffer = petOffer,
                xpGain = xpGain,
                personalScrapGain = 0
            )
        )
    }

    /**
     * Inicia un combate táctico interactivo de expedición (idéntico al combate nocturno, con distancia y 2 armas).
     */
    fun startExpeditionCombat(
        run: RunSnapshot,
        zone: ExpeditionZoneState,
        participantIds: List<String>,
        soloMode: Boolean,
        difficultyTier: Int = 1,
        bypassActionLock: Boolean = false
    ): RunSnapshot {
        val tier = difficultyTier.coerceIn(1, 3)
        val team = run.survivors.filter { it.id in participantIds && it.lifeStatus == LifeStatus.VIVO }
        if (team.isEmpty()) return run
        val leader = team.first()
        if (!bypassActionLock && run.phase == GamePhase.DIA && leader.isHuman && run.mainActionTaken) {
            return log(run, ConsoleTag.SISTEMA, leader.name, "Ya completaste tu acción principal en este turno.")
        }
        val specialistLabel = when (zone.id) {
            "base_militar" -> "Militares"
            "armeria" -> "Saqueadores"
            "hospital", "farmacia" -> "Ácidos"
            else -> "Irradiados"
        }
        // Calibrated for 3 difficulty tiers: Nv.1 Fácil, Nv.2 Difícil, Nv.3 Extremo
        val scaleByTeam = 0.65f + 0.35f * team.size
        val baseEnemies = when (tier) {
            1 -> 4 + zone.danger * 2
            2 -> 7 + zone.danger * 2
            else -> 10 + zone.danger * 3
        }
        val total = ((baseEnemies + run.nightNumber / 5) * scaleByTeam).roundToInt().coerceAtLeast(4)
        val runners = (total * 0.28f).roundToInt().coerceAtLeast(1)
        val specialists = (total * 0.22f).roundToInt().coerceAtLeast(if (tier >= 2) 1 else 0)
        val shamblers = (total - runners - specialists).coerceAtLeast(1)
        val firstHumanIdx = team.indexOfFirst { it.isHuman }.coerceAtLeast(0)
        val ec = ExpeditionCombatState(
            active = true,
            zoneId = zone.id,
            zoneName = zone.name,
            difficultyTier = tier,
            soloMode = soloMode,
            participantIds = team.map { it.id },
            enemiesInitial = total,
            enemiesRemaining = total,
            runnersRemaining = runners,
            shamblersRemaining = shamblers,
            specialistsRemaining = specialists,
            specialistLabel = specialistLabel,
            distanceMeters = 120,
            runnersDistance = 120,
            specialistsDistance = 120,
            shamblersDistance = 120,
            roundNumber = 1,
            turnInTeamIndex = firstHumanIdx
        )
        val next = run.copy(expeditionCombat = ec)
        val who = if (soloMode) "${leader.name} explora en solitario" else "Expedición grupal (${team.joinToString(", ") { it.name }})"
        val tierLabel = when (tier) {
            1 -> "Nv.1 Fácil"
            2 -> "Nv.2 Difícil"
            else -> "Nv.3 Extremo"
        }
        val l1 = log(next, ConsoleTag.HISTORIA, zone.name.uppercase(), "$who → ${zone.name} ($tierLabel).")
        return log(
            l1,
            ConsoleTag.COMBATE,
            "EXPEDICIÓN",
            "Enemigos a 120m: $total hostiles ($runners Corredores, $shamblers Caminantes, $specialists $specialistLabel). ¡Elimínalos a todos o usa RETIRARSE!"
        )
    }

    /**
     * Retirada táctica de una expedición: el grupo regresa vivo sin botín.
     */
    fun retreatFromExpedition(run: RunSnapshot, actorId: String): RunSnapshot {
        val ec = run.expeditionCombat
        if (!ec.active) return run
        val actorName = run.survivors.firstOrNull { it.id == actorId }?.name ?: "El equipo"
        val cur = run.copy(
            expeditionCombat = ExpeditionCombatState(),
            mainActionTaken = true,
            dayStage = if (run.phase == GamePhase.DIA) DayStage.CIERRE else run.dayStage,
            survivors = run.survivors.map { s ->
                if (s.id in ec.participantIds) s.copy(isGuarding = false, turnActionDone = true) else s
            },
            turnSummaryLines = run.turnSummaryLines + "Retirada de ${ec.zoneName} Nv.${ec.difficultyTier}: 0 botín (a salvo)"
        )
        return log(
            cur,
            ConsoleTag.SISTEMA,
            actorName,
            "Se retiró de ${ec.zoneName} (Nv.${ec.difficultyTier}) dejando atrás ${ec.enemiesRemaining} hostiles. Regresan a salvo con 0 botín."
        )
    }

    private fun distributeKillsExpedition(
        ec: ExpeditionCombatState,
        desiredKills: Int
    ): Triple<Int, Int, Int> {
        var r = ec.runnersRemaining
        var sh = ec.shamblersRemaining
        var sp = ec.specialistsRemaining
        var left = desiredKills.coerceAtMost(r + sh + sp)
        if (left <= 0) return Triple(0, 0, 0)
        var kr = 0
        var ksh = 0
        var ksp = 0
        while (left > 0) {
            // Prioritize the closest living enemy front
            val closest = listOfNotNull(
                if (r > 0) "R" to ec.runnersDistance else null,
                if (sp > 0) "SP" to ec.specialistsDistance else null,
                if (sh > 0) "SH" to ec.shamblersDistance else null
            ).minByOrNull { it.second }?.first ?: break
            when (closest) {
                "R" -> { r--; kr++; left-- }
                "SP" -> { sp--; ksp++; left-- }
                else -> { sh--; ksh++; left-- }
            }
        }
        return Triple(kr, ksh, ksp)
    }

    private fun formatExpDistances(ec: ExpeditionCombatState): String {
        val parts = buildList {
            if (ec.runnersRemaining > 0) add("Corredores ${if (ec.runnersDistance > 0) "${ec.runnersDistance}m" else "CONTACTO"}")
            if (ec.specialistsRemaining > 0) add("${ec.specialistLabel} ${if (ec.specialistsDistance > 0) "${ec.specialistsDistance}m" else "CONTACTO"}")
            if (ec.shamblersRemaining > 0) add("Caminantes ${if (ec.shamblersDistance > 0) "${ec.shamblersDistance}m" else "CONTACTO"}")
        }
        return parts.joinToString(" · ").ifBlank { "Despejado" }
    }

    /**
     * Ejecuta una acción táctica de expedición con física real de distancias (inicio 120m):
     * - Curarse (Botiquín, Antibiótico, Yodo) es GRATIS y no consume el turno ni hace avanzar enemigos.
     * - Cuerpo a cuerpo (CUERPO) requiere enemigos a <= 30m y gasta 0 Munición.
     * - DISPARAR gasta 1 Munición individual del actor; HABILIDAD gasta 3 Munición individual y recarga 2 turnos.
     * - No se entrega botín hasta eliminar a TODOS los enemigos (enemiesRemaining == 0).
     */
    fun takeExpeditionAction(
        run: RunSnapshot,
        actorId: String,
        action: NightAction,
        random: Random = Random.Default,
        profileLuck: Int = 0,
        allowPetOfferNight: Int = 1,
        hasPetAlready: Boolean = false
    ): TurnResult {
        val ec = run.expeditionCombat
        if (!ec.active) return TurnResult(run)
        val livingTeam = run.survivors.filter { it.id in ec.participantIds && it.lifeStatus == LifeStatus.VIVO }
        val actor = livingTeam.firstOrNull { it.id == actorId } ?: return TurnResult(run)

        if (action == NightAction.CURAR || action == NightAction.ANTIBIOTICO || action == NightAction.PASTILLAS_YODO) {
            val itemType = when (action) {
                NightAction.CURAR -> ResourceItemType.BOTIQUIN
                NightAction.ANTIBIOTICO -> ResourceItemType.ANTIBIOTICO
                else -> ResourceItemType.PASTILLAS_YODO
            }
            val healed = useConsumable(run, actor.id, itemType)
            return TurnResult(
                log(healed, ConsoleTag.ACCION, actor.name, "Usó ${itemType.label} (acción gratis: ahora puedes atacar en este turno).", tone = "GAIN"),
                LootOutcome(xpGain = 2)
            )
        }

        if (action == NightAction.CUERPO && ec.closestEnemyDistance() > 30) {
            val dist = ec.closestEnemyDistance()
            return TurnResult(
                log(run, ConsoleTag.SISTEMA, actor.name, "Siguen a ${dist}m: acércate a ≤ 30m para cuerpo a cuerpo. Usa DISPARAR o CUBRIR.")
            )
        }

        if (action == NightAction.DISPARAR && actor.isHuman && actor.ammo < 1) {
            return TurnResult(
                log(run, ConsoleTag.SISTEMA, actor.name, "No tienes Munición propia. Usa GOLPEAR (≤30m), CUBRIR o pide balas a tus compañeros.")
            )
        }

        if (action == NightAction.HABILIDAD && actor.isHuman) {
            if (actor.skillCooldownLeft > 0) {
                return TurnResult(log(run, ConsoleTag.SISTEMA, actor.name, "Habilidad en recarga: faltan ${actor.skillCooldownLeft} turno(s)."))
            }
            if (actor.ammo < 3) {
                return TurnResult(log(run, ConsoleTag.SISTEMA, actor.name, "Requiere 3 Munición propia para activar ${actor.roleId.activeSkillName} (tienes ${actor.ammo})."))
            }
        }

        var cur = run
        fun distributePriorityExp(curEc: ExpeditionCombatState, desired: Int, prefer: String?): Triple<Int, Int, Int> {
            var r = curEc.runnersRemaining
            var sh = curEc.shamblersRemaining
            var sp = curEc.specialistsRemaining
            var left = desired.coerceAtMost(r + sh + sp)
            var kr = 0; var ksh = 0; var ksp = 0
            while (left > 0) {
                val pick = when {
                    prefer == "SP" && sp > 0 -> "SP"
                    prefer == "R" && r > 0 -> "R"
                    else -> listOfNotNull(
                        if (r > 0) "R" to curEc.runnersDistance else null,
                        if (sp > 0) "SP" to curEc.specialistsDistance else null,
                        if (sh > 0) "SH" to curEc.shamblersDistance else null
                    ).minByOrNull { it.second }?.first ?: break
                }
                when (pick) {
                    "R" -> { r--; kr++; left-- }
                    "SP" -> { sp--; ksp++; left-- }
                    else -> { sh--; ksh++; left-- }
                }
            }
            return Triple(kr, ksh, ksp)
        }

        fun applyExpAction(state: RunSnapshot, s: SurvivorState, act: NightAction): Pair<RunSnapshot, Int> {
            var st = state
            val curEc = st.expeditionCombat
            val freshS = st.survivors.firstOrNull { it.id == s.id } ?: s
            val crit = random.nextInt(100) < freshS.critChance.coerceAtLeast(8)
            val policeHumanBonus = if (freshS.roleId == RoleId.POLICIA && (curEc.zoneId == "armeria" || curEc.zoneId == "base_militar")) 1.25f else 1.0f
            val mult = (if (crit) 1.65f else 1.0f) * policeHumanBonus
            val petStrike = if (freshS.petSpecies == PetSpecies.PERRO_K9 || freshS.petSpecies == PetSpecies.HURON) 1 + freshS.petBonusAtq / 6 else 0

            return when (act) {
                NightAction.DISPARAR -> {
                    if (freshS.ammo < 1) {
                        if (curEc.closestEnemyDistance() <= 30) {
                            applyExpAction(st, freshS, NightAction.CUERPO)
                        } else {
                            st = st.copy(survivors = st.survivors.map { if (it.id == freshS.id) it.copy(isGuarding = true) else it })
                            log(st, ConsoleTag.SISTEMA, freshS.name, "Sin Munición y enemigos a ${curEc.closestEnemyDistance()}m: se cubre mientras se acercan.") to 0
                        }
                    } else {
                        val desired = (freshS.attack / 13f * mult).roundToInt().coerceAtLeast(1) + petStrike
                        val (kr, ksh, ksp) = distributeKillsExpedition(curEc, desired)
                        val kills = kr + ksh + ksp
                        val nr = (curEc.runnersRemaining - kr).coerceAtLeast(0)
                        val nsh = (curEc.shamblersRemaining - ksh).coerceAtLeast(0)
                        val nsp = (curEc.specialistsRemaining - ksp).coerceAtLeast(0)
                        st = st.copy(
                            survivors = st.survivors.map { if (it.id == freshS.id) it.copy(ammo = (it.ammo - 1).coerceAtLeast(0)) else it },
                            expeditionCombat = curEc.copy(
                                runnersRemaining = nr,
                                shamblersRemaining = nsh,
                                specialistsRemaining = nsp,
                                enemiesRemaining = nr + nsh + nsp,
                                killsThisExp = curEc.killsThisExp + kills,
                                ammoSpent = curEc.ammoSpent + 1
                            )
                        )
                        st = syncRunAmmoDisplay(st)
                        st = log(st, ConsoleTag.COMBATE, freshS.name, "Disparó con ${freshS.weaponName}${if (crit) " ¡CRÍTICO!" else ""} → -1 Munición (quedan ${freshS.ammo - 1}) · ¡$kills abatidos! (${formatKillsBreakdown(kr, ksh, ksp, curEc.specialistLabel)})", tone = "GAIN")
                        st to (kills * 3)
                    }
                }
                NightAction.CUERPO -> {
                    val meleePower = (freshS.secondaryWeaponDamage + freshS.attack / 4).coerceAtLeast(18)
                    val desired = (meleePower / 11f * mult).roundToInt().coerceAtLeast(1) + petStrike
                    val (kr, ksh, ksp) = distributeKillsExpedition(curEc, desired)
                    val kills = kr + ksh + ksp
                    val nr = (curEc.runnersRemaining - kr).coerceAtLeast(0)
                    val nsh = (curEc.shamblersRemaining - ksh).coerceAtLeast(0)
                    val nsp = (curEc.specialistsRemaining - ksp).coerceAtLeast(0)
                    val biteReduce = when (freshS.roleId) {
                        RoleId.BOMBERO -> 13
                        RoleId.ATLETA -> 8
                        else -> 0
                    }
                    val biteChance = (28 - biteReduce - freshS.defense / 12).coerceIn(6, 36)
                    val bitten = curEc.closestEnemyDistance() == 0 && (nr + nsh + nsp) > 0 && random.nextInt(100) < biteChance
                    var updS = freshS
                    if (bitten) {
                        val dmg = (10 + ec.difficultyTier * 3 - freshS.defense / 2).coerceAtLeast(4)
                        val wound = if (random.nextInt(100) < 40) MedicalStatus.INFECCION else MedicalStatus.SANGRADO
                        val nhp = (freshS.hp - dmg).coerceAtLeast(0)
                        updS = freshS.copy(hp = nhp, radiationSv = (freshS.radiationSv + 5).coerceAtMost(100), medicalStatus = wound, woundSeverityTurns = maxOf(1, freshS.woundSeverityTurns), lifeStatus = if (nhp <= 0) LifeStatus.MUERTO else LifeStatus.VIVO)
                        st = log(st, ConsoleTag.PERDIDA, freshS.name, "Golpeó con ${freshS.secondaryWeaponName} (0 Munición) → ¡$kills abatidos! · Recibió mordida (-$dmg HP, +5 Sv, ${wound.label})", tone = "LOSS")
                    } else {
                        st = log(st, ConsoleTag.COMBATE, freshS.name, "Golpeó con ${freshS.secondaryWeaponName}${if (crit) " ¡CRÍTICO!" else ""} (0 Munición) → ¡$kills abatidos!", tone = "GAIN")
                    }
                    st = st.copy(
                        survivors = st.survivors.map { if (it.id == freshS.id) updS else it },
                        expeditionCombat = curEc.copy(
                            runnersRemaining = nr,
                            shamblersRemaining = nsh,
                            specialistsRemaining = nsp,
                            enemiesRemaining = nr + nsh + nsp,
                            killsThisExp = curEc.killsThisExp + kills,
                            radiationGained = curEc.radiationGained + if (bitten) 5 else 0
                        )
                    )
                    st to (kills * 3 + 2)
                }
                NightAction.HABILIDAD -> {
                    if (freshS.skillCooldownLeft > 0 || freshS.ammo < 3) {
                        val fallback = if (freshS.ammo >= 1) NightAction.DISPARAR else if (curEc.closestEnemyDistance() <= 30) NightAction.CUERPO else NightAction.CUBRIR
                        return applyExpAction(st, freshS, fallback)
                    }
                    val (skillKillsBase, preferType) = when (freshS.roleId) {
                        RoleId.FRANCOTIRADOR -> 5 to "SP"
                        RoleId.SAQUEADOR -> 5 to null
                        RoleId.POLICIA -> 4 to "R"
                        RoleId.ATLETA, RoleId.VIGILANTE -> 4 to null
                        RoleId.MECANICO, RoleId.BOMBERO, RoleId.RADIO -> 3 to null
                        else -> 2 to null
                    }
                    val desired = skillKillsBase + petStrike
                    val (kr, ksh, ksp) = distributePriorityExp(curEc, desired, preferType)
                    val kills = kr + ksh + ksp
                    val nr = (curEc.runnersRemaining - kr).coerceAtLeast(0)
                    val nsh = (curEc.shamblersRemaining - ksh).coerceAtLeast(0)
                    val nsp = (curEc.specialistsRemaining - ksp).coerceAtLeast(0)

                    val healTeam = when (freshS.roleId) {
                        RoleId.MEDICO -> 36
                        RoleId.QUIMICO -> 30
                        RoleId.COCINERO -> 26
                        else -> 0
                    }
                    val radFlush = if (freshS.roleId == RoleId.QUIMICO) 15 else if (freshS.roleId == RoleId.MEDICO) 6 else 0
                    val hungerThirstGain = if (freshS.roleId == RoleId.COCINERO) 12 else 0
                    val scrapBonus = if (freshS.roleId == RoleId.SAQUEADOR) 8 else 0
                    val pushBack = if (freshS.roleId == RoleId.BOMBERO) 40 else 0
                    val freezeRounds = if (freshS.roleId == RoleId.RADIO) 1 else curEc.freezeAdvanceRounds
                    val slowPct = if (freshS.roleId == RoleId.EXPLORADOR) 50 else curEc.slowAdvancePct
                    val guardSelf = freshS.roleId == RoleId.BOMBERO || freshS.roleId == RoleId.VIGILANTE || freshS.roleId == RoleId.ATLETA
                    val guardAll = freshS.roleId == RoleId.EXPLORADOR

                    st = st.copy(
                        sharedScrap = st.sharedScrap + scrapBonus,
                        survivors = st.survivors.map { mem ->
                            val cleanMed = when (freshS.roleId) {
                                RoleId.MEDICO -> mem.medicalStatus == MedicalStatus.HERIDO || mem.medicalStatus == MedicalStatus.SANGRADO
                                RoleId.QUIMICO -> mem.medicalStatus == MedicalStatus.ENFERMO || mem.medicalStatus == MedicalStatus.SANGRADO
                                else -> false
                            }
                            if (mem.id == freshS.id) {
                                mem.copy(
                                    ammo = (mem.ammo - 3).coerceAtLeast(0),
                                    skillCooldownLeft = freshS.roleId.skillCooldownTurns,
                                    isGuarding = guardSelf || guardAll,
                                    hp = (mem.hp + healTeam).coerceAtMost(mem.maxHp),
                                    hunger = (mem.hunger + hungerThirstGain).coerceAtMost(100),
                                    thirst = (mem.thirst + hungerThirstGain).coerceAtMost(100),
                                    radiationSv = (mem.radiationSv - radFlush).coerceAtLeast(0),
                                    medicalStatus = if (cleanMed) MedicalStatus.SANO else mem.medicalStatus,
                                    woundSeverityTurns = if (cleanMed) 0 else mem.woundSeverityTurns
                                )
                            } else if (mem.id in ec.participantIds && mem.lifeStatus == LifeStatus.VIVO) {
                                mem.copy(
                                    isGuarding = mem.isGuarding || guardAll,
                                    hp = (mem.hp + healTeam).coerceAtMost(mem.maxHp),
                                    hunger = (mem.hunger + hungerThirstGain).coerceAtMost(100),
                                    thirst = (mem.thirst + hungerThirstGain).coerceAtMost(100),
                                    radiationSv = (mem.radiationSv - radFlush).coerceAtLeast(0),
                                    medicalStatus = if (cleanMed) MedicalStatus.SANO else mem.medicalStatus,
                                    woundSeverityTurns = if (cleanMed) 0 else mem.woundSeverityTurns
                                )
                            } else mem
                        },
                        expeditionCombat = curEc.copy(
                            runnersRemaining = nr,
                            shamblersRemaining = nsh,
                            specialistsRemaining = nsp,
                            enemiesRemaining = nr + nsh + nsp,
                            runnersDistance = if (nr > 0 && pushBack > 0) (curEc.runnersDistance + pushBack).coerceAtMost(120) else curEc.runnersDistance,
                            specialistsDistance = if (nsp > 0 && pushBack > 0) (curEc.specialistsDistance + pushBack).coerceAtMost(120) else curEc.specialistsDistance,
                            shamblersDistance = if (nsh > 0 && pushBack > 0) (curEc.shamblersDistance + pushBack).coerceAtMost(120) else curEc.shamblersDistance,
                            killsThisExp = curEc.killsThisExp + kills,
                            ammoSpent = curEc.ammoSpent + 3,
                            freezeAdvanceRounds = freezeRounds,
                            slowAdvancePct = slowPct
                        )
                    )
                    st = syncRunAmmoDisplay(st)
                    val extras = buildList {
                        if (healTeam > 0) add("+$healTeam HP")
                        if (radFlush > 0) add("-$radFlush Sv")
                        if (hungerThirstGain > 0) add("+$hungerThirstGain% Hambre/Sed")
                        if (scrapBonus > 0) add("+$scrapBonus Chatarra")
                        if (pushBack > 0) add("empuje +${pushBack}m")
                        if (freshS.roleId == RoleId.RADIO) add("horda aturdida (0 avance)")
                        if (freshS.roleId == RoleId.EXPLORADOR) add("avance frenado 50%")
                    }.joinToString(", ")
                    val suffix = if (extras.isNotBlank()) " · $extras" else ""
                    st = log(st, ConsoleTag.ACCION, freshS.name, "Activó ${freshS.roleId.activeSkillName} (-3 Munición, recarga 2t) → ¡$kills abatidos!$suffix", tone = "GAIN")
                    st to (kills * 3 + 6)
                }
                else -> {
                    st = st.copy(survivors = st.survivors.map { if (it.id == freshS.id) it.copy(isGuarding = true) else it })
                    log(st, ConsoleTag.ACCION, freshS.name, "Se cubrió tras cobertura (-50% daño).") to 0
                }
            }
        }

        val (afterActor, xpActor) = applyExpAction(cur, actor, action)
        cur = afterActor
        val xpAcc = xpActor

        if (cur.expeditionCombat.enemiesRemaining <= 0) {
            return finishExpeditionVictory(cur, ec, livingTeam, xpAcc, random, profileLuck, allowPetOfferNight)
        }

        val actorIdxInTeam = livingTeam.indexOfFirst { it.id == actor.id }.coerceAtLeast(0)
        var nextIdx = actorIdxInTeam + 1
        while (nextIdx < livingTeam.size) {
            val nextMember = livingTeam[nextIdx]
            val refreshedMember = cur.survivors.firstOrNull { it.id == nextMember.id }
            if (refreshedMember == null || refreshedMember.lifeStatus != LifeStatus.VIVO) {
                nextIdx += 1
                continue
            }
            if (refreshedMember.isHuman) {
                cur = cur.copy(expeditionCombat = cur.expeditionCombat.copy(turnInTeamIndex = nextIdx))
                cur = log(cur, ConsoleTag.TURNO, refreshedMember.name, "▶ Turno en expedición de ${refreshedMember.name.uppercase()}.")
                return TurnResult(cur, LootOutcome(xpGain = xpAcc))
            } else {
                val aiAct = when {
                    refreshedMember.medicalStatus.needsAntibiotico() && cur.antibiotics > 0 -> NightAction.ANTIBIOTICO
                    refreshedMember.hp < refreshedMember.maxHp * 0.45f && cur.medkits > 0 -> NightAction.CURAR
                    refreshedMember.skillCooldownLeft == 0 && refreshedMember.ammo >= 3 && cur.expeditionCombat.enemiesRemaining >= 4 -> NightAction.HABILIDAD
                    refreshedMember.ammo >= 1 && !refreshedMember.isMelee -> NightAction.DISPARAR
                    cur.expeditionCombat.closestEnemyDistance() <= 30 -> NightAction.CUERPO
                    else -> NightAction.CUBRIR
                }
                if (aiAct == NightAction.ANTIBIOTICO) {
                    cur = useConsumable(cur, refreshedMember.id, ResourceItemType.ANTIBIOTICO)
                } else if (aiAct == NightAction.CURAR) {
                    cur = useConsumable(cur, refreshedMember.id, ResourceItemType.BOTIQUIN)
                }
                val followAct = if (aiAct == NightAction.CURAR || aiAct == NightAction.ANTIBIOTICO) {
                    val freshAfterHeal = cur.survivors.firstOrNull { it.id == refreshedMember.id } ?: refreshedMember
                    when {
                        freshAfterHeal.ammo >= 1 && !freshAfterHeal.isMelee -> NightAction.DISPARAR
                        cur.expeditionCombat.closestEnemyDistance() <= 30 -> NightAction.CUERPO
                        else -> NightAction.CUBRIR
                    }
                } else aiAct
                cur = applyExpAction(cur, refreshedMember, followAct).first
                if (cur.expeditionCombat.enemiesRemaining <= 0) {
                    return finishExpeditionVictory(cur, ec, livingTeam, xpAcc, random, profileLuck, allowPetOfferNight)
                }
                nextIdx += 1
            }
        }

        // ALL team members finished their round → enemies physically advance by type speed (frozen/slowed if active!)
        val cEc = cur.expeditionCombat
        val tier = ec.difficultyTier
        val frozen = cEc.freezeAdvanceRounds > 0
        val slowMult = if (frozen) 0f else if (cEc.slowAdvancePct > 0) (100 - cEc.slowAdvancePct) / 100f else 1f
        val runSpeed = ((55 + tier * 8) * slowMult).roundToInt()
        val specSpeed = ((40 + tier * 6) * slowMult).roundToInt()
        val shambSpeed = ((30 + tier * 5) * slowMult).roundToInt()

        val nRunDist = if (cEc.runnersRemaining > 0) (cEc.runnersDistance - runSpeed).coerceAtLeast(0) else cEc.runnersDistance
        val nSpecDist = if (cEc.specialistsRemaining > 0) (cEc.specialistsDistance - specSpeed).coerceAtLeast(0) else cEc.specialistsDistance
        val nShambDist = if (cEc.shamblersRemaining > 0) (cEc.shamblersDistance - shambSpeed).coerceAtLeast(0) else cEc.shamblersDistance
        val updatedEc = cEc.copy(
            runnersDistance = nRunDist,
            specialistsDistance = nSpecDist,
            shamblersDistance = nShambDist,
            freezeAdvanceRounds = (cEc.freezeAdvanceRounds - 1).coerceAtLeast(0),
            slowAdvancePct = 0
        )
        val closestAfter = updatedEc.closestEnemyDistance()

        val contactRunners = if (nRunDist == 0) cEc.runnersRemaining else 0
        val contactSpecs = if (nSpecDist == 0) cEc.specialistsRemaining else 0
        val contactShamb = if (nShambDist == 0) cEc.shamblersRemaining else 0
        val inMeleeContact = contactRunners + contactSpecs + contactShamb
        val rangedCoverFire = !frozen && cEc.specialistsRemaining > 0 && nSpecDist in 1..60

        val activeTeamNow = cur.survivors.filter { it.id in ec.participantIds && it.lifeStatus == LifeStatus.VIVO }
        val nextRound = cEc.roundNumber + 1
        val nextHumanIdx = activeTeamNow.indexOfFirst { it.isHuman }.coerceAtLeast(0)

        if (inMeleeContact == 0 && !rangedCoverFire) {
            cur = cur.copy(
                survivors = cur.survivors.map { s ->
                    if (s.id in ec.participantIds) s.copy(isGuarding = false, skillCooldownLeft = (s.skillCooldownLeft - 1).coerceAtLeast(0)) else s
                },
                expeditionCombat = updatedEc.copy(
                    distanceMeters = closestAfter,
                    roundNumber = nextRound,
                    turnInTeamIndex = nextHumanIdx
                )
            )
            val moveNote = if (frozen) "Pulso estático aturdió a los hostiles (0m de avance)." else "Los hostiles avanzan → ${formatExpDistances(updatedEc)}."
            cur = log(
                cur,
                ConsoleTag.COMBATE,
                "RONDA $nextRound",
                "$moveNote Siguen fuera de alcance: 0 daño recibido."
            )
            return TurnResult(cur, LootOutcome(xpGain = xpAcc))
        }

        val target = activeTeamNow.random(random)
        var rawDmg = 0f
        var radHit = 0
        if (inMeleeContact > 0) {
            rawDmg += (contactRunners * 3.5f + contactSpecs * 4.5f + contactShamb * 2.2f + tier * 3.5f + 4f)
            if (contactSpecs > 0) radHit += (3 + tier - target.defense / 4).coerceAtLeast(1)
        } else if (rangedCoverFire) {
            rawDmg += (cEc.specialistsRemaining * 1.4f + tier * 2f)
            radHit += if (ec.zoneId == "hospital" || ec.zoneId == "farmacia") 2 else 0
        }
        val radMult = if (target.roleId == RoleId.QUIMICO) 0.65f else 1.0f
        radHit = (radHit * radMult).roundToInt()
        val guardMult = if (target.isGuarding) 0.5f else 1f
        val dmg = ((rawDmg * guardMult) - target.defense * 0.55f).roundToInt().coerceAtLeast(2)
        val nhp = (target.hp - dmg).coerceAtLeast(0)

        cur = cur.copy(
            survivors = cur.survivors.map { s ->
                if (s.id == target.id) s.copy(
                    hp = nhp,
                    radiationSv = (s.radiationSv + radHit).coerceAtMost(100),
                    lifeStatus = if (nhp <= 0) LifeStatus.MUERTO else LifeStatus.VIVO,
                    isGuarding = false,
                    skillCooldownLeft = (s.skillCooldownLeft - 1).coerceAtLeast(0)
                ) else if (s.id in ec.participantIds) s.copy(isGuarding = false, skillCooldownLeft = (s.skillCooldownLeft - 1).coerceAtLeast(0)) else s
            },
            expeditionCombat = updatedEc.copy(
                distanceMeters = closestAfter,
                roundNumber = nextRound,
                turnInTeamIndex = nextHumanIdx,
                radiationGained = cEc.radiationGained + radHit
            )
        )
        val attackType = if (inMeleeContact > 0) "¡En CONTACTO ($inMeleeContact hostiles)!" else "Fuego lejano (${cEc.specialistLabel} a ${nSpecDist}m)"
        cur = log(
            cur,
            ConsoleTag.PERDIDA,
            "ENEMIGOS",
            "Ronda $nextRound · ${formatExpDistances(updatedEc)} · $attackType ${target.name} recibió -$dmg HP${if (radHit > 0) ", +$radHit Sv" else ""}. Restan ${cEc.enemiesRemaining}.",
            tone = "LOSS"
        )
        if (cur.survivors.none { it.id in ec.participantIds && it.lifeStatus == LifeStatus.VIVO }) {
            cur = cur.copy(expeditionCombat = ExpeditionCombatState(), mainActionTaken = true, dayStage = DayStage.CIERRE)
        }
        return TurnResult(cur, LootOutcome(xpGain = xpAcc))
    }

    private fun finishExpeditionVictory(
        run: RunSnapshot,
        ec: ExpeditionCombatState,
        team: List<SurvivorState>,
        xpAcc: Int,
        random: Random,
        profileLuck: Int,
        allowPetOfferNight: Int
    ): TurnResult {
        var cur = run
        val zone = GameCatalog.zoneById(ec.zoneId)
        val tier = ec.difficultyTier.coerceIn(1, 3)
        val finalEc = cur.expeditionCombat
        val leader = team.first()
        val hasExplorador = team.any { it.roleId == RoleId.EXPLORADOR }
        val hasSaqueador = team.any { it.roleId == RoleId.SAQUEADOR }
        val hasRadio = team.any { it.roleId == RoleId.RADIO }
        val tierLootMult = when (tier) {
            1 -> 0.85f
            2 -> 1.45f
            else -> 2.35f
        }
        val modeMult = if (ec.soloMode) 1.25f else 1.0f + (team.size - 1) * 0.25f
        val lootMult = tierLootMult * modeMult * if (hasExplorador) 1.25f else 1.0f
        val effLuck = profileLuck + if (ec.soloMode && hasSaqueador) 15 else 0
        val luckBonus = effLuck + team.sumOf { it.petBonusLoot } / 4

        var foodGain = 0
        var waterGain = 0
        var medGain = 0
        var antiGain = 0
        var iodineGain = 0
        var petFoodGain = 0
        var scrapGain = 0
        var ammoGain = 0
        var weaponDropId: String? = null
        var weaponRarity: ItemRarity? = null
        var armorDropId: String? = null
        var armorRarity: ItemRarity? = null
        var petOffer: PendingPetOffer? = null
        val effectiveDanger = ((zone.danger + tier * 2) / 2.0f).roundToInt().coerceIn(1, 5)

        when (zone.id) {
            "supermercado" -> {
                foodGain = ((2 + random.nextInt(3)) * lootMult).roundToInt().coerceAtLeast(2)
                waterGain = ((2 + random.nextInt(3)) * lootMult).roundToInt().coerceAtLeast(2)
            }
            "hospital" -> {
                medGain = ((1 + random.nextInt(2)) * tierLootMult).roundToInt().coerceAtLeast(1)
            }
            "farmacia" -> {
                iodineGain = ((1 + random.nextInt(2)) * tierLootMult).roundToInt().coerceAtLeast(1)
                antiGain = (tierLootMult * 0.9f).roundToInt().coerceAtLeast(1)
            }
            "tienda_mascotas" -> {
                petFoodGain = ((2 + random.nextInt(2)) * tierLootMult).roundToInt().coerceAtLeast(2)
                if (cur.nightNumber >= allowPetOfferNight && random.nextInt(100) < (50 + tier * 10).coerceAtMost(85)) {
                    petOffer = ProfileProgression.rollPetOffer(cur.nightNumber, effLuck, random)
                }
            }
            "armeria" -> {
                ammoGain = ((6 + random.nextInt(5)) * lootMult).roundToInt().coerceAtLeast(5)
                if (random.nextInt(100) < (60 + tier * 15 + luckBonus / 2).coerceAtMost(98)) {
                    weaponDropId = GameCatalog.pickThematicWeapon(LootTheme.MILITAR, effectiveDanger, random).id
                    weaponRarity = ProfileProgression.rollRarity(effectiveDanger, effLuck, random)
                }
            }
            "tienda_ropa" -> {
                scrapGain = ((8 + random.nextInt(7)) * lootMult).roundToInt().coerceAtLeast(6)
                armorDropId = GameCatalog.pickThematicArmor(LootTheme.CIVIL, effectiveDanger, random).id
                armorRarity = ProfileProgression.rollRarity(effectiveDanger, effLuck, random)
            }
            "residencial" -> {
                foodGain = (1 * lootMult).roundToInt()
                waterGain = (1 * lootMult).roundToInt()
                scrapGain = ((6 + random.nextInt(6)) * lootMult).roundToInt()
                if (random.nextInt(100) < 55 + tier * 10) {
                    weaponDropId = GameCatalog.pickThematicWeapon(LootTheme.CIVIL, effectiveDanger, random).id
                    weaponRarity = ProfileProgression.rollRarity(effectiveDanger, effLuck, random)
                }
                if (random.nextInt(100) < 60 + tier * 10) {
                    armorDropId = GameCatalog.pickThematicArmor(LootTheme.CIVIL, effectiveDanger, random).id
                    armorRarity = ProfileProgression.rollRarity(effectiveDanger, effLuck, random)
                }
            }
            else -> {
                ammoGain = ((5 + random.nextInt(5)) * lootMult).roundToInt()
                scrapGain = ((8 + random.nextInt(7)) * lootMult).roundToInt()
                medGain = if (tier >= 2) 1 else 0
                if (random.nextInt(100) < (70 + tier * 10).coerceAtMost(98)) {
                    weaponDropId = GameCatalog.pickThematicWeapon(LootTheme.MILITAR, effectiveDanger.coerceAtLeast(2), random).id
                    weaponRarity = ProfileProgression.rollRarity(effectiveDanger.coerceAtLeast(2), effLuck, random)
                }
                if (random.nextInt(100) < (65 + tier * 10).coerceAtMost(98)) {
                    armorDropId = GameCatalog.pickThematicArmor(LootTheme.MILITAR, effectiveDanger.coerceAtLeast(2), random).id
                    armorRarity = ProfileProgression.rollRarity(effectiveDanger.coerceAtLeast(2), effLuck, random)
                }
            }
        }
        if (hasSaqueador && scrapGain > 0) {
            scrapGain = (scrapGain * 1.35f).roundToInt()
        }

        val livingParts = cur.survivors.filter { it.id in ec.participantIds && it.lifeStatus == LifeStatus.VIVO }
        val perMemberAmmo = if (ammoGain > 0 && livingParts.isNotEmpty()) {
            maxOf(1, (ammoGain.toFloat() / livingParts.size).roundToInt())
        } else 0
        val totalAmmoAwarded = perMemberAmmo * livingParts.size

        val baseXp = xpAcc + 18 + zone.danger * 6 + tier * 12
        val totalXp = if (hasRadio) (baseXp * 1.15f).roundToInt() else baseXp
        val radBase = (zone.danger * 2 + tier * 3 - leader.defense / 3).coerceAtLeast(1)

        cur = cur.copy(
            food = cur.food + foodGain,
            water = cur.water + waterGain,
            sharedScrap = cur.sharedScrap + scrapGain,
            medkits = cur.medkits + medGain,
            antibiotics = cur.antibiotics + antiGain,
            iodineTablets = cur.iodineTablets + iodineGain,
            petFood = cur.petFood + petFoodGain,
            totalRunKills = cur.totalRunKills + finalEc.killsThisExp,
            mainActionTaken = if (leader.isHuman && cur.phase == GamePhase.DIA) true else cur.mainActionTaken,
            dayStage = if (leader.isHuman && cur.phase == GamePhase.DIA) DayStage.CIERRE else cur.dayStage,
            expeditionCombat = ExpeditionCombatState(),
            survivors = cur.survivors.map { s ->
                if (s.id in ec.participantIds && s.lifeStatus == LifeStatus.VIVO) {
                    val fatigueMult = if (s.roleId == RoleId.ATLETA) 0.70f else 1.0f
                    val hLoss = ((6 + tier) * fatigueMult).roundToInt()
                    val tLoss = ((8 + tier) * fatigueMult).roundToInt()
                    val rMult = if (s.roleId == RoleId.QUIMICO) 0.65f else 1.0f
                    val rAdd = (radBase * rMult).roundToInt().coerceAtLeast(1)
                    s.copy(
                        ammo = s.ammo + perMemberAmmo,
                        hunger = (s.hunger - hLoss).coerceAtLeast(0),
                        thirst = (s.thirst - tLoss).coerceAtLeast(0),
                        radiationSv = (s.radiationSv + rAdd).coerceAtMost(100),
                        isGuarding = false,
                        turnActionDone = true
                    )
                } else s
            }
        )
        cur = syncRunAmmoDisplay(cur)

        val gains = buildList {
            if (scrapGain > 0) add("+$scrapGain Chatarra")
            if (totalAmmoAwarded > 0) {
                add(if (livingParts.size > 1) "+$perMemberAmmo Munición c/u (+$totalAmmoAwarded grupo)" else "+$totalAmmoAwarded Munición")
            }
            if (foodGain > 0) add("+$foodGain Comida")
            if (waterGain > 0) add("+$waterGain Agua")
            if (medGain > 0) add("+$medGain Botiquín")
            if (antiGain > 0) add("+$antiGain Antibiótico")
            if (iodineGain > 0) add("+$iodineGain Pastillas de Yodo")
            if (petFoodGain > 0) add("+$petFoodGain Alimento de Mascota")
            if (weaponDropId != null) add("ARMA: ${GameCatalog.weaponById(weaponDropId).name} (${weaponRarity?.label})")
            if (armorDropId != null) add("EQUIPO: ${GameCatalog.armorById(armorDropId).name} (${armorRarity?.label})")
            add("+$totalXp XP")
        }
        val losses = buildList {
            if (finalEc.ammoSpent > 0) add("-${finalEc.ammoSpent} Munición gastada")
            if (radBase > 0) add("+$radBase Sv Radiación")
        }
        cur = logColorSummary(
            cur,
            "ZONA DESPEJADA · ${zone.name.uppercase()} Nv.$tier",
            gains,
            losses,
            listOf("Munición" to (totalAmmoAwarded - finalEc.ammoSpent), "Chatarra" to scrapGain)
        )
        if (petOffer != null) {
            cur = log(cur, ConsoleTag.MASCOTA, leader.name, "¡Mascota rescatada: ${petOffer.species.speciesName} (${petOffer.rarity.label})! Puedes adoptarla o fusionarla en Mascotas.", tone = "GAIN")
        }
        return TurnResult(
            cur,
            LootOutcome(
                weaponId = weaponDropId,
                weaponRarity = weaponRarity,
                armorId = armorDropId,
                armorRarity = armorRarity,
                foundPetOffer = petOffer,
                xpGain = totalXp
            )
        )
    }

    private fun resolveRescueMission(
        run: RunSnapshot,
        victimId: String,
        rescuerIds: List<String>,
        random: Random
    ): TurnResult {
        val victim = run.survivors.firstOrNull { it.id == victimId } ?: return TurnResult(run)
        val rescuers = run.survivors.filter { it.id in rescuerIds && it.lifeStatus == LifeStatus.VIVO }
        val hasRadio = rescuers.any { it.roleId == RoleId.RADIO }
        val power = rescuers.sumOf { it.attack + it.defense }
        val successChance = (42 + rescuers.size * 14 + power / 10 + if (hasRadio) 20 else 0).coerceIn(25, 92)
        val ok = random.nextInt(100) < successChance

        var cur = run
        val names = rescuers.joinToString(", ") { it.name }
        if (ok) {
            val hurtList = cur.survivors.map { s ->
                when {
                    s.id == victimId -> s.copy(lifeStatus = LifeStatus.VIVO, hp = (s.maxHp * 0.45f).roundToInt(), medicalStatus = MedicalStatus.HERIDO, radiationSv = (s.radiationSv + 8).coerceAtMost(100))
                    s.id in rescuerIds -> {
                        val dmg = 14 + random.nextInt(16)
                        val nhp = (s.hp - dmg).coerceAtLeast(0)
                        s.copy(hp = nhp, lifeStatus = if (nhp <= 0) LifeStatus.MUERTO else LifeStatus.VIVO, radiationSv = (s.radiationSv + 6).coerceAtMost(100))
                    }
                    else -> s
                }
            }
            val rescuerDied = hurtList.count { it.lifeStatus == LifeStatus.MUERTO } - cur.survivors.count { it.lifeStatus == LifeStatus.MUERTO }
            cur = cur.copy(
                survivors = hurtList,
                sharedScrap = cur.sharedScrap + 12,
                totalRescues = cur.totalRescues + 1,
                totalDeaths = cur.totalDeaths + rescuerDied.coerceAtLeast(0)
            )
            rescuerIds.forEach { rid -> cur = adjustAffinity(cur, rid, victimId, 18) }
            cur = log(cur, ConsoleTag.ACEPTADA, names, "¡RESCATE EXITOSO! Liberaron a ${victim.name} (+12 Chatarra, +18 Afinidad, +35 XP)${if (rescuerDied > 0) ", pero $rescuerDied rescatista cayó en la huida." else "."}")
            return TurnResult(cur, LootOutcome(xpGain = 35, personalScrapGain = 0, rescuedCount = 1))
        } else {
            val casualties = cur.survivors.map { s ->
                when {
                    s.id == victimId -> s.copy(hp = 0, lifeStatus = LifeStatus.MUERTO)
                    s.id in rescuerIds && random.nextInt(100) < 42 -> s.copy(hp = 0, lifeStatus = LifeStatus.MUERTO)
                    s.id in rescuerIds -> s.copy(hp = (s.hp / 2).coerceAtLeast(8), medicalStatus = MedicalStatus.HERIDO, radiationSv = (s.radiationSv + 10).coerceAtMost(100))
                    else -> s
                }
            }
            val deaths = casualties.count { it.lifeStatus == LifeStatus.MUERTO } - cur.survivors.count { it.lifeStatus == LifeStatus.MUERTO }
            cur = cur.copy(survivors = casualties, totalDeaths = cur.totalDeaths + deaths.coerceAtLeast(0))
            cur = log(cur, ConsoleTag.MUERTE, names, "¡EMBOSCADA MORTAL! El rescate de ${victim.name} fracasó ($deaths muerte(s) definitiva(s)).")
            return TurnResult(cur)
        }
    }

    fun applyDayEventChoice(run: RunSnapshot, choiceId: String): RunSnapshot =
        applyDayEventChoiceWithResult(run, choiceId).run

    fun applyDayEventChoiceWithResult(run: RunSnapshot, choiceId: String): TurnResult {
        val ev = run.dayEvent ?: return TurnResult(run)
        if (ev.resolved) return TurnResult(run)
        val c = ev.choices.firstOrNull { it.id == choiceId } ?: return TurnResult(run)
        val actor = run.survivors.firstOrNull { it.id == ev.actorId }

        val nFood = (run.food + c.foodDelta).coerceAtLeast(0)
        val nWater = (run.water + c.waterDelta).coerceAtLeast(0)
        val nScrap = (run.sharedScrap + c.scrapDelta).coerceAtLeast(0)
        val nMed = (run.medkits + c.medDelta).coerceAtLeast(0)
        val nAnti = (run.antibiotics + c.antibioticDelta).coerceAtLeast(0)
        val nIodine = (run.iodineTablets + c.calmDelta).coerceAtLeast(0)
        val nPetFood = (run.petFood + c.petFoodDelta).coerceAtLeast(0)
        val nBarr = (run.barricadeHp + c.barricadeDelta).coerceIn(0, run.barricadeMaxHp)

        val beforeTotalAmmo = run.livingSurvivors().sumOf { it.ammo }
        val actorBeforeAmmo = actor?.ammo ?: 0
        var cur = run.copy(
            food = nFood,
            water = nWater,
            sharedScrap = nScrap,
            medkits = nMed,
            antibiotics = nAnti,
            iodineTablets = nIodine,
            petFood = nPetFood,
            barricadeHp = nBarr,
            survivors = run.survivors.map { s ->
                val affected = (ev.scope == EventScope.GRUPO && s.lifeStatus == LifeStatus.VIVO) || s.id == ev.actorId
                if (affected && s.lifeStatus == LifeStatus.VIVO) {
                    val wound = if (s.id == ev.actorId && c.woundOnPick != null && s.medicalStatus == MedicalStatus.SANO) {
                        c.woundOnPick
                    } else s.medicalStatus
                    val nextAmmo = (s.ammo + c.ammoDelta).coerceAtLeast(0)
                    s.copy(
                        ammo = nextAmmo,
                        hp = (s.hp + c.hpDelta).coerceIn(1, s.maxHp),
                        radiationSv = (s.radiationSv + c.stressDelta).coerceIn(0, 100),
                        medicalStatus = wound,
                        woundSeverityTurns = if (wound != MedicalStatus.SANO) maxOf(1, s.woundSeverityTurns) else 0
                    )
                } else s
            },
            dayEvent = ev.copy(resolved = true),
            dayStage = if (actor?.isHuman == true) DayStage.ACCION else run.dayStage
        )
        cur = syncRunAmmoDisplay(cur)
        val afterTotalAmmo = cur.livingSurvivors().sumOf { it.ammo }
        val actorAfterAmmo = cur.survivors.firstOrNull { it.id == ev.actorId }?.ammo ?: actorBeforeAmmo
        val actorAmmoDiff = actorAfterAmmo - actorBeforeAmmo
        val totalAmmoDiff = afterTotalAmmo - beforeTotalAmmo

        if (c.affinityDelta != 0) {
            when (ev.scope) {
                EventScope.DOS_PERSONAS -> if (ev.secondaryActorId.isNotBlank()) {
                    cur = adjustAffinity(cur, ev.actorId, ev.secondaryActorId, c.affinityDelta)
                }
                EventScope.GRUPO -> {
                    cur.livingSurvivors().filter { it.id != ev.actorId }.forEach { m ->
                        cur = adjustAffinity(cur, ev.actorId, m.id, c.affinityDelta)
                    }
                }
                EventScope.SOLO -> Unit
            }
        }

        val xpGain = c.xpReward.coerceAtLeast(6)
        val gains = mutableListOf<String>()
        val losses = mutableListOf<String>()
        fun pushDelta(v: Int, name: String) {
            if (v > 0) gains.add("+$v $name")
            else if (v < 0) losses.add("$v $name")
        }
        pushDelta(nFood - run.food, "Comida")
        pushDelta(nWater - run.water, "Agua")
        pushDelta(nScrap - run.sharedScrap, "Chatarra")
        if (ev.scope == EventScope.GRUPO && totalAmmoDiff != 0) {
            if (c.ammoDelta > 0) gains.add("+${c.ammoDelta} Munición c/u (+$totalAmmoDiff grupo)")
            else if (totalAmmoDiff < 0) losses.add("$totalAmmoDiff Munición grupo")
        } else {
            pushDelta(actorAmmoDiff, "Munición (${ev.actorName})")
        }
        pushDelta(nMed - run.medkits, "Botiquín")
        pushDelta(nAnti - run.antibiotics, "Antibiótico")
        pushDelta(nIodine - run.iodineTablets, "Pastillas de Yodo")
        pushDelta(nPetFood - run.petFood, "Alimento de Mascota")
        pushDelta(nBarr - run.barricadeHp, "Barricada")
        pushDelta(c.hpDelta, "HP")
        if (c.stressDelta > 0) losses.add("+${c.stressDelta} Sv")
        else if (c.stressDelta < 0) gains.add("${c.stressDelta} Sv")
        if (c.woundOnPick != null) losses.add("Herida: ${c.woundOnPick.label}")
        if (c.affinityDelta != 0) {
            val tLabel = if (ev.secondaryActorName.isNotBlank()) "Afinidad (${ev.secondaryActorName})" else "Afinidad"
            pushDelta(c.affinityDelta, tLabel)
        }
        gains.add("+$xpGain XP")

        val deltaSummary = (gains + losses).joinToString(" · ")
        if (actor?.isHuman == true) {
            cur = cur.copy(turnSummaryLines = cur.turnSummaryLines + "Carta [${ev.title}]: $deltaSummary")
        }
        val actorLabel = if (actor != null) "${actor.name} (${actor.roleId.displayName})" else ev.actorName
        val cardTone = when {
            losses.isNotEmpty() && gains.size <= 1 -> "LOSS"
            gains.size > 1 && losses.isEmpty() -> "GAIN"
            else -> ""
        }
        val scopeLabel = if (ev.scope == EventScope.GRUPO) "Grupal" else "Individual"
        cur = log(
            cur,
            ConsoleTag.HISTORIA,
            ev.actorName,
            "[$scopeLabel] $actorLabel robó carta «${ev.title}»: ${c.resultText} [$deltaSummary]",
            tone = cardTone
        )
        if (c.requestHelpItem.isNotBlank()) {
            val reqItem = runCatching { ResourceItemType.valueOf(c.requestHelpItem) }.getOrNull()
            if (reqItem != null) {
                val reqAmount = if (reqItem == ResourceItemType.MUNICION) 4 else 1
                cur = createRequest(cur, ev.actorId, RequestKind.ARTICULO, itemType = reqItem, amount = reqAmount)
            }
        }
        return TurnResult(cur, LootOutcome(xpGain = xpGain))
    }

    /**
     * Advances to the next living survivor's turn (or Night Combat when all 4 finish their day).
     * Leaves AI survivors for step-by-step live execution via [stepNextAiDayPhase].
     */
    fun advanceDayTurn(run: RunSnapshot): RunSnapshot {
        if (run.phase != GamePhase.DIA) return run
        var cur = run.copy(
            dayEvent = null,
            dayStage = DayStage.SITUACION,
            mainActionTaken = false,
            aiStepStage = 0,
            turnSummaryLines = emptyList()
        )
        val total = cur.survivors.size
        var idx = cur.turnIndex + 1
        while (idx < total) {
            val s = cur.survivors[idx]
            if (s.lifeStatus == LifeStatus.VIVO) {
                cur = cur.copy(turnIndex = idx)
                cur = log(cur, ConsoleTag.TURNO, s.name, "▶ TURNO DE ${s.name.uppercase()} (${s.roleId.displayName}).")
                if (s.isHuman && s.medicalStatus != MedicalStatus.SANO) {
                    cur = applyPendingWoundConsequences(cur, s.id)
                    if (cur.survivors[idx].lifeStatus != LifeStatus.VIVO) {
                        idx += 1
                        continue
                    }
                }
                return cur
            }
            idx += 1
        }
        return beginNightCombat(cur)
    }

    /**
     * Executes ONE atomic live narrative step for the current AI survivor:
     * - stage 0: applies progressive wound ticks if untreated, then resolves a daily novel event
     * - stage 1: checks critical Discord theft/sabotage, or self-cares / emits an item help request
     * - stage 2: executes ONE main action (Group Expedition invite, Solo, Repair/Room, Rest, or Guard)
     */
    fun stepNextAiDayPhase(run: RunSnapshot, random: Random = Random.Default): TurnResult {
        if (run.phase != GamePhase.DIA || run.runEnded) return TurnResult(run)
        val sInitial = run.currentTurnSurvivor() ?: return TurnResult(beginNightCombat(run))
        if (sInitial.lifeStatus != LifeStatus.VIVO || sInitial.isHuman) {
            return TurnResult(advanceDayTurn(run))
        }

        var cur = run
        when (cur.aiStepStage) {
            0 -> {
                if (sInitial.medicalStatus != MedicalStatus.SANO) {
                    cur = applyPendingWoundConsequences(cur, sInitial.id)
                }
                val s = cur.currentTurnSurvivor()
                if (s == null || s.lifeStatus != LifeStatus.VIVO) {
                    return TurnResult(advanceDayTurn(cur))
                }
                val gen = LocalEventDeck.generateEvent(cur, s, random)
                val updatedKeys = (cur.recentEventKeys + gen.coreKey).takeLast(150)
                val withEv = cur.copy(dayEvent = gen.event, recentEventKeys = updatedKeys)
                val picked = pickBestAiEventChoice(withEv, s, gen.event, random)
                val res = applyDayEventChoiceWithResult(withEv, picked.id)
                cur = res.run.copy(aiStepStage = 1)
                return TurnResult(cur, res.lootOutcome)
            }

            1 -> {
                val s = sInitial
                if (cur.betrayalEnabled) {
                    val human = cur.livingSurvivors().firstOrNull { it.isHuman }
                    val minAffWithHuman = human?.let { getAffinity(cur, s.id, it.id) } ?: 0
                    if (minAffWithHuman <= CRITICAL_DISCORD_THRESHOLD && random.nextInt(100) < 42) {
                        cur = performDiscordSabotage(cur, s, human!!, random)
                        return TurnResult(cur.copy(aiStepStage = 2))
                    }
                }

                cur = when {
                    s.medicalStatus.needsAntibiotico() && cur.antibiotics > 0 ->
                        useConsumable(cur, s.id, ResourceItemType.ANTIBIOTICO)
                    s.medicalStatus.needsAntibiotico() && cur.antibiotics == 0 && random.nextInt(100) < 80 ->
                        createRequest(cur, s.id, RequestKind.ARTICULO, itemType = ResourceItemType.ANTIBIOTICO)
                    (s.medicalStatus.needsBotiquin() || s.hp < s.maxHp * 0.45f) && cur.medkits > 0 ->
                        useConsumable(cur, s.id, ResourceItemType.BOTIQUIN)
                    (s.medicalStatus.needsBotiquin() || s.hp < s.maxHp * 0.45f) && cur.medkits == 0 && random.nextInt(100) < 75 ->
                        createRequest(cur, s.id, RequestKind.ARTICULO, itemType = ResourceItemType.BOTIQUIN)
                    s.radiationSv >= 65 && cur.iodineTablets > 0 ->
                        useConsumable(cur, s.id, ResourceItemType.PASTILLAS_YODO)
                    s.hunger < 42 && cur.food > 0 ->
                        useConsumable(cur, s.id, ResourceItemType.COMIDA)
                    s.thirst < 42 && cur.water > 0 ->
                        useConsumable(cur, s.id, ResourceItemType.AGUA)
                    s.ammo < 3 && cur.livingSurvivors().any { it.id != s.id && it.ammo >= 8 } && random.nextInt(100) < 60 ->
                        createRequest(cur, s.id, RequestKind.ARTICULO, itemType = ResourceItemType.MUNICION, amount = 4)
                    else -> cur
                }
                return TurnResult(cur.copy(aiStepStage = 2))
            }

            2 -> {
                val res = executeAiMainAction(cur, sInitial, random)
                val hasOpenFromActor = res.run.pendingRequests.any { !it.resolved && it.fromId == sInitial.id }
                if (hasOpenFromActor) {
                    return TurnResult(res.run.copy(aiStepStage = 3), res.lootOutcome)
                }
                val nextRun = advanceDayTurn(res.run)
                return TurnResult(nextRun, res.lootOutcome)
            }

            else -> {
                val hasOpenFromActor = cur.pendingRequests.any { !it.resolved && it.fromId == sInitial.id }
                if (hasOpenFromActor) {
                    return TurnResult(cur)
                }
                return TurnResult(advanceDayTurn(cur))
            }
        }
    }

    private fun pickBestAiEventChoice(
        run: RunSnapshot,
        actor: SurvivorState,
        ev: DayEventState,
        random: Random
    ): DayChoiceState {
        val human = run.livingSurvivors().firstOrNull { it.isHuman }
        val hostileToHuman = human != null && getAffinity(run, actor.id, human.id) <= CRITICAL_DISCORD_THRESHOLD
        val scored = ev.choices.map { c ->
            var score = c.scrapDelta + c.energyDelta + c.ammoDelta * 2 + (c.foodDelta + c.waterDelta) * 4 +
                (c.medDelta + c.antibioticDelta + c.calmDelta) * 7 + c.barricadeDelta / 2 + c.hpDelta - c.stressDelta / 2
            score += if (hostileToHuman) -c.affinityDelta else c.affinityDelta / 2
            if (c.requestHelpItem.isNotBlank()) score -= 4
            c to score
        }
        return if (random.nextInt(100) < 75) {
            scored.maxByOrNull { it.second }?.first ?: ev.choices.first()
        } else {
            ev.choices.random(random)
        }
    }

    private fun performDiscordSabotage(
        run: RunSnapshot,
        saboteur: SurvivorState,
        victim: SurvivorState,
        random: Random
    ): RunSnapshot {
        val aff = getAffinity(run, saboteur.id, victim.id)
        return when (random.nextInt(4)) {
            0 -> if (run.food > 0) {
                val stolen = minOf(run.food, 1 + random.nextInt(2))
                log(
                    run.copy(food = run.food - stolen),
                    ConsoleTag.RECHAZADA,
                    saboteur.name,
                    "¡ROBO POR DISCORDIA ($aff)! ${saboteur.name} escondió comida para sí (-$stolen Comida del almacén)."
                )
            } else {
                val barrHit = minOf(run.barricadeHp, 20)
                log(
                    run.copy(barricadeHp = (run.barricadeHp - barrHit).coerceAtLeast(0)),
                    ConsoleTag.RECHAZADA,
                    saboteur.name,
                    "¡SABOTAJE POR DISCORDIA ($aff)! Aflojó vigas del portón (-$barrHit Barricada)."
                )
            }
            1 -> if (victim.ammo >= 4) {
                val stolen = minOf(victim.ammo, 2 + random.nextInt(2))
                val updated = syncRunAmmoDisplay(
                    run.copy(
                        survivors = run.survivors.map {
                            when (it.id) {
                                victim.id -> it.copy(ammo = (it.ammo - stolen).coerceAtLeast(0))
                                saboteur.id -> it.copy(ammo = it.ammo + stolen)
                                else -> it
                            }
                        }
                    )
                )
                log(
                    updated,
                    ConsoleTag.RECHAZADA,
                    saboteur.name,
                    "¡ROBO POR DISCORDIA ($aff)! Le sustrajo munición a ${victim.name} (-$stolen Munición).",
                    tone = "LOSS"
                )
            } else {
                val barrHit = minOf(run.barricadeHp, 16)
                log(
                    run.copy(barricadeHp = (run.barricadeHp - barrHit).coerceAtLeast(0)),
                    ConsoleTag.RECHAZADA,
                    saboteur.name,
                    "¡SABOTAJE ($aff)! Dañó la traba interior (-$barrHit Barricada).",
                    tone = "LOSS"
                )
            }
            2 -> if (run.sharedScrap > 4) {
                val stolen = minOf(run.sharedScrap, 5 + random.nextInt(5))
                log(
                    run.copy(sharedScrap = run.sharedScrap - stolen),
                    ConsoleTag.RECHAZADA,
                    saboteur.name,
                    "¡ROBO POR DISCORDIA ($aff)! Tomó piezas del taller (-$stolen Chatarra).",
                    tone = "LOSS"
                )
            } else {
                val barrHit = minOf(run.barricadeHp, 14)
                log(
                    run.copy(barricadeHp = (run.barricadeHp - barrHit).coerceAtLeast(0)),
                    ConsoleTag.RECHAZADA,
                    saboteur.name,
                    "¡SABOTAJE ($aff)! Aflojó planchas de acero (-$barrHit Barricada).",
                    tone = "LOSS"
                )
            }
            else -> {
                val barrHit = minOf(run.barricadeHp, 18 + random.nextInt(12))
                log(
                    run.copy(barricadeHp = (run.barricadeHp - barrHit).coerceAtLeast(0)),
                    ConsoleTag.RECHAZADA,
                    saboteur.name,
                    "¡SABOTAJE ($aff)! Cortó tensores de la puerta (-$barrHit Barricada).",
                    tone = "LOSS"
                )
            }
        }
    }

    private fun executeAiMainAction(run: RunSnapshot, s: SurvivorState, random: Random): TurnResult {
        var cur = run
        val hpRatio = if (s.maxHp > 0) s.hp.toFloat() / s.maxHp else 1f
        val maxTier = (1 + cur.nightNumber / 12).coerceIn(1, 3)
        val tier = (1 + random.nextInt(maxTier)).coerceIn(1, 3)

        // If severely hurt or heavily irradiated, rest in shelter!
        if (hpRatio < 0.48f || s.radiationSv >= 72) {
            return restInShelter(cur, s.id)
        }

        // Urgent barricade repair if low
        if (cur.barricadeHp < cur.barricadeMaxHp * 0.55f && cur.sharedScrap >= 12) {
            return TurnResult(repairBarricade(cur, s.id))
        }

        // Determine priority zone across the 8 clean zones
        val neededZoneId = when {
            cur.food < 7 || cur.water < 7 -> "supermercado"
            cur.medkits < 2 -> "hospital"
            cur.antibiotics < 1 || cur.iodineTablets < 1 -> "farmacia"
            cur.petFood < 1 -> "tienda_mascotas"
            s.ammo < 6 -> "armeria"
            cur.sharedScrap < 16 -> "tienda_ropa"
            cur.nightNumber >= 8 -> "base_militar"
            else -> "residencial"
        }

        val livingOthers = cur.livingSurvivors().filter { it.id != s.id }
        val cordialHuman = livingOthers.firstOrNull { it.isHuman && getAffinity(cur, s.id, it.id) > CRITICAL_DISCORD_THRESHOLD }
        val hasExistingOpenInvite = cur.pendingRequests.any { !it.resolved && it.kind == RequestKind.EXPEDICION_GRUPAL }

        val roll = random.nextInt(100)
        val cheapestRoom = cur.rooms.filter { it.level < it.maxLevel }.minByOrNull { it.level }
        return when {
            // Proactively upgrade bunker rooms when scrap allows so shelter progresses beyond Nv.1!
            cheapestRoom != null && cur.sharedScrap >= roomUpgradeCost(cheapestRoom, s) && roll < 38 -> {
                TurnResult(upgradeRoom(cur, s.id, cheapestRoom.id))
            }
            // AI invites living teammates (including humans!) to a group expedition
            roll < 64 && livingOthers.isNotEmpty() && !hasExistingOpenInvite && (cordialHuman != null || livingOthers.isNotEmpty()) -> {
                val inviteRun = createRequest(
                    run = cur,
                    fromId = s.id,
                    kind = RequestKind.EXPEDICION_GRUPAL,
                    zoneId = neededZoneId,
                    difficultyTier = tier,
                    exclusive = false
                )
                TurnResult(inviteRun)
            }
            // Solo raid
            roll < 86 -> {
                resolveExpedition(cur, GameCatalog.zoneById(neededZoneId), listOf(s.id), soloMode = true, difficultyTier = tier, random = random)
            }
            roll < 94 -> guardPerimeter(cur, s.id)
            else -> restInShelter(cur, s.id)
        }
    }

    /**
     * Synchronous turn advance (used by automated tests & multiplayer fallback):
     * runs all remaining AI turns until the next human or Night Combat.
     */
    fun endTurnAndAdvance(
        run: RunSnapshot,
        random: Random = Random.Default,
        autoResolveHumanRequests: Boolean = false
    ): TurnResult {
        if (run.phase != GamePhase.DIA) return TurnResult(run)
        var cur = advanceDayTurn(run)
        var xpAcc = 0
        var safety = 0
        while (cur.phase == GamePhase.DIA && safety < 48) {
            safety++
            while (true) {
                val openReq = cur.pendingRequests.firstOrNull { r ->
                    !r.resolved && r.currentTargetId != null &&
                        cur.survivors.any { it.id == r.currentTargetId && it.lifeStatus == LifeStatus.VIVO }
                } ?: break
                val targetId = openReq.currentTargetId ?: break
                val target = cur.survivors.firstOrNull { it.id == targetId } ?: break
                if (target.isHuman) {
                    if (!autoResolveHumanRequests) {
                        return TurnResult(cur, LootOutcome(xpGain = xpAcc))
                    }
                    val rRes = respondToRequest(cur, targetId, openReq.id, openReq.kind == RequestKind.RESCATE_SECUESTRO, random)
                    cur = rRes.run
                    xpAcc += rRes.lootOutcome.xpGain
                } else {
                    val accept = decideAiRequestResponse(cur, openReq, targetId, random)
                    val rRes = respondToRequest(cur, targetId, openReq.id, accept, random)
                    cur = rRes.run
                    xpAcc += rRes.lootOutcome.xpGain
                }
            }

            val current = cur.currentTurnSurvivor() ?: break
            if (current.isHuman && current.lifeStatus == LifeStatus.VIVO) {
                return TurnResult(cur, LootOutcome(xpGain = xpAcc))
            }
            val stepRes = stepNextAiDayPhase(cur, random)
            cur = stepRes.run
            xpAcc += stepRes.lootOutcome.xpGain
        }
        return TurnResult(cur, LootOutcome(xpGain = xpAcc))
    }

    // --- Turn-Based Night Tactical Combat Simulation ---
    fun beginNightCombat(run: RunSnapshot): RunSnapshot {
        val weather = GameCatalog.weatherForNight(run.nightNumber)
        val livingCount = run.livingSurvivors().size.coerceAtLeast(1)
        val scaleByTeam = 0.65f + 0.35f * livingCount
        val hordeSize = ((10 + run.nightNumber * 5 + (run.nightNumber / 10) * 12) * scaleByTeam).roundToInt()
        val runners = (hordeSize * (0.24f + (run.nightNumber / 250f))).roundToInt().coerceAtLeast(2)
        val specialists = (hordeSize * (0.14f + (run.nightNumber / 300f))).roundToInt().coerceAtLeast(1)
        val shamblers = (hordeSize - runners - specialists).coerceAtLeast(3)
        val total = runners + shamblers + specialists
        val sector = GameCatalog.hordeSector(run.nightNumber)
        val hasBoss = run.nightNumber % 10 == 0
        val bossHp = if (hasBoss) 160 + run.nightNumber * 24 else 0
        val firstLivingIdx = run.survivors.indexOfFirst { it.lifeStatus == LifeStatus.VIVO }.coerceAtLeast(0)

        val next = syncRunAmmoDisplay(
            run.copy(
                phase = GamePhase.NOCHE,
                dayEvent = null,
                mainActionTaken = false,
                aiStepStage = 0,
                turnSummaryLines = emptyList(),
                weather = weather,
                turnIndex = firstLivingIdx,
                survivors = run.survivors.map {
                    it.copy(
                        isGuarding = false,
                        turnActionDone = false,
                        skillCooldownLeft = (it.skillCooldownLeft - 1).coerceAtLeast(0)
                    )
                },
                nightCombat = NightCombatState(
                    active = true,
                    hordeInitial = total,
                    hordeRemaining = total,
                    runnersRemaining = runners,
                    shamblersRemaining = shamblers,
                    specialistsRemaining = specialists,
                    distanceMeters = 120,
                    runnersDistance = 120,
                    specialistsDistance = 120,
                    shamblersDistance = 120,
                    breachPressure = (runners * 2 + specialists * 3).coerceAtMost(95),
                    hordeSector = sector,
                    hordeDmgPerStrike = 10 + run.nightNumber * 2,
                    bossActive = hasBoss,
                    bossName = if (hasBoss) GameCatalog.bossNameForNight(run.nightNumber) else "",
                    bossHp = bossHp,
                    bossMaxHp = bossHp,
                    nightTurnIndex = firstLivingIdx,
                    roundNumber = 1,
                    freezeAdvanceRounds = 0,
                    slowAdvancePct = 0
                )
            )
        )
        val bossAlert = if (hasBoss) "\n¡ALERTA DE JEFE EN EL PORTÓN: ${next.nightCombat.bossName} ($bossHp HP)!" else ""
        val logged = log(
            next,
            ConsoleTag.COMBATE,
            "NOCHE ${run.nightNumber}",
            "═══ CAE LA NOCHE ${run.nightNumber} · ${weather.label.uppercase()} ═══\nA 120m por $sector se detecta una horda de $total hostiles: $runners Corredores, $shamblers Caminantes y $specialists Ácidos/Irradiados.$bossAlert"
        )
        val firstActor = next.survivors[firstLivingIdx]
        return log(
            logged,
            ConsoleTag.TURNO,
            firstActor.name,
            "▶ TURNO NOCTURNO DE ${firstActor.name.uppercase()} (${firstActor.roleId.displayName})."
        )
    }

    fun takeNightAction(
        run: RunSnapshot,
        actorId: String,
        action: NightAction,
        random: Random = Random.Default
    ): TurnResult {
        if (run.phase != GamePhase.NOCHE || !run.nightCombat.active) return TurnResult(run)
        val actor = run.survivors.firstOrNull { it.id == actorId } ?: return TurnResult(run)
        if (actor.lifeStatus != LifeStatus.VIVO) return TurnResult(run)
        if (action == NightAction.CUERPO && run.nightCombat.closestEnemyDistance() > 30) {
            val closest = run.nightCombat.closestEnemyDistance()
            return TurnResult(
                log(run, ConsoleTag.SISTEMA, actor.name, "La horda sigue a ${closest}m: demasiado lejos para golpear cuerpo a cuerpo (≤30m). Usa DISPARAR o CUBRIR.")
            )
        }
        if (action == NightAction.DISPARAR && actor.ammo < 1) {
            return TurnResult(
                log(run, ConsoleTag.SISTEMA, actor.name, "Sin munición propia (0 Munición). Usa CUERPO a ≤30m, CUBRIR o pide munición de día.")
            )
        }
        if (action == NightAction.HABILIDAD) {
            if (actor.skillCooldownLeft > 0) {
                return TurnResult(
                    log(run, ConsoleTag.SISTEMA, actor.name, "${actor.roleId.activeSkillName} sigue en recarga (${actor.skillCooldownLeft} ronda(s)).")
                )
            }
            if (actor.ammo < 3) {
                return TurnResult(
                    log(run, ConsoleTag.SISTEMA, actor.name, "${actor.roleId.activeSkillName} requiere 3 Munición propia (tienes ${actor.ammo}).")
                )
            }
        }

        var xpAcc = 0
        val firstRes = applySingleNightAction(run, actor, action, random)
        var cur = firstRes.run
        if (actor.isHuman) xpAcc += firstRes.lootOutcome.xpGain

        if (cur.nightCombat.hordeRemaining <= 0 && (!cur.nightCombat.bossActive || cur.nightCombat.bossHp <= 0)) {
            val win = finishNightVictory(cur, random)
            return TurnResult(win.run, win.lootOutcome.copy(xpGain = win.lootOutcome.xpGain + xpAcc))
        }

        // Advance through AI survivors until next living HUMAN or end of round
        var idx = cur.turnIndex + 1
        while (idx < cur.survivors.size) {
            val s = cur.survivors[idx]
            if (s.lifeStatus != LifeStatus.VIVO) {
                idx += 1
                continue
            }
            if (s.isHuman) {
                cur = cur.copy(turnIndex = idx, nightCombat = cur.nightCombat.copy(nightTurnIndex = idx))
                cur = log(cur, ConsoleTag.TURNO, s.name, "▶ TURNO NOCTURNO DE ${s.name.uppercase()} (${s.roleId.displayName}).")
                return TurnResult(cur, LootOutcome(xpGain = xpAcc))
            } else {
                val aiAct = chooseAiNightAction(cur, s)
                cur = applySingleNightAction(cur, s, aiAct, random).run
                if (cur.nightCombat.hordeRemaining <= 0 && (!cur.nightCombat.bossActive || cur.nightCombat.bossHp <= 0)) {
                    val win = finishNightVictory(cur, random)
                    return TurnResult(win.run, win.lootOutcome.copy(xpGain = win.lootOutcome.xpGain + xpAcc))
                }
                idx += 1
            }
        }

        cur = resolveHordeCounterattack(cur, random)
        if (cur.livingSurvivors().isEmpty()) {
            val ended = cur.copy(
                phase = GamePhase.FIN_CAMPANA,
                runEnded = true,
                nightCombat = cur.nightCombat.copy(active = false),
                endTitle = "BÚNKER ARRASADO · NOCHE ${cur.nightNumber}/50",
                endSummary = "Todos los sobrevivientes cayeron definitivamente. Tu perfil personal, armas fusionadas, armaduras y mascota se conservan para tus otras campañas."
            )
            return TurnResult(log(ended, ConsoleTag.MUERTE, "FIN", ended.endTitle), LootOutcome(xpGain = xpAcc))
        }

        val nextHumanOrLiving = cur.survivors.indexOfFirst { it.lifeStatus == LifeStatus.VIVO && it.isHuman }
            .takeIf { it >= 0 } ?: cur.survivors.indexOfFirst { it.lifeStatus == LifeStatus.VIVO }
        val nextRound = cur.nightCombat.roundNumber + 1
        val closestDist = cur.nightCombat.closestEnemyDistance()
        cur = cur.copy(
            turnIndex = nextHumanOrLiving,
            survivors = cur.survivors.map { s ->
                s.copy(
                    skillCooldownLeft = (s.skillCooldownLeft - 1).coerceAtLeast(0),
                    isGuarding = false
                )
            },
            nightCombat = cur.nightCombat.copy(
                nightTurnIndex = nextHumanOrLiving,
                roundNumber = nextRound,
                distanceMeters = closestDist
            )
        )
        cur = log(
            cur,
            ConsoleTag.COMBATE,
            "RONDA $nextRound",
            "${formatNightDistances(cur.nightCombat)} · Restan ${cur.nightCombat.hordeRemaining} hostiles${if (cur.nightCombat.bossActive) " + ${cur.nightCombat.bossName} (${cur.nightCombat.bossHp} HP)" else ""}. Barricada: ${cur.barricadeHp}/${cur.barricadeMaxHp}."
        )
        return TurnResult(cur, LootOutcome(xpGain = xpAcc))
    }

    private fun chooseAiNightAction(run: RunSnapshot, s: SurvivorState): NightAction = when {
        s.medicalStatus.needsAntibiotico() && run.antibiotics > 0 -> NightAction.ANTIBIOTICO
        (s.medicalStatus.needsBotiquin() || s.hp < s.maxHp * 0.42f) && run.medkits > 0 -> NightAction.CURAR
        s.radiationSv >= 72 && run.iodineTablets > 0 -> NightAction.PASTILLAS_YODO
        run.barricadeHp < run.barricadeMaxHp * 0.35f && run.sharedScrap >= 10 -> NightAction.REPARAR
        s.skillCooldownLeft == 0 && s.ammo >= 3 -> NightAction.HABILIDAD
        !s.isMelee && s.ammo >= 1 -> NightAction.DISPARAR
        run.nightCombat.closestEnemyDistance() <= 30 -> NightAction.CUERPO
        else -> NightAction.CUBRIR
    }

    private fun distributeKills(
        nc: NightCombatState,
        desiredKills: Int,
        prioritizeFast: Boolean = true
    ): Triple<Int, Int, Int> {
        var r = nc.runnersRemaining
        var sh = nc.shamblersRemaining
        var sp = nc.specialistsRemaining
        var left = desiredKills.coerceAtMost(r + sh + sp)
        if (left <= 0) return Triple(0, 0, 0)
        var kr = 0
        var ksp = 0
        var ksh = 0
        while (left > 0) {
            if (prioritizeFast && r > 0) {
                r--; kr++; left--
            } else if (sp > 0 && (left % 2 == 0 || (r == 0 && sh == 0))) {
                sp--; ksp++; left--
            } else if (sh > 0) {
                sh--; ksh++; left--
            } else if (r > 0) {
                r--; kr++; left--
            } else if (sp > 0) {
                sp--; ksp++; left--
            } else break
        }
        return Triple(kr, ksh, ksp)
    }

    private fun formatNightDistances(nc: NightCombatState): String {
        val parts = buildList {
            if (nc.runnersRemaining > 0) add("Corredores ${if (nc.runnersDistance > 0) "${nc.runnersDistance}m" else "PORTÓN"}")
            if (nc.specialistsRemaining > 0) add("Ácidos ${if (nc.specialistsDistance > 0) "${nc.specialistsDistance}m" else "PORTÓN"}")
            if (nc.shamblersRemaining > 0) add("Caminantes ${if (nc.shamblersDistance > 0) "${nc.shamblersDistance}m" else "PORTÓN"}")
        }
        return parts.joinToString(" · ").ifBlank { "Despejado" }
    }

    private fun distributeKillsByDistance(
        nc: NightCombatState,
        desiredKills: Int
    ): Triple<Int, Int, Int> {
        var r = nc.runnersRemaining
        var sh = nc.shamblersRemaining
        var sp = nc.specialistsRemaining
        var left = desiredKills.coerceAtMost(r + sh + sp)
        if (left <= 0) return Triple(0, 0, 0)
        var kr = 0
        var ksp = 0
        var ksh = 0
        while (left > 0) {
            val closest = listOfNotNull(
                if (r > 0) "R" to nc.runnersDistance else null,
                if (sp > 0) "SP" to nc.specialistsDistance else null,
                if (sh > 0) "SH" to nc.shamblersDistance else null
            ).minByOrNull { it.second }?.first ?: break
            when (closest) {
                "R" -> { r--; kr++; left-- }
                "SP" -> { sp--; ksp++; left-- }
                else -> { sh--; ksh++; left-- }
            }
        }
        return Triple(kr, ksh, ksp)
    }

    private fun formatKillsBreakdown(kr: Int, ksh: Int, ksp: Int, specLabel: String = "Ácido"): String = buildList {
        if (kr > 0) add("$kr Corredor${if (kr > 1) "es" else ""}")
        if (ksh > 0) add("$ksh Caminante${if (ksh > 1) "s" else ""}")
        if (ksp > 0) add("$ksp $specLabel${if (ksp > 1 && !specLabel.endsWith("s")) "s" else ""}")
    }.joinToString(" + ").ifBlank { "0 hostiles" }

    private fun applySingleNightAction(
        run: RunSnapshot,
        actor: SurvivorState,
        action: NightAction,
        random: Random
    ): TurnResult {
        var cur = run
        val nc = cur.nightCombat
        val traumaAtkPenalty = if (actor.medicalStatus == MedicalStatus.TRAUMA) 0.78f else 1.0f
        val radPenalty = if (actor.radiationSv >= 70) 14 else 0
        val crit = random.nextInt(100) < (actor.critChance - cur.weather.accuracyPenalty - radPenalty).coerceAtLeast(4)
        val dmgMult = (if (crit) 1.75f else 1.0f) * traumaAtkPenalty *
            (1f + ((cur.rooms.firstOrNull { it.id == "taller_armas" }?.level ?: 1) - 1) * 0.08f)
        val petStrike = if (actor.petSpecies == PetSpecies.PERRO_K9 || actor.petSpecies == PetSpecies.HURON) 1 + actor.petBonusAtq / 6 else 0

        when (action) {
            NightAction.DISPARAR -> {
                if (actor.ammo < 1) {
                    val fallback = if (nc.closestEnemyDistance() <= 30) NightAction.CUERPO else NightAction.CUBRIR
                    return applySingleNightAction(cur, actor, fallback, random)
                }
                val baseKills = (actor.attack / 13f * dmgMult).roundToInt().coerceAtLeast(1) + petStrike
                val (kr, ksh, ksp) = distributeKillsByDistance(nc, baseKills)
                val kills = kr + ksh + ksp
                val bossDmg = if (nc.bossActive) (actor.attack * 0.9f * dmgMult).roundToInt() else 0
                val xp = kills * 3 + if (bossDmg > 0) 10 else 0
                val remAmmo = (actor.ammo - 1).coerceAtLeast(0)
                cur = syncRunAmmoDisplay(
                    cur.copy(
                        survivors = cur.survivors.map { if (it.id == actor.id) it.copy(ammo = remAmmo) else it },
                        nightCombat = nc.copy(
                            runnersRemaining = (nc.runnersRemaining - kr).coerceAtLeast(0),
                            shamblersRemaining = (nc.shamblersRemaining - ksh).coerceAtLeast(0),
                            specialistsRemaining = (nc.specialistsRemaining - ksp).coerceAtLeast(0),
                            hordeRemaining = (nc.hordeRemaining - kills).coerceAtLeast(0),
                            breachPressure = (nc.breachPressure - kr * 3 - ksp * 4).coerceAtLeast(0),
                            bossHp = (nc.bossHp - bossDmg).coerceAtLeast(0),
                            bossActive = nc.bossActive && (nc.bossHp - bossDmg) > 0,
                            killsThisNight = nc.killsThisNight + kills
                        )
                    )
                )
                return TurnResult(
                    log(cur, ConsoleTag.COMBATE, actor.name, "Disparó con ${actor.weaponName}${if (crit) " ¡CRÍTICO!" else ""} → -1 Munición (quedan $remAmmo) · ¡${formatKillsBreakdown(kr, ksh, ksp)} abatidos! (+$xp XP)${if (bossDmg > 0) " + $bossDmg daño al Jefe" else ""}.", tone = "GAIN"),
                    LootOutcome(xpGain = xp)
                )
            }
            NightAction.CUERPO -> {
                val closest = nc.closestEnemyDistance()
                if (closest > 30) {
                    return TurnResult(
                        log(cur, ConsoleTag.SISTEMA, actor.name, "La horda sigue a ${closest}m: demasiado lejos para golpear cuerpo a cuerpo (≤30m). Usa DISPARAR o CUBRIR.")
                    )
                }
                val meleePower = (actor.secondaryWeaponDamage + actor.attack / 4).coerceAtLeast(18)
                val baseKills = (meleePower / 11f * dmgMult).roundToInt().coerceAtLeast(1) + petStrike
                val (kr, ksh, ksp) = distributeKillsByDistance(nc, baseKills)
                val kills = kr + ksh + ksp
                val fracturePenalty = if (actor.medicalStatus == MedicalStatus.FRACTURA) 10 else 0
                val baseBite = when (actor.roleId) {
                    RoleId.BOMBERO -> 12
                    RoleId.VIGILANTE -> 16
                    RoleId.ATLETA -> 18
                    else -> 28
                }
                val biteChance = baseBite + fracturePenalty
                val bitten = closest == 0 && random.nextInt(100) < biteChance
                val xp = kills * 3 + 2
                var updatedActor = actor
                var note = "Golpeó con ${actor.secondaryWeaponName} (0 Munición) → ¡${formatKillsBreakdown(kr, ksh, ksp)} abatidos! (+$xp XP)"
                if (bitten) {
                    val dmg = (12 + cur.nightNumber - actor.defense / 2 + actor.woundSeverityTurns * 3).coerceAtLeast(5)
                    val nhp = (actor.hp - dmg).coerceAtLeast(0)
                    val rollWound = random.nextInt(100)
                    val woundApplied = when {
                        rollWound < 32 -> MedicalStatus.INFECCION
                        rollWound < 68 -> MedicalStatus.SANGRADO
                        rollWound < 88 -> MedicalStatus.TRAUMA
                        else -> MedicalStatus.FRACTURA
                    }
                    updatedActor = actor.copy(
                        hp = nhp,
                        radiationSv = (actor.radiationSv + 6).coerceAtMost(100),
                        medicalStatus = woundApplied,
                        woundSeverityTurns = maxOf(1, actor.woundSeverityTurns),
                        lifeStatus = if (nhp <= 0) LifeStatus.MUERTO else LifeStatus.VIVO
                    )
                    note += " — ¡CONTACTO CERCANO (-$dmg HP, +6 Sv → ${woundApplied.label})!"
                }
                cur = cur.copy(
                    survivors = cur.survivors.map { if (it.id == actor.id) updatedActor else it },
                    nightCombat = nc.copy(
                        runnersRemaining = (nc.runnersRemaining - kr).coerceAtLeast(0),
                        shamblersRemaining = (nc.shamblersRemaining - ksh).coerceAtLeast(0),
                        specialistsRemaining = (nc.specialistsRemaining - ksp).coerceAtLeast(0),
                        hordeRemaining = (nc.hordeRemaining - kills).coerceAtLeast(0),
                        killsThisNight = nc.killsThisNight + kills,
                        bitesThisNight = nc.bitesThisNight + if (bitten) 1 else 0
                    )
                )
                return TurnResult(
                    log(cur, if (bitten) ConsoleTag.INFECCION else ConsoleTag.COMBATE, actor.name, note),
                    LootOutcome(xpGain = xp)
                )
            }
            NightAction.HABILIDAD -> {
                if (actor.skillCooldownLeft > 0 || actor.ammo < 3) {
                    val fallback = if (nc.closestEnemyDistance() <= 30) NightAction.CUERPO else NightAction.CUBRIR
                    return applySingleNightAction(cur, actor, fallback, random)
                }
                val killDivisor = when (actor.roleId) {
                    RoleId.FRANCOTIRADOR -> 5.5f
                    RoleId.POLICIA -> 6.0f
                    RoleId.ATLETA -> 6.5f
                    RoleId.BOMBERO, RoleId.SAQUEADOR -> 7.0f
                    else -> 8.5f
                }
                val baseKills = (actor.attack / killDivisor * dmgMult).roundToInt().coerceAtLeast(3) + petStrike
                val (kr, ksh, ksp) = distributeKills(nc, baseKills, prioritizeFast = true)
                val kills = kr + ksh + ksp
                val bossMult = if (actor.roleId == RoleId.FRANCOTIRADOR) 2.5f else 1.5f
                val bossDmg = if (nc.bossActive) (actor.attack * bossMult).roundToInt() else 0

                val healGroup = when (actor.roleId) {
                    RoleId.MEDICO -> 36
                    RoleId.QUIMICO -> 30
                    RoleId.COCINERO -> 26
                    else -> 0
                }
                val radFlushGroup = when (actor.roleId) {
                    RoleId.QUIMICO -> 15
                    RoleId.MEDICO -> 10
                    else -> 0
                }
                val rationBoost = if (actor.roleId == RoleId.COCINERO) 12 else 0
                val barrFix = when (actor.roleId) {
                    RoleId.MECANICO -> 85
                    RoleId.VIGILANTE -> 40
                    else -> 0
                }
                val scrapBonus = if (actor.roleId == RoleId.SAQUEADOR) 8 else 0
                val pushMeters = if (actor.roleId == RoleId.BOMBERO) 40 else 0
                val freezeAdd = if (actor.roleId == RoleId.RADIO) 1 else 0
                val slowPct = if (actor.roleId == RoleId.EXPLORADOR) 50 else nc.slowAdvancePct
                val detoxTeam = actor.roleId == RoleId.QUIMICO || actor.roleId == RoleId.MEDICO
                val xp = kills * 3 + 9

                val nRunRem = (nc.runnersRemaining - kr).coerceAtLeast(0)
                val nShambRem = (nc.shamblersRemaining - ksh).coerceAtLeast(0)
                val nSpecRem = (nc.specialistsRemaining - ksp).coerceAtLeast(0)
                val nRunDist = if (nRunRem > 0) (nc.runnersDistance + pushMeters).coerceAtMost(120) else nc.runnersDistance
                val nSpecDist = if (nSpecRem > 0) (nc.specialistsDistance + pushMeters).coerceAtMost(120) else nc.specialistsDistance
                val nShambDist = if (nShambRem > 0) (nc.shamblersDistance + pushMeters).coerceAtMost(120) else nc.shamblersDistance
                val nClosest = listOfNotNull(
                    if (nRunRem > 0) nRunDist else null,
                    if (nSpecRem > 0) nSpecDist else null,
                    if (nShambRem > 0) nShambDist else null
                ).minOrNull() ?: 0

                val remAmmo = (actor.ammo - 3).coerceAtLeast(0)
                cur = syncRunAmmoDisplay(
                    cur.copy(
                        sharedScrap = cur.sharedScrap + scrapBonus,
                        barricadeHp = (cur.barricadeHp + barrFix).coerceAtMost(cur.barricadeMaxHp),
                        survivors = cur.survivors.map { s ->
                            val cleaned = if (detoxTeam && s.medicalStatus != MedicalStatus.SANO) {
                                if (actor.roleId == RoleId.MEDICO) s.medicalStatus == MedicalStatus.HERIDO || s.medicalStatus == MedicalStatus.ENFERMO
                                else s.medicalStatus == MedicalStatus.ENFERMO || s.medicalStatus == MedicalStatus.SANGRADO
                            } else false
                            when {
                                s.id == actor.id -> s.copy(
                                    ammo = remAmmo,
                                    skillCooldownLeft = actor.roleId.skillCooldownTurns,
                                    isGuarding = actor.roleId in setOf(RoleId.BOMBERO, RoleId.VIGILANTE, RoleId.ATLETA, RoleId.EXPLORADOR),
                                    hp = (s.hp + healGroup).coerceAtMost(s.maxHp),
                                    hunger = (s.hunger + rationBoost).coerceAtMost(100),
                                    thirst = (s.thirst + rationBoost).coerceAtMost(100),
                                    radiationSv = (s.radiationSv - radFlushGroup).coerceAtLeast(0),
                                    medicalStatus = if (cleaned) MedicalStatus.SANO else s.medicalStatus,
                                    woundSeverityTurns = if (cleaned) 0 else s.woundSeverityTurns
                                )
                                s.lifeStatus == LifeStatus.VIVO -> s.copy(
                                    isGuarding = if (actor.roleId == RoleId.VIGILANTE) true else s.isGuarding,
                                    hp = (s.hp + healGroup).coerceAtMost(s.maxHp),
                                    hunger = (s.hunger + rationBoost).coerceAtMost(100),
                                    thirst = (s.thirst + rationBoost).coerceAtMost(100),
                                    radiationSv = (s.radiationSv - radFlushGroup).coerceAtLeast(0),
                                    medicalStatus = if (cleaned) MedicalStatus.SANO else s.medicalStatus,
                                    woundSeverityTurns = if (cleaned) 0 else s.woundSeverityTurns
                                )
                                else -> s
                            }
                        },
                        nightCombat = nc.copy(
                            runnersRemaining = nRunRem,
                            shamblersRemaining = nShambRem,
                            specialistsRemaining = nSpecRem,
                            hordeRemaining = (nc.hordeRemaining - kills).coerceAtLeast(0),
                            runnersDistance = nRunDist,
                            specialistsDistance = nSpecDist,
                            shamblersDistance = nShambDist,
                            distanceMeters = nClosest,
                            breachPressure = (nc.breachPressure - kills * 3 - if (barrFix > 0) 15 else 0).coerceAtLeast(0),
                            bossHp = (nc.bossHp - bossDmg).coerceAtLeast(0),
                            bossActive = nc.bossActive && (nc.bossHp - bossDmg) > 0,
                            killsThisNight = nc.killsThisNight + kills,
                            freezeAdvanceRounds = (nc.freezeAdvanceRounds + freezeAdd).coerceAtMost(2),
                            slowAdvancePct = slowPct
                        )
                    )
                )
                val extras = buildList {
                    if (healGroup > 0) add("+$healGroup HP grupo")
                    if (radFlushGroup > 0) add("-$radFlushGroup Sv")
                    if (rationBoost > 0) add("+$rationBoost% Hambre/Sed")
                    if (barrFix > 0) add("+$barrFix Barricada")
                    if (scrapBonus > 0) add("+$scrapBonus Chatarra")
                    if (pushMeters > 0) add("retroceso +${pushMeters}m")
                    if (freezeAdd > 0) add("horda inmovilizada 1 ronda")
                    if (slowPct > 0 && actor.roleId == RoleId.EXPLORADOR) add("avance ralentizado 50%")
                    if (bossDmg > 0) add("+$bossDmg daño al Jefe")
                }.joinToString(", ")
                val extraSuffix = if (extras.isNotBlank()) " · $extras" else ""
                return TurnResult(
                    log(cur, ConsoleTag.ACCION, actor.name, "activa ${actor.roleId.activeSkillName} (-3 Munición, quedan $remAmmo · CD ${actor.roleId.skillCooldownTurns}t): abate ${formatKillsBreakdown(kr, ksh, ksp)}$extraSuffix (+$xp XP).", tone = "GAIN"),
                    LootOutcome(xpGain = xp)
                )
            }
            NightAction.CURAR -> {
                val target = cur.survivors.filter { it.lifeStatus == LifeStatus.VIVO }.minByOrNull { it.hp.toFloat() / it.maxHp } ?: actor
                return TurnResult(useConsumable(cur, target.id, ResourceItemType.BOTIQUIN), LootOutcome(xpGain = 4))
            }
            NightAction.ANTIBIOTICO -> {
                val target = cur.survivors.firstOrNull { it.lifeStatus == LifeStatus.VIVO && it.medicalStatus.needsAntibiotico() } ?: actor
                return TurnResult(useConsumable(cur, target.id, ResourceItemType.ANTIBIOTICO), LootOutcome(xpGain = 4))
            }
            NightAction.PASTILLAS_YODO -> {
                val target = cur.survivors.filter { it.lifeStatus == LifeStatus.VIVO }.maxByOrNull { it.radiationSv } ?: actor
                return TurnResult(useConsumable(cur, target.id, ResourceItemType.PASTILLAS_YODO), LootOutcome(xpGain = 4))
            }
            NightAction.REPARAR -> return TurnResult(repairBarricade(cur, actor.id), LootOutcome(xpGain = 6))
            NightAction.CUBRIR -> {
                cur = cur.copy(survivors = cur.survivors.map { if (it.id == actor.id) it.copy(isGuarding = true) else it })
                return TurnResult(log(cur, ConsoleTag.ACCION, actor.name, "cubre el flanco tras las planchas de acero (-50% daño recibido)."))
            }
        }
    }

    private fun resolveHordeCounterattack(run: RunSnapshot, random: Random): RunSnapshot {
        val nc = run.nightCombat
        val frozen = nc.freezeAdvanceRounds > 0
        val slowFactor = if (frozen) 0f else if (nc.slowAdvancePct > 0) (100 - nc.slowAdvancePct).coerceIn(20, 100) / 100f else 1f
        val runSpeed = if (frozen) 0 else ((58 + run.nightNumber / 4) * slowFactor).roundToInt()
        val specSpeed = if (frozen) 0 else ((42 + run.nightNumber / 5) * slowFactor).roundToInt()
        val shambSpeed = if (frozen) 0 else ((32 + run.nightNumber / 6) * slowFactor).roundToInt()

        val nRunDist = if (nc.runnersRemaining > 0) (nc.runnersDistance - runSpeed).coerceAtLeast(0) else nc.runnersDistance
        val nSpecDist = if (nc.specialistsRemaining > 0) (nc.specialistsDistance - specSpeed).coerceAtLeast(0) else nc.specialistsDistance
        val nShambDist = if (nc.shamblersRemaining > 0) (nc.shamblersDistance - shambSpeed).coerceAtLeast(0) else nc.shamblersDistance

        val movedNc = nc.copy(
            runnersDistance = nRunDist,
            specialistsDistance = nSpecDist,
            shamblersDistance = nShambDist,
            distanceMeters = listOfNotNull(
                if (nc.runnersRemaining > 0) nRunDist else null,
                if (nc.specialistsRemaining > 0) nSpecDist else null,
                if (nc.shamblersRemaining > 0) nShambDist else null
            ).minOrNull() ?: 0,
            freezeAdvanceRounds = (nc.freezeAdvanceRounds - 1).coerceAtLeast(0),
            slowAdvancePct = 0
        )

        val runnersAtGate = if (nRunDist == 0) nc.runnersRemaining else 0
        val specsAtGate = if (nSpecDist == 0) nc.specialistsRemaining else 0
        val shambAtGate = if (nShambDist == 0) nc.shamblersRemaining else 0
        val bossAtGate = nc.bossActive && movedNc.distanceMeters == 0
        val totalAtGate = runnersAtGate + specsAtGate + shambAtGate
        val rangedAcid = !frozen && nc.specialistsRemaining > 0 && nSpecDist in 1..60

        val vigilanteInTeam = run.livingSurvivors().any { it.roleId == RoleId.VIGILANTE }
        val mecanicoInTeam = run.livingSurvivors().any { it.roleId == RoleId.MECANICO }
        var barrDmg = 0
        if (totalAtGate > 0 || bossAtGate) {
            val basePressure = (runnersAtGate * 1.9f + shambAtGate * 1.2f + specsAtGate * 2.1f + if (bossAtGate) 32f else 0f) * run.weather.enemyDmgMult
            val defMult = (if (vigilanteInTeam) 0.78f else 1f) * (if (mecanicoInTeam) 0.85f else 1f)
            barrDmg = ((basePressure * 0.58f) * defMult).roundToInt().coerceAtLeast(5)
        } else if (rangedAcid) {
            barrDmg = (nc.specialistsRemaining * 0.75f * run.weather.enemyDmgMult).roundToInt().coerceAtLeast(2)
        }

        val newBarr = (run.barricadeHp - barrDmg).coerceAtLeast(0)
        var cur = run.copy(
            barricadeHp = newBarr,
            nightCombat = movedNc.copy(
                breachPressure = if (totalAtGate > 0) (nc.breachPressure + 8).coerceIn(0, 100) else nc.breachPressure
            )
        )

        cur = if (frozen) {
            log(
                cur,
                ConsoleTag.COMBATE,
                "ATURDIMIENTO",
                "¡Señal PEM activa! La horda quedó paralizada → ${formatNightDistances(movedNc)} (0 daño al portón)."
            )
        } else if (barrDmg == 0) {
            log(
                cur,
                ConsoleTag.COMBATE,
                "AVANCE",
                "La horda avanza → ${formatNightDistances(movedNc)}. ¡El portón sigue intacto esta ronda (0 daño)!"
            )
        } else if (totalAtGate == 0 && !bossAtGate && rangedAcid) {
            log(
                cur,
                ConsoleTag.COMBATE,
                "AVANCE",
                "Avance → ${formatNightDistances(movedNc)}. Salpicadura ácida cercana: -$barrDmg HP Barricada ($newBarr/${cur.barricadeMaxHp})."
            )
        } else {
            log(
                cur,
                ConsoleTag.COMBATE,
                "OLEADA",
                "¡${totalAtGate} hostiles golpean el PORTÓN! -$barrDmg HP Barricada (queda $newBarr/${cur.barricadeMaxHp})."
            )
        }

        // Bleeding / infection ticks hit inside combat if untreated!
        cur.livingSurvivors().filter { it.medicalStatus == MedicalStatus.SANGRADO || it.medicalStatus == MedicalStatus.INFECCION }
            .forEach { w -> cur = applyPendingWoundConsequences(cur, w.id) }

        if (newBarr <= 0) {
            val targets = cur.livingSurvivors().shuffled(random).take(2).map { it.id }.toSet()
            var deaths = 0
            val nextSurv = cur.survivors.map { s ->
                if (s.id !in targets) return@map s
                val untreatedAmp = s.woundSeverityTurns * 4
                val raw = (nc.hordeDmgPerStrike + untreatedAmp + if (nc.bossActive) 18 else 0) * if (s.isGuarding) 0.5f else 1f
                val dmg = (raw - s.defense * 0.6f).roundToInt().coerceAtLeast(6)
                val nhp = (s.hp - dmg).coerceAtLeast(0)
                val roll = random.nextInt(100)
                val newWound = when {
                    roll < 30 -> MedicalStatus.INFECCION
                    roll < 64 -> MedicalStatus.SANGRADO
                    s.medicalStatus == MedicalStatus.SANO -> MedicalStatus.TRAUMA
                    else -> s.medicalStatus
                }
                if (nhp <= 0) deaths += 1
                s.copy(
                    hp = nhp,
                    radiationSv = (s.radiationSv + 6).coerceAtMost(100),
                    medicalStatus = newWound,
                    woundSeverityTurns = if (newWound != MedicalStatus.SANO) maxOf(1, s.woundSeverityTurns) else 0,
                    lifeStatus = if (nhp <= 0) LifeStatus.MUERTO else LifeStatus.VIVO
                )
            }
            cur = cur.copy(survivors = nextSurv, totalDeaths = cur.totalDeaths + deaths)
            cur = log(cur, ConsoleTag.INFECCION, "BRECHA", "¡La barricada cedió! La horda desborda la entrada e hiere a ${targets.size} sobreviviente(s)${if (deaths > 0) " ($deaths muerte(s) definitiva(s)!)" else "."}")
        }
        return cur
    }

    private fun finishNightVictory(run: RunSnapshot, random: Random = Random.Default): TurnResult {
        val nextNight = run.nightNumber + 1
        val huertoLvl = run.rooms.firstOrNull { it.id == "huerto" }?.level ?: 1
        val enfLvl = run.rooms.firstOrNull { it.id == "enfermeria" }?.level ?: 1
        val descLvl = run.rooms.firstOrNull { it.id == "sala_descanso" }?.level ?: 1
        val hasCocinero = run.livingSurvivors().any { it.roleId == RoleId.COCINERO }
        val hasRadio = run.livingSurvivors().any { it.roleId == RoleId.RADIO }

        val scrapReward = 12 + run.nightCombat.killsThisNight / 2 + if (run.nightNumber % 10 == 0) 28 else 0
        val rawXpReward = 26 + run.nightCombat.killsThisNight * 2 + if (run.nightNumber % 10 == 0) 75 else 0
        val xpReward = if (hasRadio) (rawXpReward * 1.15f).roundToInt() else rawXpReward

        // Night closing group chronicle + random dawn event!
        val chronicle = GameCatalog.pickNightChronicle(run.nightNumber, random)
        val extraChefRation = if (hasCocinero && huertoLvl >= 1) 1 else 0

        var infectionDeaths = 0
        val dawnSurvivors = run.survivors.map { s ->
            if (s.lifeStatus != LifeStatus.VIVO) return@map s
            val newHunger = (s.hunger - 14).coerceAtLeast(0)
            val newThirst = (s.thirst - 16).coerceAtLeast(0)
            val starveDmg = (if (newHunger == 0) 12 else 0) + (if (newThirst == 0) 14 else 0)
            val woundDmg = when (s.medicalStatus) {
                MedicalStatus.INFECCION -> (16 + s.woundSeverityTurns * 3 - enfLvl * 2).coerceAtLeast(8)
                MedicalStatus.SANGRADO -> (10 + s.woundSeverityTurns * 2 - enfLvl * 2).coerceAtLeast(4)
                MedicalStatus.ENFERMO, MedicalStatus.TRAUMA, MedicalStatus.FRACTURA, MedicalStatus.HERIDO -> (5 - enfLvl).coerceAtLeast(2)
                MedicalStatus.SANO -> 0
            }
            val heal = if (s.medicalStatus == MedicalStatus.SANO) enfLvl * 5 else 0
            val radWeather = if (run.weather == WeatherType.TORMENTA_RAD || run.weather == WeatherType.LLUVIA_ACIDA) 5 else 0
            val radDecay = descLvl * 2 + s.radiationResistance / 6
            val nRad = (s.radiationSv + radWeather - radDecay).coerceIn(0, 100)
            val radDmg = if (nRad >= 85) 8 else 0
            val nhp = (s.hp + heal + chronicle.hpDeltaAll - starveDmg - woundDmg - radDmg).coerceIn(0, s.maxHp)
            if (nhp <= 0) infectionDeaths += 1
            val k9AmmoSniff = if (nhp > 0 && s.petSpecies == PetSpecies.PERRO_K9) 1 else 0
            s.copy(
                ammo = (s.ammo + chronicle.ammoDelta + k9AmmoSniff).coerceAtLeast(0),
                hp = nhp,
                hunger = newHunger,
                thirst = newThirst,
                radiationSv = nRad,
                lifeStatus = if (nhp <= 0) LifeStatus.MUERTO else LifeStatus.VIVO,
                turnActionDone = false,
                isGuarding = false
            )
        }

        val firstHumanIdx = dawnSurvivors.indexOfFirst { it.lifeStatus == LifeStatus.VIVO && it.isHuman }
            .takeIf { it >= 0 } ?: dawnSurvivors.indexOfFirst { it.lifeStatus == LifeStatus.VIVO }.coerceAtLeast(0)

        val foodGain = huertoLvl - 1 + extraChefRation + chronicle.foodDelta
        val waterGain = huertoLvl - 1 + extraChefRation + chronicle.waterDelta
        var next = syncRunAmmoDisplay(
            run.copy(
                nightNumber = nextNight,
                phase = if (dawnSurvivors.none { it.lifeStatus == LifeStatus.VIVO }) GamePhase.FIN_CAMPANA else GamePhase.DIA,
                dayStage = DayStage.SITUACION,
                mainActionTaken = false,
                aiStepStage = 0,
                turnSummaryLines = emptyList(),
                weather = GameCatalog.weatherForNight(nextNight),
                food = (run.food + foodGain).coerceAtLeast(0),
                water = (run.water + waterGain).coerceAtLeast(0),
                medkits = (run.medkits + chronicle.medDelta).coerceAtLeast(0),
                iodineTablets = (run.iodineTablets + chronicle.calmDelta).coerceAtLeast(0),
                sharedScrap = (run.sharedScrap + scrapReward + chronicle.scrapDelta).coerceAtLeast(0),
                barricadeHp = (run.barricadeHp + chronicle.barricadeDelta + dawnSurvivors.count { it.petSpecies == PetSpecies.MINI_BOT } * 8).coerceIn(0, run.barricadeMaxHp),
                survivors = dawnSurvivors,
                turnIndex = firstHumanIdx,
                nightCombat = NightCombatState(),
                totalRunKills = run.totalRunKills + run.nightCombat.killsThisNight,
                totalDeaths = run.totalDeaths + infectionDeaths,
                runVictory50 = run.nightNumber == 50 || run.runVictory50
            )
        )
        val isMilestoneNight = run.nightNumber % 5 == 0 || run.nightCombat.bossActive
        val nightGearDanger = (1 + (run.nightNumber - 1) / 8).coerceIn(1, 5)
        val nightTheme = when {
            run.nightCombat.bossActive || run.nightNumber >= 15 -> LootTheme.MILITAR
            run.nightNumber >= 6 -> LootTheme.POLICIAL
            else -> listOf(LootTheme.CIVIL, LootTheme.SUPERVIVENCIA, LootTheme.INDUSTRIAL).random(random)
        }
        val avgLuck = dawnSurvivors.filter { it.lifeStatus == LifeStatus.VIVO }.maxOfOrNull { it.petBonusLoot / 4 } ?: 0
        var nightWeaponId: String? = null
        var nightWeaponRarity: ItemRarity? = null
        var nightArmorId: String? = null
        var nightArmorRarity: ItemRarity? = null
        val armorRollPct = (45 + run.nightNumber * 3 + avgLuck).coerceAtMost(95)
        val weaponRollPct = (40 + run.nightNumber * 3 + avgLuck).coerceAtMost(95)
        if (isMilestoneNight || random.nextInt(100) < armorRollPct) {
            nightArmorId = GameCatalog.pickThematicArmor(nightTheme, nightGearDanger, random).id
            nightArmorRarity = ProfileProgression.rollRarity(nightGearDanger, avgLuck, random)
        }
        if (isMilestoneNight || random.nextInt(100) < weaponRollPct) {
            nightWeaponId = GameCatalog.pickThematicWeapon(nightTheme, nightGearDanger, random).id
            nightWeaponRarity = ProfileProgression.rollRarity(nightGearDanger, avgLuck, random)
        }

        val (dynTitle, dynBody) = GameCatalog.buildDynamicDawnChronicle(next)
        next = log(next, ConsoleTag.HISTORIA, "CRÓNICA", "$dynTitle\n$dynBody")
        val livingK9 = dawnSurvivors.count { it.lifeStatus == LifeStatus.VIVO && it.petSpecies == PetSpecies.PERRO_K9 }
        val dawnGains = buildList {
            if (scrapReward + chronicle.scrapDelta > 0) add("+${scrapReward + chronicle.scrapDelta} Chatarra")
            if (chronicle.ammoDelta > 0) add("+${chronicle.ammoDelta} Munición c/u")
            if (livingK9 > 0) add("+$livingK9 Munición (Perro K9)")
            if (foodGain > 0) add("+$foodGain Comida")
            if (waterGain > 0) add("+$waterGain Agua")
            if (nightWeaponId != null) add("ARMA: ${GameCatalog.weaponById(nightWeaponId).name} (${nightWeaponRarity?.label})")
            if (nightArmorId != null) add("EQUIPO: ${GameCatalog.armorById(nightArmorId).name} (${nightArmorRarity?.label})")
            add("+$xpReward XP")
        }
        val dawnLosses = buildList {
            if (infectionDeaths > 0) add("$infectionDeaths bajas al alba")
            if (chronicle.barricadeDelta < 0) add("${chronicle.barricadeDelta} Barricada")
        }
        next = logColorSummary(
            next,
            "AMANECER DÍA $nextNight / 50",
            dawnGains,
            dawnLosses,
            listOf("Chatarra" to (scrapReward + chronicle.scrapDelta))
        )
        next = log(next, ConsoleTag.HISTORIA, "FM-86", GameCatalog.storySnippetForNight(nextNight))
        val firstLiving = next.survivors.getOrNull(firstHumanIdx)
        if (firstLiving != null && next.phase == GamePhase.DIA) {
            next = log(next, ConsoleTag.TURNO, firstLiving.name, "▶ TURNO DE ${firstLiving.name.uppercase()} · ${firstLiving.roleId.displayName}.")
        }
        return TurnResult(
            next,
            LootOutcome(
                weaponId = nightWeaponId,
                weaponRarity = nightWeaponRarity,
                armorId = nightArmorId,
                armorRarity = nightArmorRarity,
                xpGain = xpReward,
                personalScrapGain = 0
            )
        )
    }

    fun surrenderCampaign(run: RunSnapshot): RunSnapshot {
        val ended = run.copy(
            phase = GamePhase.FIN_CAMPANA,
            runEnded = true,
            nightCombat = run.nightCombat.copy(active = false),
            endTitle = "RENDICIÓN · NOCHE ${run.nightNumber}/50",
            endSummary = "Cerraste esta campaña. Tu perfil personal, nivel, armas fusionadas y mascota se conservan para las demás ranuras."
        )
        return log(ended, ConsoleTag.MUERTE, "FIN", ended.endTitle)
    }

    private fun markActionDone(list: List<SurvivorState>, id: String): List<SurvivorState> =
        list.map { if (it.id == id) it.copy(turnActionDone = true) else it }
}
