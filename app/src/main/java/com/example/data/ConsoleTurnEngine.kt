package com.example.data

import java.util.UUID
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
 * Pure turn-based console survival engine for 8 survivors in a fixed bunker.
 * No real-time loop, no animations, no mobile van — strict J1->J8 linear turn order,
 * shared Discord-bot-style console log, request/help/rescue chains, stress/madness,
 * kidnapping, permanent campaign death, and turn-based night combat.
 */
object ConsoleTurnEngine {

    private const val MAX_LOG_ENTRIES = 160
    const val SKILL_ENERGY_COST = 8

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
        humanSurvivors: List<SurvivorState>
    ): RunSnapshot {
        val neededAi = (GameCatalog.TOTAL_SURVIVORS - humanSurvivors.size).coerceAtLeast(0)
        val excludeIds = humanSurvivors.map { it.id }.toSet()
        val all = (humanSurvivors + GameCatalog.buildAiSurvivors(excludeIds, neededAi)).take(GameCatalog.TOTAL_SURVIVORS)
        val base = RunSnapshot(
            sessionId = UUID.randomUUID().toString(),
            roomName = roomName,
            isMultiplayer = isMultiplayer,
            betrayalEnabled = betrayalEnabled,
            nightNumber = 1,
            phase = GamePhase.DIA,
            weather = GameCatalog.weatherForNight(1),
            food = 16,
            water = 16,
            energy = 36,
            ammo = 42,
            sharedScrap = 38,
            medkits = 3,
            antibiotics = 2,
            calmingItems = 3,
            noiseLevel = 12,
            barricadeHp = 230,
            barricadeMaxHp = 230,
            rooms = GameCatalog.initialRooms(),
            survivors = all,
            turnIndex = 0
        )
        val withIntro = log(
            base,
            ConsoleTag.HISTORIA,
            "FM-86",
            "NOCHE 1 / 50 · ${GameCatalog.storySnippetForNight(1)}"
        )
        val withRoster = log(
            withIntro,
            ConsoleTag.SISTEMA,
            "BÚNKER",
            "Refugio fijo sellado con ${all.size} sobrevivientes (${humanSurvivors.size} humano(s) + ${neededAi} IA). Nadie inicia con mascota. Turno de ${all.first().name}."
        )
        return withRoster
    }

    fun upgradeRoom(run: RunSnapshot, actorId: String, roomId: String): RunSnapshot {
        val actor = run.survivors.firstOrNull { it.id == actorId } ?: return run
        val room = run.rooms.firstOrNull { it.id == roomId } ?: return run
        if (room.level >= room.maxLevel) return run
        val discount = if (actor.roleId == RoleId.MECANICO) 0.75f else 1f
        val cost = (room.level * 22 * discount).roundToInt()
        if (run.sharedScrap < cost) {
            return log(run, ConsoleTag.SISTEMA, actor.name, "No alcanza chatarra para mejorar ${room.name} (cuesta $cost).")
        }
        val nextRooms = run.rooms.map { if (it.id == roomId) it.copy(level = it.level + 1) else it }
        val addBarr = if (roomId == "barricadas") 80 else 0
        val next = run.copy(
            sharedScrap = run.sharedScrap - cost,
            rooms = nextRooms,
            barricadeMaxHp = run.barricadeMaxHp + addBarr,
            barricadeHp = run.barricadeHp + addBarr,
            survivors = markActionDone(run.survivors, actorId)
        )
        return log(
            next,
            ConsoleTag.ACCION,
            actor.name,
            "mejoró ${room.name} a Nivel ${room.level + 1} (-$cost chatarra)."
        )
    }

    fun repairBarricade(run: RunSnapshot, actorId: String): RunSnapshot {
        val actor = run.survivors.firstOrNull { it.id == actorId } ?: return run
        val cost = if (actor.roleId == RoleId.MECANICO) 8 else 10
        if (run.sharedScrap < cost || run.barricadeHp >= run.barricadeMaxHp) {
            return log(run, ConsoleTag.SISTEMA, actor.name, "No hace falta reparar o falta chatarra ($cost).")
        }
        val repaired = if (actor.roleId == RoleId.MECANICO) 80 else 58
        val next = run.copy(
            sharedScrap = run.sharedScrap - cost,
            barricadeHp = (run.barricadeHp + repaired).coerceAtMost(run.barricadeMaxHp),
            survivors = markActionDone(run.survivors, actorId)
        )
        return log(next, ConsoleTag.ACCION, actor.name, "reforzó la barricada fija (+$repaired HP, -$cost chatarra).")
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

        when (item) {
            ResourceItemType.COMIDA -> {
                if (food <= 0) return log(run, ConsoleTag.SISTEMA, actor.name, "No queda comida en el almacén.")
                food -= 1
                val bonus = if (actor.roleId == RoleId.COCINERO) 12 else 0
                updated = actor.copy(
                    hunger = (actor.hunger + 35 + bonus).coerceAtMost(100),
                    hp = (actor.hp + 10 + bonus / 2).coerceAtMost(actor.maxHp),
                    stress = (actor.stress - if (actor.roleId == RoleId.COCINERO) 6 else 0).coerceAtLeast(0)
                )
                msg = "comió una ración (+${35 + bonus} saciedad, +${10 + bonus / 2} HP)."
            }
            ResourceItemType.AGUA -> {
                if (water <= 0) return log(run, ConsoleTag.SISTEMA, actor.name, "No queda agua potable.")
                water -= 1
                updated = actor.copy(
                    thirst = (actor.thirst + 40).coerceAtMost(100),
                    stress = (actor.stress - 6).coerceAtLeast(0)
                )
                msg = "bebió agua limpia (+40 hidratación, -6 estrés)."
            }
            ResourceItemType.BOTIQUIN -> {
                if (med <= 0) return log(run, ConsoleTag.SISTEMA, actor.name, "No quedan botiquines.")
                med -= 1
                val heal = if (actor.roleId == RoleId.MEDICO) 75 else 55
                val nextMed = if (actor.medicalStatus == MedicalStatus.HERIDO) MedicalStatus.SANO else actor.medicalStatus
                updated = actor.copy(hp = (actor.hp + heal).coerceAtMost(actor.maxHp), medicalStatus = nextMed)
                msg = "usó un botiquín (+$heal HP${if (nextMed == MedicalStatus.SANO && actor.medicalStatus == MedicalStatus.HERIDO) ", herida cerrada" else ""})."
            }
            ResourceItemType.ANTIBIOTICO -> {
                if (anti <= 0) return log(run, ConsoleTag.SISTEMA, actor.name, "No quedan antibióticos. ¡Explora el Hospital!")
                anti -= 1
                updated = actor.copy(medicalStatus = MedicalStatus.SANO, stress = (actor.stress - 8).coerceAtLeast(0))
                msg = "tomó antibióticos. ¡La infección/enfermedad remite!"
            }
            ResourceItemType.CALMANTE -> {
                if (calm <= 0) return log(run, ConsoleTag.SISTEMA, actor.name, "No quedan casetes/calmantes. ¡Explora la Tienda de Casetes!")
                calm -= 1
                val drop = 35 + actor.antiStress / 2
                updated = actor.copy(stress = (actor.stress - drop).coerceAtLeast(0))
                msg = "escuchó un casete / usó calmante (-$drop estrés)."
            }
            else -> return run
        }

        val next = run.copy(
            food = food, water = water, medkits = med, antibiotics = anti, calmingItems = calm,
            survivors = run.survivors.map { if (it.id == actorId) updated else it }
        )
        return log(next, if (item == ResourceItemType.CALMANTE) ConsoleTag.ESTRES else ConsoleTag.ACCION, actor.name, msg)
    }

    /**
     * Creates a real interactive request routed to one specific survivor OR a broadcast queue of all living teammates.
     */
    fun createRequest(
        run: RunSnapshot,
        fromId: String,
        kind: RequestKind,
        itemType: ResourceItemType? = null,
        amount: Int = 1,
        targetId: String? = null, // null = ask all living survivors in order!
        zoneId: String? = null,
        customTitle: String? = null,
        customDesc: String? = null,
        riskText: String = "",
        exclusive: Boolean = true
    ): RunSnapshot {
        val from = run.survivors.firstOrNull { it.id == fromId } ?: return run
        val candidates = if (targetId != null) {
            listOf(targetId).filter { cid -> run.survivors.any { it.id == cid && it.lifeStatus == LifeStatus.VIVO } }
        } else {
            run.survivors.filter { it.id != fromId && it.lifeStatus == LifeStatus.VIVO }.map { it.id }
        }
        if (candidates.isEmpty()) {
            return log(run, ConsoleTag.SISTEMA, from.name, "No hay compañeros disponibles para responder la solicitud.")
        }
        val firstTarget = candidates.first()
        val firstTargetName = run.survivors.firstOrNull { it.id == firstTarget }?.name ?: "grupo"
        val title = customTitle ?: when (kind) {
            RequestKind.ARTICULO -> "${from.name} pide ${itemType?.label ?: "ayuda"}"
            RequestKind.EXPEDICION_GRUPAL -> "${from.name} invita a ${GameCatalog.zoneById(zoneId.orEmpty()).name}"
            RequestKind.RESCATE_SECUESTRO -> "¡RESCATE! ${from.name} fue secuestrado"
            RequestKind.AYUDA_EVENTO -> "${from.name} solicita apoyo"
        }
        val desc = customDesc ?: when (kind) {
            RequestKind.ARTICULO -> "Necesita $amount× ${itemType?.label ?: "recurso"} para sobrevivir al próximo amanecer."
            RequestKind.EXPEDICION_GRUPAL -> "Si aceptas irás con ${from.name}: menor riesgo de secuestro y botín repartido."
            RequestKind.RESCATE_SECUESTRO -> "Asaltantes retienen a ${from.name}. Si nadie acepta rescatarlo, morirá."
            RequestKind.AYUDA_EVENTO -> "Aceptar comparte el riesgo pero mejora el resultado."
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
            exclusive = exclusive,
            candidateQueue = candidates,
            currentTargetId = firstTarget,
            riskText = riskText,
            createdNight = run.nightNumber
        )
        val next = run.copy(pendingRequests = listOf(req) + run.pendingRequests)
        return log(
            next,
            if (kind == RequestKind.RESCATE_SECUESTRO) ConsoleTag.SECUESTRO else ConsoleTag.PETICION,
            from.name,
            "$title → consultando a $firstTargetName (${candidates.size} en cola)."
        )
    }

    /**
     * Realistic AI teammate response to an active request based on trust, HP, stress,
     * medical status, zone danger, and stock availability.
     */
    fun decideAiRequestResponse(
        run: RunSnapshot,
        req: PendingRequest,
        responderId: String,
        random: Random = Random.Default
    ): Boolean {
        val responder = run.survivors.firstOrNull { it.id == responderId } ?: return false
        if (responder.isHuman || responder.lifeStatus != LifeStatus.VIVO || responderId == req.fromId) return false
        val hpRatio = if (responder.maxHp > 0) responder.hp.toFloat() / responder.maxHp else 1f
        val requester = run.survivors.firstOrNull { it.id == req.fromId }

        return when (req.kind) {
            RequestKind.RESCATE_SECUESTRO -> {
                var chance = 66 + (responder.trustScore - 50) / 2
                if (hpRatio < 0.35f) chance -= 22
                if (responder.medicalStatus == MedicalStatus.INFECCION) chance -= 16
                if (responder.stress >= 75) chance -= 14
                random.nextInt(100) < chance.coerceIn(20, 95)
            }
            RequestKind.EXPEDICION_GRUPAL -> {
                val danger = GameCatalog.zoneById(req.zoneId.orEmpty()).danger
                var chance = 58 + (responder.trustScore - 50) / 2 - (danger - 1) * 7
                if (hpRatio < 0.45f) chance -= 20
                if (responder.medicalStatus == MedicalStatus.HERIDO) chance -= 12
                if (responder.medicalStatus == MedicalStatus.INFECCION) chance -= 20
                if (responder.stress >= 65) chance -= 16
                if (responder.roleId == RoleId.EXPLORADOR || responder.roleId == RoleId.SAQUEADOR || responder.roleId == RoleId.ATLETA) chance += 14
                random.nextInt(100) < chance.coerceIn(15, 92)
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
                var chance = 65 + (responder.trustScore - 50) / 2
                if (requester != null && (requester.medicalStatus != MedicalStatus.SANO || requester.hp < requester.maxHp * 0.5f)) {
                    chance += 18
                }
                if (responder.stress >= 75) chance -= 12
                random.nextInt(100) < chance.coerceIn(25, 95)
            }
        }
    }

    /**
     * Handles accept/reject on a pending request.
     * - Strictly prevents the requester from answering their own request or skipping queue order.
     * - If exclusive and accepted: fulfills & cancels remaining queue.
     * - If rejected: automatically passes to next living survivor in queue and logs it!
     * - For group expeditions & kidnapping rescues: runs the real multi-survivor mission once queue completes (or someone joins)!
     */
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
                        cur = log(cur, ConsoleTag.ACEPTADA, responder.name, "aceptó ayudar a ${req.fromName} con ${item.label}. Se cancelan las demás copias.")
                    }
                    val nextReqs = cur.pendingRequests.map { if (it.id == req.id) it.copy(resolved = true, acceptedIds = it.acceptedIds + responderId) else it }
                    return TurnResult(cur.copy(pendingRequests = nextReqs))
                }
                RequestKind.EXPEDICION_GRUPAL -> {
                    val accepted = (req.acceptedIds + responderId).distinct()
                    val remaining = req.candidateQueue.filterNot { it == responderId || it in accepted || it in req.rejectedIds }
                    cur = log(cur, ConsoleTag.ACEPTADA, responder.name, "se suma a la expedición de ${req.fromName} (${accepted.size + 1} en grupo).")
                    if (remaining.isEmpty() || accepted.size >= 3) {
                        val zone = GameCatalog.zoneById(req.zoneId ?: "residencial")
                        val nextReqs = cur.pendingRequests.map { if (it.id == req.id) it.copy(resolved = true, acceptedIds = accepted) else it }
                        return resolveExpedition(
                            cur.copy(pendingRequests = nextReqs),
                            zone = zone,
                            participantIds = (listOf(req.fromId) + accepted).distinct(),
                            soloMode = false,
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
                    cur = log(cur, ConsoleTag.ACEPTADA, responder.name, "¡Se une al rescate de ${req.fromName}!")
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
            // Rejected — pass request to next living candidate in queue!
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
            if (remaining.isNotEmpty()) {
                val nextTargetId = remaining.first()
                val nextName = cur.survivors.firstOrNull { it.id == nextTargetId }?.name ?: "?"
                cur = log(cur, ConsoleTag.RECHAZADA, responder.name, "no ayudó a ${req.fromName}. La solicitud pasa a $nextName.")
                val nextReqs = cur.pendingRequests.map {
                    if (it.id == req.id) it.copy(rejectedIds = rejected, currentTargetId = nextTargetId) else it
                }
                return TurnResult(cur.copy(pendingRequests = nextReqs))
            } else {
                // Queue exhausted!
                val nextReqs = cur.pendingRequests.map { if (it.id == req.id) it.copy(resolved = true, rejectedIds = rejected) else it }
                cur = cur.copy(pendingRequests = nextReqs)
                return when (req.kind) {
                    RequestKind.EXPEDICION_GRUPAL -> {
                        val zone = GameCatalog.zoneById(req.zoneId ?: "residencial")
                        if (req.acceptedIds.isNotEmpty()) {
                            cur = log(cur, ConsoleTag.SISTEMA, req.fromName, "Sale en grupo reducido (${req.acceptedIds.size + 1}) hacia ${zone.name}.")
                            resolveExpedition(cur, zone, (listOf(req.fromId) + req.acceptedIds).distinct(), soloMode = false, random)
                        } else {
                            cur = log(cur, ConsoleTag.RECHAZADA, req.fromName, "Nadie quiso acompañarlo. ¡Sale SOLO hacia ${zone.name}!")
                            resolveExpedition(cur, zone, listOf(req.fromId), soloMode = true, random)
                        }
                    }
                    RequestKind.RESCATE_SECUESTRO -> {
                        if (req.acceptedIds.isNotEmpty()) {
                            resolveRescueMission(cur, req.fromId, req.acceptedIds, random)
                        } else {
                            // Nobody saved the kidnapped survivor -> PERMANENT DEATH!
                            val nextSurv = cur.survivors.map {
                                if (it.id == req.fromId) it.copy(hp = 0, lifeStatus = LifeStatus.MUERTO) else it.copy(stress = (it.stress + 14).coerceAtMost(100))
                            }
                            cur = cur.copy(survivors = nextSurv, totalDeaths = cur.totalDeaths + 1)
                            cur = log(cur, ConsoleTag.MUERTE, req.fromName, "Nadie fue a rescatarlo. ${req.fromName} ha MUERTO definitivamente en esta campaña.")
                            TurnResult(cur, LootOutcome(killedById = req.fromId))
                        }
                    }
                    else -> {
                        cur = log(cur, ConsoleTag.RECHAZADA, req.fromName, "Nadie aceptó la solicitud. ${req.fromName} asume el riesgo solo.")
                        TurnResult(cur)
                    }
                }
            }
        }
    }

    /**
     * Resolves a solo or REAL multi-survivor group expedition with specialized loot,
     * duplicate weapon/armor drops, stress, infections, ambushes, kidnappings, and pet offers!
     */
    fun resolveExpedition(
        run: RunSnapshot,
        zone: ExpeditionZoneState,
        participantIds: List<String>,
        soloMode: Boolean,
        random: Random = Random.Default,
        profileLuck: Int = 0,
        allowPetOfferNight: Int = 1,
        hasPetAlready: Boolean = false
    ): TurnResult {
        val team = run.survivors.filter { it.id in participantIds && it.lifeStatus == LifeStatus.VIVO }
        if (team.isEmpty()) return TurnResult(run)
        val leader = team.first()
        var cur = run.copy(
            survivors = markActionDone(run.survivors, leader.id),
            ammo = (run.ammo - if (leader.isMelee) 0 else minOf(run.ammo, 3 + zone.danger)).coerceAtLeast(0),
            noiseLevel = (run.noiseLevel + zone.danger * 4 - leader.noiseReduce).coerceIn(0, 100)
        )

        val avgPower = team.map { it.attack + it.defense }.average().toFloat()
        val luckBonus = profileLuck * 2 + team.sumOf { it.petBonusLoot } / 4
        val soloMult = if (soloMode) 1.65f else 1.0f + (team.size - 1) * 0.25f

        val ambushChance = (zone.danger * 13 + if (soloMode) 18 else -team.size * 5) - (avgPower / 6).roundToInt()
        val ambushHit = random.nextInt(100) < ambushChance.coerceIn(6, 75)
        val kidnapChance = if (soloMode) zone.kidnapChancePct else (zone.kidnapChancePct / (team.size + 1))

        // Check kidnapping!
        if (random.nextInt(100) < kidnapChance && cur.livingSurvivors().size > 1) {
            val victim = leader
            cur = cur.copy(
                survivors = cur.survivors.map {
                    if (it.id == victim.id) it.copy(lifeStatus = LifeStatus.SECUESTRADO, kidnappedNight = cur.nightNumber, stress = (it.stress + 28).coerceAtMost(100)) else it
                }
            )
            cur = log(
                cur,
                ConsoleTag.SECUESTRO,
                victim.name,
                "¡EMBOSCADA EN ${zone.name.uppercase()}! Asaltantes secuestraron a ${victim.name}. Se envió solicitud de RESCATE al grupo."
            )
            cur = createRequest(
                run = cur,
                fromId = victim.id,
                kind = RequestKind.RESCATE_SECUESTRO,
                zoneId = zone.id,
                exclusive = false,
                customTitle = "¡RESCATAR A ${victim.name.uppercase()}!",
                customDesc = "Secuestrado en ${zone.name}. Unirse arriesga heridas graves o muerte en emboscada.",
                riskText = "Peligro ${"★".repeat(zone.danger)} · Muerte posible si nadie ayuda"
            )
            return TurnResult(cur)
        }

        // Specialized loot generation!
        val foodGain = (random.nextInt(zone.foodWaterWeight + 1) * soloMult).roundToInt()
        val waterGain = (random.nextInt(zone.foodWaterWeight + 1) * soloMult).roundToInt()
        val medGain = if (random.nextInt(10) < zone.medWeight) (1 + random.nextInt(2)) else 0
        val antiGain = if (zone.id == "hospital" || random.nextInt(10) < zone.medWeight / 2) 1 + (if (zone.id == "hospital" && random.nextBoolean()) 1 else 0) else 0
        val calmGain = if (random.nextInt(10) < zone.stressItemWeight) (1 + random.nextInt(if (zone.id == "musica_cine") 3 else 1)) else 0
        val energyGain = (zone.energyScrapWeight * (2 + random.nextInt(4)) * soloMult).roundToInt() / 2
        val scrapGain = ((8 + zone.energyScrapWeight * 3 + random.nextInt(12)) * soloMult).roundToInt()
        val ammoGain = ((zone.ammoWeight * 2 + random.nextInt(6)) * soloMult).roundToInt()

        var weaponDropId: String? = null
        var weaponRarity: ItemRarity? = null
        var armorDropId: String? = null
        var armorRarity: ItemRarity? = null
        var petOffer: PendingPetOffer? = null

        if (random.nextInt(100) < (zone.weaponDropPct + luckBonus / 2)) {
            val pool = GameCatalog.weapons.filter { it.minZoneDanger <= zone.danger }
            weaponDropId = pool.random(random).id
            weaponRarity = ProfileProgression.rollRarity(zone.danger, profileLuck, random)
        }
        if (random.nextInt(100) < (zone.armorDropPct + luckBonus / 2)) {
            val pool = GameCatalog.armors.filter { it.minZoneDanger <= zone.danger }
            armorDropId = pool.random(random).id
            armorRarity = ProfileProgression.rollRarity(zone.danger, profileLuck, random)
        }

        // Pet discovery check (early nights or after cooldown if rejected!)
        if (!hasPetAlready && cur.nightNumber >= allowPetOfferNight && random.nextInt(100) < 42) {
            petOffer = ProfileProgression.rollPetOffer(cur.nightNumber, profileLuck, random)
        }

        // Damage, stress & infection from ambush/danger
        val survivorsAfter = cur.survivors.map { s ->
            if (s.id !in participantIds || s.lifeStatus != LifeStatus.VIVO) return@map s
            val rawDmg = if (ambushHit) (zone.danger * 11 + random.nextInt(14) - s.defense / 2).coerceAtLeast(6) else (zone.danger * 3 + random.nextInt(6))
            val nhp = (s.hp - rawDmg).coerceAtLeast(0)
            val gotInfected = ambushHit && random.nextInt(100) < (8 + zone.danger * 6)
            val stressAdd = (zone.danger * 4 + (if (ambushHit) 12 else 0) - s.antiStress / 4).coerceAtLeast(1)
            val nextMed = when {
                gotInfected -> MedicalStatus.INFECCION
                nhp <= s.maxHp * 0.45f -> MedicalStatus.HERIDO
                else -> s.medicalStatus
            }
            s.copy(
                hp = nhp,
                hunger = (s.hunger - 12).coerceAtLeast(0),
                thirst = (s.thirst - 14).coerceAtLeast(0),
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

        val names = team.joinToString(", ") { it.name }
        val lootSummary = buildString {
            append("+$scrapGain chatarra, +$ammoGain mun, +$energyGain energía")
            if (foodGain > 0 || waterGain > 0) append(", +$foodGain com / +$waterGain agua")
            if (medGain > 0) append(", +$medGain botiquín")
            if (antiGain > 0) append(", +$antiGain antibiótico")
            if (calmGain > 0) append(", +$calmGain calmante")
            if (weaponDropId != null) append(", ARMA: ${GameCatalog.weaponById(weaponDropId).name} (${weaponRarity?.label})")
            if (armorDropId != null) append(", EQUIPO: ${GameCatalog.armorById(armorDropId).name} (${armorRarity?.label})")
        }
        cur = log(
            cur,
            ConsoleTag.BOTIN,
            names,
            "${if (soloMode) "[SOLO] " else "[GRUPO] "}Exploró ${zone.name}. ${if (ambushHit) "¡EMBOSCADA! " else ""}Botín: $lootSummary."
        )
        if (petOffer != null) {
            cur = log(cur, ConsoleTag.MASCOTA, leader.name, "¡Encontró una mascota perdida: ${petOffer.species.speciesName} (${petOffer.rarity.label})! Revisa la pestaña Equipo.")
        }
        if (diedNow > 0) {
            cur = log(cur, ConsoleTag.MUERTE, "BÚNKER", "¡$diedNow sobreviviente(s) murieron definitivamente en ${zone.name}!")
        }

        val xpGain = 35 + zone.danger * 18 + if (soloMode) 20 else 0
        return TurnResult(
            cur,
            LootOutcome(
                weaponId = weaponDropId,
                weaponRarity = weaponRarity,
                armorId = armorDropId,
                armorRarity = armorRarity,
                foundPetOffer = petOffer,
                xpGain = xpGain,
                personalScrapGain = (scrapGain / 2).coerceAtLeast(4)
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
                        val dmg = 14 + random.nextInt(18)
                        val nhp = (s.hp - dmg).coerceAtLeast(0)
                        s.copy(hp = nhp, lifeStatus = if (nhp <= 0) LifeStatus.MUERTO else LifeStatus.VIVO, stress = (s.stress + 6).coerceAtMost(100))
                    }
                    else -> s
                }
            }
            val rescuerDied = hurtList.count { it.lifeStatus == LifeStatus.MUERTO } - cur.survivors.count { it.lifeStatus == LifeStatus.MUERTO }
            cur = cur.copy(survivors = hurtList, totalRescues = cur.totalRescues + 1, totalDeaths = cur.totalDeaths + rescuerDied.coerceAtLeast(0))
            cur = log(cur, ConsoleTag.ACEPTADA, names, "¡RESCATE EXITOSO! Liberaron a ${victim.name}${if (rescuerDied > 0) ", pero $rescuerDied rescatista cayó en la huida." else " con bajas nulas."}")
            return TurnResult(cur, LootOutcome(xpGain = 65, personalScrapGain = 18, rescuedCount = 1))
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

    fun applyDayEventChoice(run: RunSnapshot, choiceId: String): RunSnapshot {
        val ev = run.dayEvent ?: return run
        if (ev.resolved) return run
        val c = ev.choices.firstOrNull { it.id == choiceId } ?: return run
        var cur = run.copy(
            food = (run.food + c.foodDelta).coerceAtLeast(0),
            water = (run.water + c.waterDelta).coerceAtLeast(0),
            energy = (run.energy + c.energyDelta).coerceAtLeast(0),
            sharedScrap = (run.sharedScrap + c.scrapDelta).coerceAtLeast(0),
            ammo = (run.ammo + c.ammoDelta).coerceAtLeast(0),
            medkits = (run.medkits + c.medDelta).coerceAtLeast(0),
            antibiotics = (run.antibiotics + c.antibioticDelta).coerceAtLeast(0),
            calmingItems = (run.calmingItems + c.calmDelta).coerceAtLeast(0),
            barricadeHp = (run.barricadeHp + c.barricadeDelta).coerceIn(0, run.barricadeMaxHp),
            noiseLevel = (run.noiseLevel + c.noiseDelta).coerceIn(0, 100),
            survivors = run.survivors.map { s ->
                if (s.id == ev.actorId && s.lifeStatus == LifeStatus.VIVO) {
                    s.copy(
                        hp = (s.hp + c.hpDelta).coerceIn(1, s.maxHp),
                        stress = (s.stress + c.stressDelta).coerceIn(0, 100),
                        turnActionDone = true
                    )
                } else s
            },
            dayEvent = ev.copy(resolved = true)
        )
        cur = log(cur, ConsoleTag.HISTORIA, ev.actorName, "[${ev.title}] ${c.resultText}")
        if (c.requestHelpItem.isNotBlank()) {
            val reqItem = runCatching { ResourceItemType.valueOf(c.requestHelpItem) }.getOrNull()
            if (reqItem != null) {
                cur = createRequest(cur, ev.actorId, RequestKind.ARTICULO, itemType = reqItem, amount = 1)
            }
        }
        return cur
    }

    /**
     * Advances strict linear turn order J1 -> J2 -> ... -> J8.
     * Automatically executes AI survivor turns, logging every decision to the shared console!
     * When all living survivors finish their day turn, enters Turn-Based Night Combat.
     */
    fun endTurnAndAdvance(run: RunSnapshot, random: Random = Random.Default): TurnResult {
        var cur = run.copy(dayEvent = null)
        var lootAcc = LootOutcome()
        if (cur.phase != GamePhase.DIA) return TurnResult(cur)

        val total = cur.survivors.size
        var idx = cur.turnIndex + 1

        while (idx < total) {
            val s = cur.survivors[idx]
            if (s.lifeStatus != LifeStatus.VIVO) {
                idx += 1
                continue
            }
            if (s.isHuman) {
                cur = cur.copy(turnIndex = idx)
                cur = log(cur, ConsoleTag.TURNO, s.name, "Turno de ${s.name} (${s.roleId.displayName}).")
                return TurnResult(cur, lootAcc)
            } else {
                // Execute AI survivor turn deterministically with rich console storytelling!
                val aiRes = executeAiDayTurn(cur, s, random)
                cur = aiRes.run
                lootAcc = lootAcc.copy(xpGain = lootAcc.xpGain + aiRes.lootOutcome.xpGain)
                idx += 1
            }
        }

        // All living survivors completed Day -> Begin Turn-Based Night Combat!
        cur = beginNightCombat(cur)
        return TurnResult(cur, lootAcc)
    }

    private fun executeAiDayTurn(run: RunSnapshot, s: SurvivorState, random: Random): TurnResult {
        var cur = run
        // First: answer any pending request addressed to this AI survivor
        val pendingForMe = cur.pendingRequests.firstOrNull { !it.resolved && it.currentTargetId == s.id }
        if (pendingForMe != null) {
            val accept = when (pendingForMe.kind) {
                RequestKind.RESCATE_SECUESTRO -> random.nextInt(100) < 62
                RequestKind.EXPEDICION_GRUPAL -> s.hp > s.maxHp * 0.55f && random.nextInt(100) < 55
                else -> random.nextInt(100) < 58
            }
            cur = respondToRequest(cur, s.id, pendingForMe.id, accept, random).run
        }

        // Self-preservation checks
        if (s.medicalStatus == MedicalStatus.INFECCION && cur.antibiotics > 0) {
            return TurnResult(useConsumable(cur, s.id, ResourceItemType.ANTIBIOTICO))
        }
        if (s.stress >= 72 && cur.calmingItems > 0) {
            return TurnResult(useConsumable(cur, s.id, ResourceItemType.CALMANTE))
        }
        if (s.hunger < 40 && cur.food > 0) {
            return TurnResult(useConsumable(cur, s.id, ResourceItemType.COMIDA))
        }
        if (s.thirst < 40 && cur.water > 0) {
            return TurnResult(useConsumable(cur, s.id, ResourceItemType.AGUA))
        }
        if (cur.barricadeHp < cur.barricadeMaxHp * 0.6f && cur.sharedScrap >= 10) {
            return TurnResult(repairBarricade(cur, s.id))
        }

        // Smart resource-driven AI decision
        val roll = random.nextInt(100)
        return when {
            cur.food < 8 || cur.water < 8 -> resolveExpedition(cur, GameCatalog.zoneById("supermercado"), listOf(s.id), soloMode = false, random)
            cur.antibiotics < 1 && roll < 55 -> resolveExpedition(cur, GameCatalog.zoneById("hospital"), listOf(s.id), soloMode = false, random)
            cur.ammo < 15 && roll < 65 -> resolveExpedition(cur, GameCatalog.zoneById("comisaria"), listOf(s.id), soloMode = false, random)
            cur.sharedScrap >= 24 && roll < 30 -> {
                val room = cur.rooms.minByOrNull { it.level } ?: return TurnResult(cur)
                TurnResult(upgradeRoom(cur, s.id, room.id))
            }
            roll < 62 -> {
                val z = GameCatalog.expeditionZones.filter { it.danger <= (1 + cur.nightNumber / 10).coerceAtMost(4) }.random(random)
                resolveExpedition(cur, z, listOf(s.id), soloMode = random.nextInt(100) < 18, random)
            }
            else -> TurnResult(log(cur, ConsoleTag.ACCION, s.name, "montó guardia y revisó cerraduras del búnker."))
        }
    }

    // --- Turn-Based Night Tactical Combat (NO animations!) ---
    fun beginNightCombat(run: RunSnapshot): RunSnapshot {
        val weather = GameCatalog.weatherForNight(run.nightNumber)
        val hordeSize = (18 + run.nightNumber * 9 + (run.nightNumber / 10) * 18 + run.noiseLevel / 4)
        val sector = GameCatalog.hordeSector(run.nightNumber)
        val hasBoss = run.nightNumber % 10 == 0
        val bossHp = if (hasBoss) 180 + run.nightNumber * 28 else 0
        val firstLivingIdx = run.survivors.indexOfFirst { it.lifeStatus == LifeStatus.VIVO }.coerceAtLeast(0)

        val next = run.copy(
            phase = GamePhase.NOCHE,
            weather = weather,
            turnIndex = firstLivingIdx,
            survivors = run.survivors.map { it.copy(isGuarding = false, turnActionDone = false, skillCooldownLeft = (it.skillCooldownLeft - 1).coerceAtLeast(0)) },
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

        var cur = applySingleNightAction(run, actor, action, random)
        if (cur.nightCombat.hordeRemaining <= 0 && (!cur.nightCombat.bossActive || cur.nightCombat.bossHp <= 0)) {
            return finishNightVictory(cur)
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
                return TurnResult(cur)
            } else {
                val aiAct = chooseAiNightAction(cur, s)
                cur = applySingleNightAction(cur, s, aiAct, random)
                if (cur.nightCombat.hordeRemaining <= 0 && (!cur.nightCombat.bossActive || cur.nightCombat.bossHp <= 0)) {
                    return finishNightVictory(cur)
                }
                idx += 1
            }
        }

        // End of round -> Horde Counterattack!
        cur = resolveHordeCounterattack(cur, random)
        if (cur.livingSurvivors().isEmpty()) {
            val ended = cur.copy(
                phase = GamePhase.FIN_CAMPANA,
                runEnded = true,
                nightCombat = cur.nightCombat.copy(active = false),
                endTitle = "BÚNKER ARRASADO · NOCHE ${cur.nightNumber}/50",
                endSummary = "Todos los sobrevivientes cayeron definitivamente. Tu perfil personal, armas fusionadas, armaduras y mascota se conservan para el próximo intento."
            )
            return TurnResult(log(ended, ConsoleTag.MUERTE, "FIN", ended.endTitle))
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
        return TurnResult(cur)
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
    ): RunSnapshot {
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
                return log(cur, ConsoleTag.COMBATE, actor.name, "dispara${if (crit) " ¡CRÍTICO!" else ""} y abate $kills infectados (-3 mun)${if (bossDmg > 0) " + $bossDmg daño al Jefe" else ""}.")
            }
            NightAction.CUERPO -> {
                val kills = ((actor.attack / 13f * dmgMult).roundToInt().coerceAtLeast(1) + petStrike).coerceAtMost(nc.hordeRemaining)
                val biteChance = if (actor.roleId == RoleId.BOMBERO) 16 else 30
                val bitten = random.nextInt(100) < biteChance
                var updatedActor = actor
                var note = "ataca cuerpo a cuerpo y elimina $kills infectados"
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
                    note += " — ¡MORDIDO (-$dmg HP${if (infect) ", INFECCIÓN" else ""})!"
                }
                cur = cur.copy(
                    survivors = cur.survivors.map { if (it.id == actor.id) updatedActor else it },
                    nightCombat = nc.copy(
                        hordeRemaining = (nc.hordeRemaining - kills).coerceAtLeast(0),
                        killsThisNight = nc.killsThisNight + kills,
                        bitesThisNight = nc.bitesThisNight + if (bitten) 1 else 0
                    )
                )
                return log(cur, if (bitten) ConsoleTag.INFECCION else ConsoleTag.COMBATE, actor.name, note)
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
                return log(cur, ConsoleTag.ACCION, actor.name, "activa ${actor.roleId.activeSkillName} (-$SKILL_ENERGY_COST energía, CD ${actor.roleId.skillCooldownTurns}r): -$kills infectados${if (healGroup > 0) ", +$healGroup HP grupo" else ""}${if (barrFix > 0) ", +$barrFix barricada" else ""}.")
            }
            NightAction.CURAR -> {
                val target = cur.survivors.filter { it.lifeStatus == LifeStatus.VIVO }.minByOrNull { it.hp.toFloat() / it.maxHp } ?: actor
                return useConsumable(cur, target.id, ResourceItemType.BOTIQUIN)
            }
            NightAction.ANTIBIOTICO -> {
                val target = cur.survivors.firstOrNull { it.lifeStatus == LifeStatus.VIVO && it.medicalStatus == MedicalStatus.INFECCION } ?: actor
                return useConsumable(cur, target.id, ResourceItemType.ANTIBIOTICO)
            }
            NightAction.CALMANTE -> {
                val target = cur.survivors.filter { it.lifeStatus == LifeStatus.VIVO }.maxByOrNull { it.stress } ?: actor
                return useConsumable(cur, target.id, ResourceItemType.CALMANTE)
            }
            NightAction.REPARAR -> return repairBarricade(cur, actor.id)
            NightAction.CUBRIR -> {
                cur = cur.copy(survivors = cur.survivors.map { if (it.id == actor.id) it.copy(isGuarding = true, stress = (it.stress - 5).coerceAtLeast(0)) else it })
                return log(cur, ConsoleTag.ACCION, actor.name, "se cubre tras la barricada (-50% daño recibido, -5 estrés).")
            }
        }
    }

    private fun resolveHordeCounterattack(run: RunSnapshot, random: Random): RunSnapshot {
        val nc = run.nightCombat
        val pressure = (nc.hordeRemaining * 1.4f + if (nc.bossActive) 34f else 0f) * run.weather.enemyDmgMult
        val barrDmg = (pressure * 0.65f).roundToInt().coerceAtLeast(8)
        var newBarr = (run.barricadeHp - barrDmg).coerceAtLeast(0)
        var cur = run.copy(barricadeHp = newBarr)
        cur = log(cur, ConsoleTag.COMBATE, "HORDA", "La horda embiste la barricada: -$barrDmg HP (queda $newBarr/${cur.barricadeMaxHp}).")

        if (newBarr <= 0) {
            // Barricade breached -> zombies strike 2 living survivors hard!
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

        val scrapReward = 18 + run.nightCombat.killsThisNight / 2 + if (run.nightNumber % 10 == 0) 40 else 0
        val xpReward = 55 + run.nightCombat.killsThisNight * 2 + if (run.nightNumber % 10 == 0) 150 else 0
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
            val heal = if (s.medicalStatus == MedicalStatus.SANO) enfLvl * 6 else 0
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
            "¡Sobrevivieron a la Noche ${run.nightNumber}! (+$scrapReward chatarra, +$xpReward XP).${if (blackoutStress > 0) " ¡Sin energía: +12 estrés!" else ""}${if (infectionDeaths > 0) " ¡$infectionDeaths murió al amanecer por infección/hambre!" else ""}"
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
            endSummary = "Decidiste cerrar esta campaña. Reinicias en Noche 1 conservando tu perfil, armas fusionadas, armaduras por ranuras, mascota y cintas."
        )
        return log(ended, ConsoleTag.MUERTE, "FIN", ended.endTitle)
    }

    private fun markActionDone(list: List<SurvivorState>, id: String): List<SurvivorState> =
        list.map { if (it.id == id) it.copy(turnActionDone = true) else it }
}
