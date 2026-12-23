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
        text: String
    ): RunSnapshot {
        val entry = ConsoleEntry(
            id = "log_${UUID.randomUUID().toString().take(8)}",
            nightNumber = run.nightNumber,
            phase = run.phase,
            tag = tag,
            author = author,
            text = text
        )
        return run.copy(consoleLog = (listOf(entry) + run.consoleLog).take(MAX_LOG_ENTRIES))
    }

    fun startNewRun(
        roomName: String,
        isMultiplayer: Boolean,
        betrayalEnabled: Boolean,
        humanSurvivors: List<SurvivorState>,
        lockedRoleId: RoleId = humanSurvivors.firstOrNull()?.roleId ?: RoleId.MEDICO
    ): RunSnapshot {
        val neededAi = (GameCatalog.TOTAL_SURVIVORS - humanSurvivors.size).coerceAtLeast(0)
        val excludeIds = humanSurvivors.map { it.id }.toSet()
        val all = (humanSurvivors + GameCatalog.buildAiSurvivors(excludeIds, neededAi)).take(GameCatalog.TOTAL_SURVIVORS)

        val initAffinities = mutableMapOf<String, Int>()
        for (i in all.indices) {
            for (j in i + 1 until all.size) {
                initAffinities[affinityKey(all[i].id, all[j].id)] = if (betrayalEnabled) 0 else 10
            }
        }

        val base = RunSnapshot(
            sessionId = UUID.randomUUID().toString(),
            roomName = roomName,
            lockedRoleId = lockedRoleId,
            isMultiplayer = isMultiplayer,
            betrayalEnabled = betrayalEnabled,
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
            energy = 28,
            ammo = 34,
            sharedScrap = 28,
            medkits = 2,
            antibiotics = 1,
            calmingItems = 2,
            noiseLevel = 14,
            barricadeHp = 210,
            barricadeMaxHp = 210,
            rooms = GameCatalog.initialRooms(),
            survivors = all,
            turnIndex = 0,
            affinities = initAffinities
        )
        val withIntro = log(
            base,
            ConsoleTag.HISTORIA,
            "FM-86",
            "DÍA 1 / 50 · ${GameCatalog.storySnippetForNight(1)}"
        )
        return log(
            withIntro,
            ConsoleTag.SISTEMA,
            "BÚNKER",
            "Refugio sellado con ${all.size} sobrevivientes (${humanSurvivors.size} humano(s) + ${neededAi} IA). Rol fijado: ${lockedRoleId.displayName}. Turno de ${all.first().name}."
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
        val cost = if (actor.roleId == RoleId.MECANICO) 8 else 12
        if (run.sharedScrap < cost || run.barricadeHp >= run.barricadeMaxHp) {
            return log(run, ConsoleTag.SISTEMA, actor.name, "La barricada ya está al máximo o falta chatarra ($cost).")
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
        val baseCalm = 8 + (descLvl - 1) * 2 + actor.antiStress / 5
        val targetHp = (actor.hp + baseHeal).coerceAtMost(actor.maxHp)
        val actualHeal = targetHp - actor.hp
        val targetStress = (actor.stress - baseCalm).coerceAtLeast(0)
        val actualCalm = actor.stress - targetStress
        val hungerLoss = 4
        val thirstLoss = 4
        val xp = 6

        val summary = "Descanso en búnker: +$actualHeal HP, -$actualCalm Estrés, -$hungerLoss Hambre, -$thirstLoss Sed, +$xp XP"
        val updated = actor.copy(
            hp = targetHp,
            stress = targetStress,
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
            "descansó en el búnker (+$actualHeal HP, -$actualCalm Estrés, -$hungerLoss Hambre, -$thirstLoss Sed, +$xp XP)."
        )
        return TurnResult(logged, LootOutcome(xpGain = xp))
    }

    fun guardPerimeter(run: RunSnapshot, actorId: String): TurnResult {
        val actor = run.survivors.firstOrNull { it.id == actorId } ?: return TurnResult(run)
        if (run.phase != GamePhase.DIA || actor.lifeStatus != LifeStatus.VIVO) return TurnResult(run)
        if (actor.isHuman && run.mainActionTaken) {
            return TurnResult(log(run, ConsoleTag.SISTEMA, actor.name, "Ya realizaste tu acción principal de este turno."))
        }
        val noiseDrop = (9 + actor.noiseReduce / 2).coerceAtMost(run.noiseLevel)
        val barrBonus = (run.barricadeHp + 10).coerceAtMost(run.barricadeMaxHp) - run.barricadeHp
        val xp = 8
        val summary = "Guardia silenciosa: -$noiseDrop Ruido, +$barrBonus Barricada, -4 Estrés, +$xp XP"
        val next = run.copy(
            noiseLevel = (run.noiseLevel - noiseDrop).coerceAtLeast(0),
            barricadeHp = run.barricadeHp + barrBonus,
            survivors = run.survivors.map {
                if (it.id == actorId) it.copy(
                    isGuarding = true,
                    stress = (it.stress - 4).coerceAtLeast(0),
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
            "montó guardia silenciosa en cerraduras (-$noiseDrop Ruido, +$barrBonus Barricada, -4 Estrés, +$xp XP)."
        )
        return TurnResult(logged, LootOutcome(xpGain = xp))
    }

    fun useConsumable(run: RunSnapshot, actorId: String, item: ResourceItemType): RunSnapshot {
        val actor = run.survivors.firstOrNull { it.id == actorId } ?: return run
        var food = run.food
        var water = run.water
        var med = run.medkits
        var anti = run.antibiotics
        var calm = run.calmingItems
        var updated = actor
        val msg: String
        val summaryLine: String

        when (item) {
            ResourceItemType.COMIDA -> {
                if (food <= 0) return log(run, ConsoleTag.SISTEMA, actor.name, "No queda comida en el almacén.")
                food -= 1
                val bonus = if (actor.roleId == RoleId.COCINERO) 12 else 0
                val nhp = (actor.hp + 10 + bonus / 2).coerceAtMost(actor.maxHp)
                val nhung = (actor.hunger + 35 + bonus).coerceAtMost(100)
                val nstr = (actor.stress - if (actor.roleId == RoleId.COCINERO) 6 else 0).coerceAtLeast(0)
                updated = actor.copy(hunger = nhung, hp = nhp, stress = nstr)
                msg = "comió 1 ración (-1 Comida, +${nhung - actor.hunger} Saciedad, +${nhp - actor.hp} HP)."
                summaryLine = "Consumo: -1 Comida, +${nhp - actor.hp} HP"
            }
            ResourceItemType.AGUA -> {
                if (water <= 0) return log(run, ConsoleTag.SISTEMA, actor.name, "No queda agua potable.")
                water -= 1
                val nthirst = (actor.thirst + 40).coerceAtMost(100)
                val nstr = (actor.stress - 6).coerceAtLeast(0)
                updated = actor.copy(thirst = nthirst, stress = nstr)
                msg = "bebió 1 agua (-1 Agua, +${nthirst - actor.thirst} Hidratación, -${actor.stress - nstr} Estrés)."
                summaryLine = "Consumo: -1 Agua, -${actor.stress - nstr} Estrés"
            }
            ResourceItemType.BOTIQUIN -> {
                if (med <= 0) return log(run, ConsoleTag.SISTEMA, actor.name, "No quedan botiquines.")
                med -= 1
                val heal = if (actor.roleId == RoleId.MEDICO) 75 else 55
                val nhp = (actor.hp + heal).coerceAtMost(actor.maxHp)
                val nextMed = if (actor.medicalStatus == MedicalStatus.HERIDO) MedicalStatus.SANO else actor.medicalStatus
                updated = actor.copy(hp = nhp, medicalStatus = nextMed)
                msg = "usó 1 botiquín (-1 Botiquín, +${nhp - actor.hp} HP${if (nextMed == MedicalStatus.SANO && actor.medicalStatus == MedicalStatus.HERIDO) ", herida cerrada" else ""})."
                summaryLine = "Consumo: -1 Botiquín, +${nhp - actor.hp} HP"
            }
            ResourceItemType.ANTIBIOTICO -> {
                if (anti <= 0) return log(run, ConsoleTag.SISTEMA, actor.name, "No quedan antibióticos. ¡Explora Hospital o Farmacia!")
                anti -= 1
                val nstr = (actor.stress - 8).coerceAtLeast(0)
                updated = actor.copy(medicalStatus = MedicalStatus.SANO, stress = nstr)
                msg = "tomó 1 antibiótico (-1 Antibiótico, Infección curada, -${actor.stress - nstr} Estrés)."
                summaryLine = "Consumo: -1 Antibiótico, Sano"
            }
            ResourceItemType.CALMANTE -> {
                if (calm <= 0) return log(run, ConsoleTag.SISTEMA, actor.name, "No quedan casetes/calmantes. ¡Explora Tienda de Casetes!")
                calm -= 1
                val drop = 34 + actor.antiStress / 2
                val nstr = (actor.stress - drop).coerceAtLeast(0)
                updated = actor.copy(stress = nstr)
                msg = "usó 1 calmante/casete (-1 Calmante, -${actor.stress - nstr} Estrés)."
                summaryLine = "Consumo: -1 Calmante, -${actor.stress - nstr} Estrés"
            }
            else -> return run
        }

        val isHumanDay = run.phase == GamePhase.DIA && actor.isHuman
        val next = run.copy(
            food = food, water = water, medkits = med, antibiotics = anti, calmingItems = calm,
            turnSummaryLines = if (isHumanDay) run.turnSummaryLines + summaryLine else run.turnSummaryLines,
            survivors = run.survivors.map { if (it.id == actorId) updated else it }
        )
        return log(next, if (item == ResourceItemType.CALMANTE) ConsoleTag.ESTRES else ConsoleTag.ACCION, actor.name, msg)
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
        val safeTier = difficultyTier.coerceIn(1, 5)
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
        val zone = GameCatalog.zoneById(zoneId.orEmpty())
        val title = customTitle ?: when (kind) {
            RequestKind.ARTICULO -> "${from.name} pide ${itemType?.label ?: "ayuda"}"
            RequestKind.EXPEDICION_GRUPAL -> "${from.name} invita a ${zone.name} (Nv.$safeTier)"
            RequestKind.RESCATE_SECUESTRO -> "¡RESCATE! ${from.name} fue secuestrado"
            RequestKind.AYUDA_EVENTO -> "${from.name} solicita apoyo"
        }
        val desc = customDesc ?: when (kind) {
            RequestKind.ARTICULO -> "Necesita $amount× ${itemType?.label ?: "recurso"} para sobrevivir al próximo amanecer."
            RequestKind.EXPEDICION_GRUPAL -> "Incursión Nivel $safeTier en ${zone.name}. Unirse suma +${6 + safeTier} Afinidad, reduce secuestro y multiplica el botín."
            RequestKind.RESCATE_SECUESTRO -> "Asaltantes retienen a ${from.name}. Si nadie acepta rescatarlo, morirá."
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
            amount = amount,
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
                run.turnSummaryLines + "Invitación grupal enviada: ${zone.name} Nv.$safeTier"
            } else run.turnSummaryLines
        )
        return log(
            next,
            if (kind == RequestKind.RESCATE_SECUESTRO) ConsoleTag.SECUESTRO else ConsoleTag.PETICION,
            from.name,
            "$title → consultando a $firstTargetName (${candidates.size} en cola)."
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
        // High discord consequence: refuses to help, join expeditions, or even rescue!
        if (pairAff <= CRITICAL_DISCORD_THRESHOLD) {
            return false
        }

        val hpRatio = if (responder.maxHp > 0) responder.hp.toFloat() / responder.maxHp else 1f
        val requester = run.survivors.firstOrNull { it.id == req.fromId }

        return when (req.kind) {
            RequestKind.RESCATE_SECUESTRO -> {
                var chance = 64 + pairAff / 2
                if (hpRatio < 0.35f) chance -= 22
                if (responder.medicalStatus == MedicalStatus.INFECCION) chance -= 16
                if (responder.stress >= 75) chance -= 14
                random.nextInt(100) < chance.coerceIn(15, 95)
            }
            RequestKind.EXPEDICION_GRUPAL -> {
                val danger = GameCatalog.zoneById(req.zoneId.orEmpty()).danger
                var chance = 56 + pairAff / 2 - (danger - 1) * 6 - (req.difficultyTier - 1) * 5
                if (hpRatio < 0.45f) chance -= 22
                if (responder.medicalStatus == MedicalStatus.HERIDO) chance -= 12
                if (responder.medicalStatus == MedicalStatus.INFECCION) chance -= 22
                if (responder.stress >= 65) chance -= 16
                if (responder.roleId == RoleId.EXPLORADOR || responder.roleId == RoleId.SAQUEADOR || responder.roleId == RoleId.ATLETA) chance += 12
                random.nextInt(100) < chance.coerceIn(12, 92)
            }
            RequestKind.ARTICULO, RequestKind.AYUDA_EVENTO -> {
                val item = req.itemType ?: ResourceItemType.BOTIQUIN
                val hasStock = when (item) {
                    ResourceItemType.COMIDA -> run.food >= req.amount
                    ResourceItemType.AGUA -> run.water >= req.amount
                    ResourceItemType.MUNICION -> run.ammo >= req.amount
                    ResourceItemType.ENERGIA -> run.energy >= req.amount
                    ResourceItemType.CHATARRA -> run.sharedScrap >= req.amount
                    ResourceItemType.BOTIQUIN -> run.medkits >= req.amount
                    ResourceItemType.ANTIBIOTICO -> run.antibiotics >= req.amount
                    ResourceItemType.CALMANTE -> run.calmingItems >= req.amount
                }
                if (!hasStock) return false
                var chance = 62 + pairAff / 2
                if (requester != null && (requester.medicalStatus != MedicalStatus.SANO || requester.hp < requester.maxHp * 0.5f)) {
                    chance += 16
                }
                if (responder.stress >= 75) chance -= 12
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
                    val hasStock = when (item) {
                        ResourceItemType.COMIDA -> cur.food >= req.amount
                        ResourceItemType.AGUA -> cur.water >= req.amount
                        ResourceItemType.MUNICION -> cur.ammo >= req.amount
                        ResourceItemType.ENERGIA -> cur.energy >= req.amount
                        ResourceItemType.CHATARRA -> cur.sharedScrap >= req.amount
                        ResourceItemType.BOTIQUIN -> cur.medkits >= req.amount
                        ResourceItemType.ANTIBIOTICO -> cur.antibiotics >= req.amount
                        ResourceItemType.CALMANTE -> cur.calmingItems >= req.amount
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
                    if (remaining.isEmpty() || accepted.size >= 3) {
                        val zone = GameCatalog.zoneById(req.zoneId ?: "residencial")
                        val nextReqs = cur.pendingRequests.map { if (it.id == req.id) it.copy(resolved = true, acceptedIds = accepted) else it }
                        return resolveExpedition(
                            cur.copy(pendingRequests = nextReqs),
                            zone = zone,
                            participantIds = (listOf(req.fromId) + accepted).distinct(),
                            soloMode = false,
                            difficultyTier = req.difficultyTier,
                            bypassActionLock = true,
                            random = random
                        )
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
                    if (remaining.isEmpty() || accepted.size >= 2) {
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
                        req.fromId -> s.copy(stress = (s.stress + 8).coerceAtMost(100))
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
                    "rechazó ayudar a ${req.fromName}$hostileReason ($affDrop Afinidad, +8 Estrés a ${req.fromName}). Pasa a $nextName."
                )
                val nextReqs = cur.pendingRequests.map {
                    if (it.id == req.id) it.copy(rejectedIds = rejected, currentTargetId = nextTargetId) else it
                }
                return TurnResult(cur.copy(pendingRequests = nextReqs))
            } else {
                val nextReqs = cur.pendingRequests.map { if (it.id == req.id) it.copy(resolved = true, rejectedIds = rejected) else it }
                cur = cur.copy(pendingRequests = nextReqs)
                return when (req.kind) {
                    RequestKind.EXPEDICION_GRUPAL -> {
                        val zone = GameCatalog.zoneById(req.zoneId ?: "residencial")
                        if (req.acceptedIds.isNotEmpty()) {
                            cur = log(cur, ConsoleTag.SISTEMA, req.fromName, "Sale en grupo reducido (${req.acceptedIds.size + 1}) hacia ${zone.name} Nv.${req.difficultyTier}.")
                            resolveExpedition(cur, zone, (listOf(req.fromId) + req.acceptedIds).distinct(), soloMode = false, difficultyTier = req.difficultyTier, bypassActionLock = true, random = random)
                        } else {
                            cur = log(cur, ConsoleTag.RECHAZADA, req.fromName, "Nadie quiso acompañarlo$hostileReason ($affDrop Afinidad). ¡Sale SOLO hacia ${zone.name} Nv.${req.difficultyTier}!")
                            resolveExpedition(cur, zone, listOf(req.fromId), soloMode = true, difficultyTier = req.difficultyTier, bypassActionLock = true, random = random)
                        }
                    }
                    RequestKind.RESCATE_SECUESTRO -> {
                        if (req.acceptedIds.isNotEmpty()) {
                            resolveRescueMission(cur, req.fromId, req.acceptedIds, random)
                        } else {
                            val nextSurv = cur.survivors.map {
                                if (it.id == req.fromId) it.copy(hp = 0, lifeStatus = LifeStatus.MUERTO) else it.copy(stress = (it.stress + 14).coerceAtMost(100))
                            }
                            cur = cur.copy(survivors = nextSurv, totalDeaths = cur.totalDeaths + 1)
                            cur = log(cur, ConsoleTag.MUERTE, req.fromName, "Nadie acudió al rescate$hostileReason. ${req.fromName} ha MUERTO definitivamente (+14 Estrés al grupo).")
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
        val tier = difficultyTier.coerceIn(1, 5)
        val team = run.survivors.filter { it.id in participantIds && it.lifeStatus == LifeStatus.VIVO }
        if (team.isEmpty()) return TurnResult(run)
        val leader = team.first()
        if (!bypassActionLock && run.phase == GamePhase.DIA && leader.isHuman && run.mainActionTaken) {
            return TurnResult(log(run, ConsoleTag.SISTEMA, leader.name, "Ya completaste tu acción principal en este turno."))
        }

        val ammoSpent = if (leader.isMelee) 0 else minOf(run.ammo, 2 + zone.danger + tier * 2)
        val noiseAdd = (zone.danger * 3 + tier * 3 - leader.noiseReduce).coerceAtLeast(2)

        var cur = run.copy(
            survivors = markActionDone(run.survivors, leader.id),
            ammo = (run.ammo - ammoSpent).coerceAtLeast(0),
            noiseLevel = (run.noiseLevel + noiseAdd).coerceIn(0, 100)
        )

        val avgPower = team.map { it.attack + it.defense }.average().toFloat()
        val luckBonus = profileLuck + team.sumOf { it.petBonusLoot } / 4
        val tierLootMult = 0.65f * 1.49f.pow((tier - 1).toFloat()) // 0.65, 0.97, 1.44, 2.15, 3.20
        val modeMult = if (soloMode) 1.30f else 1.0f + (team.size - 1) * 0.25f
        val lootMult = tierLootMult * modeMult

        val ambushChance = (zone.danger * 10 + tier * 12 + if (soloMode) 16 else -team.size * 5) - (avgPower / 7).roundToInt()
        val ambushHit = random.nextInt(100) < ambushChance.coerceIn(10, 92)
        val kidnapChance = if (soloMode) {
            (zone.kidnapChancePct + (tier - 1) * 4).coerceAtMost(45)
        } else {
            ((zone.kidnapChancePct + (tier - 1) * 3) / (team.size + 1)).coerceAtLeast(3)
        }

        if (random.nextInt(100) < kidnapChance && cur.livingSurvivors().size > 1) {
            val victim = leader
            cur = cur.copy(
                mainActionTaken = if (leader.isHuman) true else cur.mainActionTaken,
                dayStage = if (leader.isHuman) DayStage.CIERRE else cur.dayStage,
                turnSummaryLines = if (leader.isHuman) cur.turnSummaryLines + "Secuestro en ${zone.name} Nv.$tier: -$ammoSpent Mun" else cur.turnSummaryLines,
                survivors = cur.survivors.map {
                    if (it.id == victim.id) it.copy(lifeStatus = LifeStatus.SECUESTRADO, kidnappedNight = cur.nightNumber, stress = (it.stress + 28).coerceAtMost(100)) else it
                }
            )
            cur = log(
                cur,
                ConsoleTag.SECUESTRO,
                victim.name,
                "¡EMBOSCADA EN ${zone.name.uppercase()} Nv.$tier! Secuestraron a ${victim.name} (-$ammoSpent Mun, +28 Estrés). Solicitud de RESCATE enviada."
            )
            cur = createRequest(
                run = cur,
                fromId = victim.id,
                kind = RequestKind.RESCATE_SECUESTRO,
                zoneId = zone.id,
                difficultyTier = tier,
                exclusive = false,
                customTitle = "¡RESCATAR A ${victim.name.uppercase()}!",
                customDesc = "Secuestrado en ${zone.name} (Nv.$tier). Unirse arriesga heridas graves o muerte en emboscada.",
                riskText = "Amenaza Nv.$tier · Peligro ${"★".repeat(zone.danger)} · Muerte posible si nadie ayuda"
            )
            return TurnResult(cur)
        }

        // Exponential resource & medical loot
        val foodGain = ((1 + random.nextInt(zone.foodWaterWeight + 1)) * lootMult * 0.65f).roundToInt()
        val waterGain = ((1 + random.nextInt(zone.foodWaterWeight + 1)) * lootMult * 0.65f).roundToInt()
        val medGain = if (random.nextInt(10) < zone.medWeight) maxOf(1, ((0.6f + tier * 0.35f) * (if (zone.medWeight >= 6) 1.25f else 0.8f)).roundToInt()) else 0
        val antiGain = if (zone.id == "hospital" || zone.id == "farmacia" || random.nextInt(12) < zone.medWeight) {
            maxOf(if (zone.id == "hospital" || tier >= 3) 1 else 0, ((tier * 0.4f) + if (zone.id == "hospital") 0.8f else 0f).roundToInt())
        } else 0
        val calmGain = if (random.nextInt(10) < zone.stressItemWeight) maxOf(1, (tier * 0.45f).roundToInt()) else 0
        val energyGain = ((1 + zone.energyScrapWeight) * lootMult * 0.55f).roundToInt()
        val scrapGain = ((4 + zone.energyScrapWeight * 2 + random.nextInt(6)) * lootMult).roundToInt()
        val ammoGain = ((zone.ammoWeight * 1.4f + random.nextInt(4)) * lootMult).roundToInt()

        var weaponDropId: String? = null
        var weaponRarity: ItemRarity? = null
        var armorDropId: String? = null
        var armorRarity: ItemRarity? = null
        var petOffer: PendingPetOffer? = null

        val effectiveGearDanger = ((zone.danger + tier) / 2.0f).roundToInt().coerceIn(1, 5)
        val tierDropFactor = 0.45f + (tier - 1) * 0.22f // Tier 1: 45% of base; Tier 5: 133%
        if (random.nextInt(100) < ((zone.weaponDropPct * tierDropFactor).roundToInt() + luckBonus / 3)) {
            val pool = GameCatalog.weapons.filter { it.minZoneDanger <= effectiveGearDanger }
            weaponDropId = pool.random(random).id
            weaponRarity = ProfileProgression.rollRarity(effectiveGearDanger, profileLuck, random)
        }
        if (random.nextInt(100) < ((zone.armorDropPct * tierDropFactor).roundToInt() + luckBonus / 3)) {
            val pool = GameCatalog.armors.filter { it.minZoneDanger <= effectiveGearDanger }
            armorDropId = pool.random(random).id
            armorRarity = ProfileProgression.rollRarity(effectiveGearDanger, profileLuck, random)
        }
        if (!hasPetAlready && cur.nightNumber >= allowPetOfferNight && random.nextInt(100) < 35) {
            petOffer = ProfileProgression.rollPetOffer(cur.nightNumber, profileLuck, random)
        }

        // Exponential combat/hazard damage — Hospital, Comisaría, Base & high tiers ALWAYS leave real bruises!
        val dmgReports = mutableListOf<String>()
        val survivorsAfter = cur.survivors.map { s ->
            if (s.id !in participantIds || s.lifeStatus != LifeStatus.VIVO) return@map s
            val expRisk = (zone.danger * 3.8f + (tier * tier) * 2.2f).roundToInt()
            val guaranteedFloor = when {
                tier == 1 && zone.danger == 1 -> 2
                else -> (zone.danger * 2 + (tier - 1) * 6).coerceAtLeast(5)
            }
            val ambushExtra = if (ambushHit) (zone.danger * 6 + tier * 7 + random.nextInt(9)) else random.nextInt(5 + tier * 2)
            val rawDmg = (expRisk + ambushExtra - s.defense / 2).coerceAtLeast(guaranteedFloor)
            val nhp = (s.hp - rawDmg).coerceAtLeast(0)
            val infectChance = (zone.danger * 4 + tier * 5 + if (zone.id == "hospital") 10 else 0 + if (ambushHit) 12 else 0).coerceAtMost(62)
            val gotInfected = random.nextInt(100) < infectChance && (ambushHit || tier >= 3 || zone.id == "hospital")
            val stressAdd = (zone.danger * 3 + tier * 3 + (if (ambushHit) 9 else 0) - s.antiStress / 4).coerceAtLeast(2)
            val nextMed = when {
                gotInfected -> MedicalStatus.INFECCION
                nhp <= s.maxHp * 0.50f -> MedicalStatus.HERIDO
                else -> s.medicalStatus
            }
            dmgReports.add("${s.name}: -${s.hp - nhp} HP${if (gotInfected) " (INFECCIÓN)" else ""}")
            s.copy(
                hp = nhp,
                hunger = (s.hunger - (10 + tier)).coerceAtLeast(0),
                thirst = (s.thirst - (12 + tier)).coerceAtLeast(0),
                stress = (s.stress + stressAdd).coerceAtMost(100),
                medicalStatus = nextMed,
                lifeStatus = if (nhp <= 0) LifeStatus.MUERTO else LifeStatus.VIVO
            )
        }

        val diedNow = survivorsAfter.count { it.lifeStatus == LifeStatus.MUERTO } - cur.survivors.count { it.lifeStatus == LifeStatus.MUERTO }

        cur = cur.copy(
            food = cur.food + foodGain,
            water = cur.water + waterGain,
            energy = cur.energy + energyGain,
            ammo = cur.ammo + ammoGain,
            sharedScrap = cur.sharedScrap + scrapGain,
            medkits = cur.medkits + medGain,
            antibiotics = cur.antibiotics + antiGain,
            calmingItems = cur.calmingItems + calmGain,
            survivors = survivorsAfter,
            totalDeaths = cur.totalDeaths + diedNow.coerceAtLeast(0)
        )

        // Pairwise Affinity boost when teammates explore together!
        val groupAffBoost = if (!soloMode && team.size >= 2) 6 + tier else 0
        if (groupAffBoost > 0) {
            for (i in team.indices) {
                for (j in i + 1 until team.size) {
                    cur = adjustAffinity(cur, team[i].id, team[j].id, groupAffBoost)
                }
            }
        }

        // Tightened XP curve (~45% less than earlier v6)
        val xpGain = 14 + zone.danger * 6 + tier * 8 + if (soloMode) 8 else 0
        val personalScrap = ((scrapGain / 3) + tier * 2).coerceAtLeast(3)
        val names = team.joinToString(", ") { it.name }
        val lootSummary = buildString {
            append("+$scrapGain Chatarra, +$ammoGain Mun, +$energyGain Energía")
            if (foodGain > 0 || waterGain > 0) append(", +$foodGain Com, +$waterGain Agua")
            if (medGain > 0) append(", +$medGain Botiquín")
            if (antiGain > 0) append(", +$antiGain Antibiótico")
            if (calmGain > 0) append(", +$calmGain Calmante")
            if (weaponDropId != null) append(", ARMA: ${GameCatalog.weaponById(weaponDropId).name} (${weaponRarity?.label})")
            if (armorDropId != null) append(", EQUIPO: ${GameCatalog.armorById(armorDropId).name} (${armorRarity?.label})")
        }
        val affNote = if (groupAffBoost > 0) " | +$groupAffBoost Afinidad grupal" else ""
        val dmgNote = dmgReports.joinToString(" · ")

        val summaryLine = "Exp. ${zone.name} Nv.$tier: $lootSummary | -$ammoSpent Mun | $dmgNote | +$xpGain XP$affNote"
        if (leader.isHuman && cur.phase == GamePhase.DIA) {
            cur = cur.copy(
                mainActionTaken = true,
                dayStage = DayStage.CIERRE,
                turnSummaryLines = cur.turnSummaryLines + summaryLine
            )
        }

        cur = log(
            cur,
            ConsoleTag.BOTIN,
            names,
            "${if (soloMode) "[SOLO]" else "[GRUPO]"} ${zone.name} (Nv.$tier). ${if (ambushHit) "¡EMBOSCADA! " else ""}Costos: -$ammoSpent Mun, +$noiseAdd Ruido, $dmgNote. Ganancia: $lootSummary, +$xpGain XP$affNote."
        )
        if (petOffer != null) {
            cur = log(cur, ConsoleTag.MASCOTA, leader.name, "¡Encontró una mascota perdida: ${petOffer.species.speciesName} (${petOffer.rarity.label})! Revisa Equipo.")
        }
        if (diedNow > 0) {
            cur = log(cur, ConsoleTag.MUERTE, "BÚNKER", "¡$diedNow sobreviviente(s) murieron definitivamente en ${zone.name} Nv.$tier!")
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
                personalScrapGain = personalScrap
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
        val successChance = (42 + rescuers.size * 14 + power / 10 + if (hasRadio) 15 else 0).coerceIn(25, 92)
        val ok = random.nextInt(100) < successChance

        var cur = run
        val names = rescuers.joinToString(", ") { it.name }
        if (ok) {
            val hurtList = cur.survivors.map { s ->
                when {
                    s.id == victimId -> s.copy(lifeStatus = LifeStatus.VIVO, hp = (s.maxHp * 0.45f).roundToInt(), medicalStatus = MedicalStatus.HERIDO, stress = (s.stress + 10).coerceAtMost(100))
                    s.id in rescuerIds -> {
                        val dmg = 14 + random.nextInt(16)
                        val nhp = (s.hp - dmg).coerceAtLeast(0)
                        s.copy(hp = nhp, lifeStatus = if (nhp <= 0) LifeStatus.MUERTO else LifeStatus.VIVO, stress = (s.stress + 6).coerceAtMost(100))
                    }
                    else -> s
                }
            }
            val rescuerDied = hurtList.count { it.lifeStatus == LifeStatus.MUERTO } - cur.survivors.count { it.lifeStatus == LifeStatus.MUERTO }
            cur = cur.copy(survivors = hurtList, totalRescues = cur.totalRescues + 1, totalDeaths = cur.totalDeaths + rescuerDied.coerceAtLeast(0))
            rescuerIds.forEach { rid -> cur = adjustAffinity(cur, rid, victimId, 18) }
            cur = log(cur, ConsoleTag.ACEPTADA, names, "¡RESCATE EXITOSO! Liberaron a ${victim.name} (+18 Afinidad, +35 XP)${if (rescuerDied > 0) ", pero $rescuerDied rescatista cayó en la huida." else "."}")
            return TurnResult(cur, LootOutcome(xpGain = 35, personalScrapGain = 12, rescuedCount = 1))
        } else {
            val casualties = cur.survivors.map { s ->
                when {
                    s.id == victimId -> s.copy(hp = 0, lifeStatus = LifeStatus.MUERTO)
                    s.id in rescuerIds && random.nextInt(100) < 42 -> s.copy(hp = 0, lifeStatus = LifeStatus.MUERTO)
                    s.id in rescuerIds -> s.copy(hp = (s.hp / 2).coerceAtLeast(8), medicalStatus = MedicalStatus.HERIDO, stress = (s.stress + 22).coerceAtMost(100))
                    else -> s.copy(stress = (s.stress + 10).coerceAtMost(100))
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
        val nEnergy = (run.energy + c.energyDelta).coerceAtLeast(0)
        val nScrap = (run.sharedScrap + c.scrapDelta).coerceAtLeast(0)
        val nAmmo = (run.ammo + c.ammoDelta).coerceAtLeast(0)
        val nMed = (run.medkits + c.medDelta).coerceAtLeast(0)
        val nAnti = (run.antibiotics + c.antibioticDelta).coerceAtLeast(0)
        val nCalm = (run.calmingItems + c.calmDelta).coerceAtLeast(0)
        val nBarr = (run.barricadeHp + c.barricadeDelta).coerceIn(0, run.barricadeMaxHp)
        val nNoise = (run.noiseLevel + c.noiseDelta).coerceIn(0, 100)

        var cur = run.copy(
            food = nFood,
            water = nWater,
            energy = nEnergy,
            sharedScrap = nScrap,
            ammo = nAmmo,
            medkits = nMed,
            antibiotics = nAnti,
            calmingItems = nCalm,
            barricadeHp = nBarr,
            noiseLevel = nNoise,
            survivors = run.survivors.map { s ->
                if (s.id == ev.actorId && s.lifeStatus == LifeStatus.VIVO) {
                    s.copy(
                        hp = (s.hp + c.hpDelta).coerceIn(1, s.maxHp),
                        stress = (s.stress + c.stressDelta).coerceIn(0, 100)
                    )
                } else s
            },
            dayEvent = ev.copy(resolved = true),
            dayStage = if (actor?.isHuman == true) DayStage.ACCION else run.dayStage
        )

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
                EventScope.SOLO -> {
                    val mate = cur.livingSurvivors().firstOrNull { it.id != ev.actorId }
                    if (mate != null) cur = adjustAffinity(cur, ev.actorId, mate.id, c.affinityDelta)
                }
            }
        }

        val xpGain = 10
        val deltas = buildList {
            fun addD(v: Int, name: String) { if (v != 0) add("${if (v > 0) "+" else ""}$v $name") }
            addD(nFood - run.food, "Comida")
            addD(nWater - run.water, "Agua")
            addD(nEnergy - run.energy, "Energía")
            addD(nScrap - run.sharedScrap, "Chatarra")
            addD(nAmmo - run.ammo, "Munición")
            addD(nMed - run.medkits, "Botiquín")
            addD(nAnti - run.antibiotics, "Antibiótico")
            addD(nCalm - run.calmingItems, "Calmante")
            addD(nBarr - run.barricadeHp, "Barricada")
            addD(c.hpDelta, "HP")
            addD(c.stressDelta, "Estrés")
            addD(nNoise - run.noiseLevel, "Ruido")
            if (c.affinityDelta != 0) {
                val targetLabel = if (ev.secondaryActorName.isNotBlank()) "Afinidad (${ev.secondaryActorName})" else "Afinidad grupo"
                add("${if (c.affinityDelta > 0) "+" else ""}${c.affinityDelta} $targetLabel")
            }
            add("+$xpGain XP")
        }.joinToString(" · ")

        if (actor?.isHuman == true) {
            cur = cur.copy(turnSummaryLines = cur.turnSummaryLines + "Situación [${ev.title}]: $deltas")
        }

        cur = log(cur, ConsoleTag.HISTORIA, ev.actorName, "[${ev.title}] ${c.resultText} [Δ: $deltas]")
        if (c.requestHelpItem.isNotBlank()) {
            val reqItem = runCatching { ResourceItemType.valueOf(c.requestHelpItem) }.getOrNull()
            if (reqItem != null) {
                cur = createRequest(cur, ev.actorId, RequestKind.ARTICULO, itemType = reqItem, amount = 1)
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
                cur = log(cur, ConsoleTag.TURNO, s.name, "Turno de ${s.name} (${s.roleId.displayName}).")
                return cur
            }
            idx += 1
        }
        return beginNightCombat(cur)
    }

    /**
     * Executes ONE atomic live narrative step for the current AI survivor:
     * - stage 0: AI resolves a daily gritty event -> advances to stage 1
     * - stage 1: AI responds to pending AI-addressed requests, checks critical Discord theft/sabotage,
     *            or self-cares / emits an item help request -> advances to stage 2
     * - stage 2: AI takes ONE main action (Group Expedition inviting human, Solo Expedition,
     *            Repair/Upgrade, Rest, or Guard) -> advances turnIndex to next living survivor or Night Combat.
     */
    fun stepNextAiDayPhase(run: RunSnapshot, random: Random = Random.Default): TurnResult {
        if (run.phase != GamePhase.DIA || run.runEnded) return TurnResult(run)
        val s = run.currentTurnSurvivor() ?: return TurnResult(beginNightCombat(run))
        if (s.lifeStatus != LifeStatus.VIVO || s.isHuman) {
            return TurnResult(advanceDayTurn(run))
        }

        var cur = run
        when (cur.aiStepStage) {
            0 -> {
                val gen = LocalEventDeck.generateEvent(cur, s, random)
                val updatedKeys = (cur.recentEventKeys + gen.coreKey).takeLast(32)
                val withEv = cur.copy(dayEvent = gen.event, recentEventKeys = updatedKeys)
                val picked = pickBestAiEventChoice(withEv, s, gen.event, random)
                val res = applyDayEventChoiceWithResult(withEv, picked.id)
                cur = res.run.copy(aiStepStage = 1)
                return TurnResult(cur, res.lootOutcome)
            }

            1 -> {
                // Critical Discord Consequence: hostile AI may steal supplies or sabotage barricade!
                if (cur.betrayalEnabled) {
                    val human = cur.livingSurvivors().firstOrNull { it.isHuman }
                    val minAffWithHuman = human?.let { getAffinity(cur, s.id, it.id) } ?: 0
                    if (minAffWithHuman <= CRITICAL_DISCORD_THRESHOLD && random.nextInt(100) < 42) {
                        cur = performDiscordSabotage(cur, s, human!!, random)
                        return TurnResult(cur.copy(aiStepStage = 2))
                    }
                }

                // Self-preservation or requesting needed aid from teammates (which can target human!)
                cur = when {
                    s.medicalStatus == MedicalStatus.INFECCION && cur.antibiotics > 0 ->
                        useConsumable(cur, s.id, ResourceItemType.ANTIBIOTICO)
                    s.medicalStatus == MedicalStatus.INFECCION && cur.antibiotics == 0 && random.nextInt(100) < 75 ->
                        createRequest(cur, s.id, RequestKind.ARTICULO, itemType = ResourceItemType.ANTIBIOTICO)
                    s.stress >= 72 && cur.calmingItems > 0 ->
                        useConsumable(cur, s.id, ResourceItemType.CALMANTE)
                    s.hp < s.maxHp * 0.45f && cur.medkits > 0 ->
                        useConsumable(cur, s.id, ResourceItemType.BOTIQUIN)
                    s.hp < s.maxHp * 0.45f && cur.medkits == 0 && random.nextInt(100) < 60 ->
                        createRequest(cur, s.id, RequestKind.ARTICULO, itemType = ResourceItemType.BOTIQUIN)
                    s.hunger < 42 && cur.food > 0 ->
                        useConsumable(cur, s.id, ResourceItemType.COMIDA)
                    s.thirst < 42 && cur.water > 0 ->
                        useConsumable(cur, s.id, ResourceItemType.AGUA)
                    else -> cur
                }
                return TurnResult(cur.copy(aiStepStage = 2))
            }

            2 -> {
                // Stage 2: Execute ONE main action (Group expedition invite, Solo, Repair/Room, Rest, or Guard)
                val res = executeAiMainAction(cur, s, random)
                val hasOpenFromActor = res.run.pendingRequests.any { !it.resolved && it.fromId == s.id }
                if (hasOpenFromActor) {
                    return TurnResult(res.run.copy(aiStepStage = 3), res.lootOutcome)
                }
                val nextRun = advanceDayTurn(res.run)
                return TurnResult(nextRun, res.lootOutcome)
            }

            else -> {
                val hasOpenFromActor = cur.pendingRequests.any { !it.resolved && it.fromId == s.id }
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
            1 -> if (run.ammo > 3) {
                val stolen = minOf(run.ammo, 4 + random.nextInt(4))
                log(
                    run.copy(ammo = run.ammo - stolen),
                    ConsoleTag.RECHAZADA,
                    saboteur.name,
                    "¡ROBO POR DISCORDIA ($aff)! Se guardó cartuchos de reserva (-$stolen Munición)."
                )
            } else {
                val noiseHit = 8
                log(
                    run.copy(noiseLevel = (run.noiseLevel + noiseHit).coerceAtMost(100)),
                    ConsoleTag.RECHAZADA,
                    saboteur.name,
                    "¡SABOTAJE POR DISCORDIA ($aff)! Golpeó el ducto de aire (+$noiseHit Ruido exterior)."
                )
            }
            2 -> if (run.sharedScrap > 4) {
                val stolen = minOf(run.sharedScrap, 5 + random.nextInt(5))
                log(
                    run.copy(sharedScrap = run.sharedScrap - stolen),
                    ConsoleTag.RECHAZADA,
                    saboteur.name,
                    "¡ROBO POR DISCORDIA ($aff)! Desapareció piezas del taller (-$stolen Chatarra)."
                )
            } else {
                val noiseHit = 6
                log(
                    run.copy(noiseLevel = (run.noiseLevel + noiseHit).coerceAtMost(100)),
                    ConsoleTag.RECHAZADA,
                    saboteur.name,
                    "¡SABOTAJE POR DISCORDIA ($aff)! Dejó luces encendidas hacia la calle (+$noiseHit Ruido)."
                )
            }
            else -> {
                val barrHit = minOf(run.barricadeHp, 18 + random.nextInt(12))
                log(
                    run.copy(barricadeHp = (run.barricadeHp - barrHit).coerceAtLeast(0)),
                    ConsoleTag.RECHAZADA,
                    saboteur.name,
                    "¡SABOTAJE POR DISCORDIA ($aff)! Cortó tensores de la puerta fija (-$barrHit Barricada)."
                )
            }
        }
    }

    private fun executeAiMainAction(run: RunSnapshot, s: SurvivorState, random: Random): TurnResult {
        var cur = run
        val hpRatio = if (s.maxHp > 0) s.hp.toFloat() / s.maxHp else 1f
        val maxTier = (1 + cur.nightNumber / 8).coerceIn(1, 4)
        val tier = (1 + random.nextInt(maxTier)).coerceIn(1, 5)

        // If severely hurt or stressed, rest in shelter!
        if (hpRatio < 0.48f || s.stress >= 72) {
            return restInShelter(cur, s.id)
        }

        // Urgent barricade repair if low
        if (cur.barricadeHp < cur.barricadeMaxHp * 0.55f && cur.sharedScrap >= 12) {
            return TurnResult(repairBarricade(cur, s.id))
        }

        // Determine priority zone from bunker needs
        val neededZoneId = when {
            cur.food < 7 || cur.water < 7 -> "supermercado"
            cur.antibiotics < 1 -> if (random.nextBoolean()) "hospital" else "farmacia"
            cur.ammo < 14 -> "comisaria"
            cur.calmingItems < 1 -> "musica_cine"
            cur.energy < 14 -> if (random.nextBoolean()) "subestacion" else "torre_radio"
            else -> GameCatalog.expeditionZones.filter { it.danger <= (1 + cur.nightNumber / 10).coerceAtMost(5) }.random(random).id
        }

        val livingOthers = cur.livingSurvivors().filter { it.id != s.id }
        val cordialHuman = livingOthers.firstOrNull { it.isHuman && getAffinity(cur, s.id, it.id) > CRITICAL_DISCORD_THRESHOLD }
        val hasExistingOpenInvite = cur.pendingRequests.any { !it.resolved && it.kind == RequestKind.EXPEDICION_GRUPAL }

        val roll = random.nextInt(100)
        return when {
            // AI frequently invites living teammates (including YOU!) to a group expedition!
            roll < 42 && livingOthers.isNotEmpty() && !hasExistingOpenInvite && (cordialHuman != null || livingOthers.isNotEmpty()) -> {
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
            // Or upgrades a bunker room if enough scrap
            cur.sharedScrap >= 55 && roll < 58 -> {
                val room = cur.rooms.filter { it.level < it.maxLevel }.minByOrNull { it.level }
                if (room != null && cur.sharedScrap >= roomUpgradeCost(room, s)) {
                    TurnResult(upgradeRoom(cur, s.id, room.id))
                } else {
                    guardPerimeter(cur, s.id)
                }
            }
            // Solo raid
            roll < 78 -> {
                resolveExpedition(cur, GameCatalog.zoneById(neededZoneId), listOf(s.id), soloMode = true, difficultyTier = tier, random = random)
            }
            // Rest or Guard
            roll < 90 -> guardPerimeter(cur, s.id)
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

    // --- Turn-Based Night Tactical Combat ---
    fun beginNightCombat(run: RunSnapshot): RunSnapshot {
        val weather = GameCatalog.weatherForNight(run.nightNumber)
        val hordeSize = (18 + run.nightNumber * 9 + (run.nightNumber / 10) * 18 + run.noiseLevel / 4)
        val sector = GameCatalog.hordeSector(run.nightNumber)
        val hasBoss = run.nightNumber % 10 == 0
        val bossHp = if (hasBoss) 180 + run.nightNumber * 28 else 0
        val firstLivingIdx = run.survivors.indexOfFirst { it.lifeStatus == LifeStatus.VIVO }.coerceAtLeast(0)

        val next = run.copy(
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
                hordeInitial = hordeSize,
                hordeRemaining = hordeSize,
                hordeSector = sector,
                hordeDmgPerStrike = 10 + run.nightNumber * 2,
                bossActive = hasBoss,
                bossName = if (hasBoss) GameCatalog.bossNameForNight(run.nightNumber) else "",
                bossHp = bossHp,
                bossMaxHp = bossHp,
                nightTurnIndex = firstLivingIdx,
                roundNumber = 1
            )
        )
        val logged = log(
            next,
            ConsoleTag.COMBATE,
            "NOCHE ${run.nightNumber}",
            "Se acercan $hordeSize infectados por $sector bajo ${weather.label}.${if (hasBoss) " ¡ALERTA DE JEFE: ${next.nightCombat.bossName} ($bossHp HP)!" else ""}"
        )
        return log(logged, ConsoleTag.TURNO, next.survivors[firstLivingIdx].name, "Turno nocturno de ${next.survivors[firstLivingIdx].name}.")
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

        var xpAcc = 0
        val firstRes = applySingleNightAction(run, actor, action, random)
        var cur = firstRes.run
        if (actor.isHuman) xpAcc += firstRes.lootOutcome.xpGain

        if (cur.nightCombat.hordeRemaining <= 0 && (!cur.nightCombat.bossActive || cur.nightCombat.bossHp <= 0)) {
            val win = finishNightVictory(cur)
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
                cur = log(cur, ConsoleTag.TURNO, s.name, "Turno nocturno de ${s.name}.")
                return TurnResult(cur, LootOutcome(xpGain = xpAcc))
            } else {
                val aiAct = chooseAiNightAction(cur, s)
                cur = applySingleNightAction(cur, s, aiAct, random).run
                if (cur.nightCombat.hordeRemaining <= 0 && (!cur.nightCombat.bossActive || cur.nightCombat.bossHp <= 0)) {
                    val win = finishNightVictory(cur)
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
                endSummary = "Todos los sobrevivientes cayeron definitivamente. Tu perfil personal, armas fusionadas, armaduras y mascota se conservan para el próximo intento."
            )
            return TurnResult(log(ended, ConsoleTag.MUERTE, "FIN", ended.endTitle), LootOutcome(xpGain = xpAcc))
        }

        val nextHumanOrLiving = cur.survivors.indexOfFirst { it.lifeStatus == LifeStatus.VIVO && it.isHuman }
            .takeIf { it >= 0 } ?: cur.survivors.indexOfFirst { it.lifeStatus == LifeStatus.VIVO }
        val nextRound = cur.nightCombat.roundNumber + 1
        cur = cur.copy(
            turnIndex = nextHumanOrLiving,
            survivors = cur.survivors.map { s ->
                s.copy(
                    skillCooldownLeft = (s.skillCooldownLeft - 1).coerceAtLeast(0),
                    isGuarding = false
                )
            },
            nightCombat = cur.nightCombat.copy(nightTurnIndex = nextHumanOrLiving, roundNumber = nextRound)
        )
        cur = log(
            cur,
            ConsoleTag.COMBATE,
            "RONDA $nextRound",
            "Quedan ${cur.nightCombat.hordeRemaining} infectados${if (cur.nightCombat.bossActive) " y ${cur.nightCombat.bossName} (${cur.nightCombat.bossHp} HP)" else ""}. Barricada: ${cur.barricadeHp}/${cur.barricadeMaxHp}."
        )
        return TurnResult(cur, LootOutcome(xpGain = xpAcc))
    }

    private fun chooseAiNightAction(run: RunSnapshot, s: SurvivorState): NightAction = when {
        s.medicalStatus == MedicalStatus.INFECCION && run.antibiotics > 0 -> NightAction.ANTIBIOTICO
        s.hp < s.maxHp * 0.42f && run.medkits > 0 -> NightAction.CURAR
        s.stress >= 78 && run.calmingItems > 0 -> NightAction.CALMANTE
        run.barricadeHp < run.barricadeMaxHp * 0.35f && run.sharedScrap >= 10 -> NightAction.REPARAR
        s.skillCooldownLeft == 0 && run.energy >= SKILL_ENERGY_COST -> NightAction.HABILIDAD
        !s.isMelee && run.ammo >= 3 -> NightAction.DISPARAR
        else -> NightAction.CUERPO
    }

    private fun applySingleNightAction(
        run: RunSnapshot,
        actor: SurvivorState,
        action: NightAction,
        random: Random
    ): TurnResult {
        var cur = run
        val nc = cur.nightCombat
        val stressPenalty = if (actor.stress >= 75) 14 else 0
        val crit = random.nextInt(100) < (actor.critChance - cur.weather.accuracyPenalty - stressPenalty).coerceAtLeast(4)
        val dmgMult = (if (crit) 1.75f else 1.0f) * (1f + ((cur.rooms.firstOrNull { it.id == "taller_armas" }?.level ?: 1) - 1) * 0.08f)
        val petStrike = if (actor.petSpecies == PetSpecies.PERRO_K9 || actor.petSpecies == PetSpecies.HURON) 1 + actor.petBonusAtq / 6 else 0

        when (action) {
            NightAction.DISPARAR -> {
                if (cur.ammo < 3) {
                    return applySingleNightAction(cur, actor, NightAction.CUERPO, random)
                }
                val baseKills = (actor.attack / 10f * dmgMult).roundToInt().coerceAtLeast(2) + petStrike
                val kills = baseKills.coerceAtMost(nc.hordeRemaining)
                val bossDmg = if (nc.bossActive) (actor.attack * dmgMult).roundToInt() else 0
                val xp = kills * 3 + if (bossDmg > 0) 12 else 0
                cur = cur.copy(
                    ammo = cur.ammo - 3,
                    noiseLevel = (cur.noiseLevel + 4).coerceAtMost(100),
                    nightCombat = nc.copy(
                        hordeRemaining = (nc.hordeRemaining - kills).coerceAtLeast(0),
                        bossHp = (nc.bossHp - bossDmg).coerceAtLeast(0),
                        bossActive = nc.bossActive && (nc.bossHp - bossDmg) > 0,
                        killsThisNight = nc.killsThisNight + kills
                    )
                )
                return TurnResult(
                    log(cur, ConsoleTag.COMBATE, actor.name, "dispara${if (crit) " ¡CRÍTICO!" else ""} y abate $kills infectados (-3 Mun, +$xp XP)${if (bossDmg > 0) " + $bossDmg daño al Jefe" else ""}."),
                    LootOutcome(xpGain = xp)
                )
            }
            NightAction.CUERPO -> {
                val kills = ((actor.attack / 13f * dmgMult).roundToInt().coerceAtLeast(1) + petStrike).coerceAtMost(nc.hordeRemaining)
                val biteChance = if (actor.roleId == RoleId.BOMBERO) 16 else 30
                val bitten = random.nextInt(100) < biteChance
                val xp = kills * 3 + 2
                var updatedActor = actor
                var note = "ataca cuerpo a cuerpo y elimina $kills infectados (+$xp XP)"
                if (bitten) {
                    val dmg = (12 + cur.nightNumber - actor.defense / 2).coerceAtLeast(5)
                    val nhp = (actor.hp - dmg).coerceAtLeast(0)
                    val infect = random.nextInt(100) < 28
                    updatedActor = actor.copy(
                        hp = nhp,
                        stress = (actor.stress + 10).coerceAtMost(100),
                        medicalStatus = if (infect) MedicalStatus.INFECCION else actor.medicalStatus,
                        lifeStatus = if (nhp <= 0) LifeStatus.MUERTO else LifeStatus.VIVO
                    )
                    note += " — ¡MORDIDO (-$dmg HP, +10 Estrés${if (infect) ", INFECCIÓN" else ""})!"
                }
                cur = cur.copy(
                    survivors = cur.survivors.map { if (it.id == actor.id) updatedActor else it },
                    nightCombat = nc.copy(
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
                if (actor.skillCooldownLeft > 0 || cur.energy < SKILL_ENERGY_COST) {
                    val reason = if (actor.skillCooldownLeft > 0) "en recarga (${actor.skillCooldownLeft} ronda(s))" else "falta energía ($SKILL_ENERGY_COST)"
                    val logged = log(cur, ConsoleTag.SISTEMA, actor.name, "no pudo usar ${actor.roleId.activeSkillName}: $reason. Ataca cuerpo a cuerpo.")
                    return applySingleNightAction(logged, actor, NightAction.CUERPO, random)
                }
                val kills = ((actor.attack / 6f * dmgMult).roundToInt().coerceAtLeast(3) + petStrike).coerceAtMost(nc.hordeRemaining)
                val bossDmg = if (nc.bossActive) (actor.attack * 1.8f).roundToInt() else 0
                val healGroup = if (actor.roleId == RoleId.MEDICO || actor.roleId == RoleId.COCINERO) 24 else 0
                val calmGroup = if (actor.roleId == RoleId.COCINERO || actor.roleId == RoleId.MEDICO) 12 else 0
                val barrFix = if (actor.roleId == RoleId.MECANICO) 90 else 0
                val xp = kills * 3 + 6
                cur = cur.copy(
                    energy = (cur.energy - SKILL_ENERGY_COST).coerceAtLeast(0),
                    barricadeHp = (cur.barricadeHp + barrFix).coerceAtMost(cur.barricadeMaxHp),
                    survivors = cur.survivors.map { s ->
                        when {
                            s.id == actor.id -> s.copy(skillCooldownLeft = actor.roleId.skillCooldownTurns, isGuarding = actor.roleId == RoleId.BOMBERO, hp = (s.hp + healGroup).coerceAtMost(s.maxHp), stress = (s.stress - calmGroup).coerceAtLeast(0))
                            s.lifeStatus == LifeStatus.VIVO -> s.copy(hp = (s.hp + healGroup).coerceAtMost(s.maxHp), stress = (s.stress - calmGroup).coerceAtLeast(0))
                            else -> s
                        }
                    },
                    nightCombat = nc.copy(
                        hordeRemaining = (nc.hordeRemaining - kills).coerceAtLeast(0),
                        bossHp = (nc.bossHp - bossDmg).coerceAtLeast(0),
                        bossActive = nc.bossActive && (nc.bossHp - bossDmg) > 0,
                        killsThisNight = nc.killsThisNight + kills
                    )
                )
                return TurnResult(
                    log(cur, ConsoleTag.ACCION, actor.name, "activa ${actor.roleId.activeSkillName} (-$SKILL_ENERGY_COST Energía, CD ${actor.roleId.skillCooldownTurns}r): -$kills infectados${if (healGroup > 0) ", +$healGroup HP grupo" else ""}${if (barrFix > 0) ", +$barrFix Barricada" else ""}, +$xp XP."),
                    LootOutcome(xpGain = xp)
                )
            }
            NightAction.CURAR -> {
                val target = cur.survivors.filter { it.lifeStatus == LifeStatus.VIVO }.minByOrNull { it.hp.toFloat() / it.maxHp } ?: actor
                return TurnResult(useConsumable(cur, target.id, ResourceItemType.BOTIQUIN), LootOutcome(xpGain = 4))
            }
            NightAction.ANTIBIOTICO -> {
                val target = cur.survivors.firstOrNull { it.lifeStatus == LifeStatus.VIVO && it.medicalStatus == MedicalStatus.INFECCION } ?: actor
                return TurnResult(useConsumable(cur, target.id, ResourceItemType.ANTIBIOTICO), LootOutcome(xpGain = 4))
            }
            NightAction.CALMANTE -> {
                val target = cur.survivors.filter { it.lifeStatus == LifeStatus.VIVO }.maxByOrNull { it.stress } ?: actor
                return TurnResult(useConsumable(cur, target.id, ResourceItemType.CALMANTE), LootOutcome(xpGain = 4))
            }
            NightAction.REPARAR -> return TurnResult(repairBarricade(cur, actor.id), LootOutcome(xpGain = 6))
            NightAction.CUBRIR -> {
                cur = cur.copy(survivors = cur.survivors.map { if (it.id == actor.id) it.copy(isGuarding = true, stress = (it.stress - 5).coerceAtLeast(0)) else it })
                return TurnResult(log(cur, ConsoleTag.ACCION, actor.name, "se cubre tras la barricada (-50% daño recibido, -5 Estrés)."))
            }
        }
    }

    private fun resolveHordeCounterattack(run: RunSnapshot, random: Random): RunSnapshot {
        val nc = run.nightCombat
        val pressure = (nc.hordeRemaining * 1.4f + if (nc.bossActive) 34f else 0f) * run.weather.enemyDmgMult
        val barrDmg = (pressure * 0.65f).roundToInt().coerceAtLeast(8)
        val newBarr = (run.barricadeHp - barrDmg).coerceAtLeast(0)
        var cur = run.copy(barricadeHp = newBarr)
        cur = log(cur, ConsoleTag.COMBATE, "HORDA", "La horda embiste la barricada: -$barrDmg HP Barricada (queda $newBarr/${cur.barricadeMaxHp}).")

        if (newBarr <= 0) {
            val targets = cur.livingSurvivors().shuffled(random).take(2).map { it.id }.toSet()
            var deaths = 0
            val nextSurv = cur.survivors.map { s ->
                if (s.id !in targets) return@map s
                val raw = (nc.hordeDmgPerStrike + if (nc.bossActive) 18 else 0) * if (s.isGuarding) 0.5f else 1f
                val dmg = (raw - s.defense * 0.6f).roundToInt().coerceAtLeast(6)
                val nhp = (s.hp - dmg).coerceAtLeast(0)
                val infected = random.nextInt(100) < 32
                if (nhp <= 0) deaths += 1
                s.copy(
                    hp = nhp,
                    stress = (s.stress + 14).coerceAtMost(100),
                    medicalStatus = if (infected) MedicalStatus.INFECCION else s.medicalStatus,
                    lifeStatus = if (nhp <= 0) LifeStatus.MUERTO else LifeStatus.VIVO
                )
            }
            cur = cur.copy(survivors = nextSurv, totalDeaths = cur.totalDeaths + deaths)
            cur = log(cur, ConsoleTag.INFECCION, "BRECHA", "¡La barricada cayó! Los infectados hieren a ${targets.size} sobreviviente(s)${if (deaths > 0) " ($deaths muerte(s) definitiva(s)!)" else "."}")
        }
        return cur
    }

    private fun finishNightVictory(run: RunSnapshot): TurnResult {
        val nextNight = run.nightNumber + 1
        val huertoLvl = run.rooms.firstOrNull { it.id == "huerto" }?.level ?: 1
        val enfLvl = run.rooms.firstOrNull { it.id == "enfermeria" }?.level ?: 1
        val genLvl = run.rooms.firstOrNull { it.id == "generador" }?.level ?: 1
        val descLvl = run.rooms.firstOrNull { it.id == "sala_descanso" }?.level ?: 1

        // Tighter economy & XP rewards
        val scrapReward = 10 + run.nightCombat.killsThisNight / 3 + if (run.nightNumber % 10 == 0) 28 else 0
        val xpReward = 24 + run.nightCombat.killsThisNight + if (run.nightNumber % 10 == 0) 75 else 0
        val energyCost = (6 - genLvl).coerceAtLeast(2)
        val newEnergy = (run.energy - energyCost).coerceAtLeast(0)
        val blackoutStress = if (newEnergy == 0) 12 else 0

        var infectionDeaths = 0
        val dawnSurvivors = run.survivors.map { s ->
            if (s.lifeStatus != LifeStatus.VIVO) return@map s
            val newHunger = (s.hunger - 14).coerceAtLeast(0)
            val newThirst = (s.thirst - 16).coerceAtLeast(0)
            val starveDmg = (if (newHunger == 0) 12 else 0) + (if (newThirst == 0) 14 else 0)
            val infDmg = if (s.medicalStatus == MedicalStatus.INFECCION) (20 - enfLvl * 2).coerceAtLeast(8) else 0
            val heal = if (s.medicalStatus == MedicalStatus.SANO) enfLvl * 5 else 0
            val stressRelief = descLvl * 4 + s.petBonusAntiStress / 3
            val nhp = (s.hp + heal - starveDmg - infDmg).coerceIn(0, s.maxHp)
            if (nhp <= 0) infectionDeaths += 1
            s.copy(
                hp = nhp,
                hunger = newHunger,
                thirst = newThirst,
                stress = (s.stress + run.weather.stressPenalty + blackoutStress - stressRelief).coerceIn(0, 100),
                lifeStatus = if (nhp <= 0) LifeStatus.MUERTO else LifeStatus.VIVO,
                turnActionDone = false,
                isGuarding = false
            )
        }

        val firstHumanIdx = dawnSurvivors.indexOfFirst { it.lifeStatus == LifeStatus.VIVO && it.isHuman }
            .takeIf { it >= 0 } ?: dawnSurvivors.indexOfFirst { it.lifeStatus == LifeStatus.VIVO }.coerceAtLeast(0)

        var next = run.copy(
            nightNumber = nextNight,
            phase = if (dawnSurvivors.none { it.lifeStatus == LifeStatus.VIVO }) GamePhase.FIN_CAMPANA else GamePhase.DIA,
            dayStage = DayStage.SITUACION,
            mainActionTaken = false,
            aiStepStage = 0,
            turnSummaryLines = emptyList(),
            weather = GameCatalog.weatherForNight(nextNight),
            food = (run.food + huertoLvl - 1).coerceAtLeast(0),
            water = (run.water + huertoLvl - 1).coerceAtLeast(0),
            energy = newEnergy,
            sharedScrap = run.sharedScrap + scrapReward,
            barricadeHp = (run.barricadeHp + dawnSurvivors.count { it.petSpecies == PetSpecies.MINI_BOT } * 8).coerceAtMost(run.barricadeMaxHp),
            survivors = dawnSurvivors,
            turnIndex = firstHumanIdx,
            nightCombat = NightCombatState(),
            totalRunKills = run.totalRunKills + run.nightCombat.killsThisNight,
            totalDeaths = run.totalDeaths + infectionDeaths,
            runVictory50 = run.nightNumber == 50 || run.runVictory50
        )
        next = log(
            next,
            ConsoleTag.AMANECER,
            "DÍA $nextNight",
            "¡Noche ${run.nightNumber} superada! (+$scrapReward Chatarra, +$xpReward XP, -$energyCost Energía).${if (blackoutStress > 0) " ¡Sin energía: +12 Estrés!" else ""}${if (infectionDeaths > 0) " ¡$infectionDeaths murió al amanecer!" else ""}"
        )
        next = log(next, ConsoleTag.HISTORIA, "FM-86", GameCatalog.storySnippetForNight(nextNight))
        return TurnResult(next, LootOutcome(xpGain = xpReward, personalScrapGain = scrapReward))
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
