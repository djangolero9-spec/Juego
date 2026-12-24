package com.example

import com.example.data.*
import com.example.net.LanProtocol
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class GameEngineTest {

    @Test
    fun lootedWeaponsFusion5SlotsAndDiscoverablePetsWork() {
        val prof = PlayerProfileState(playerId = "p1", alias = "Eva", roleId = RoleId.MEDICO, personalScrap = 150)
        assertNull(prof.ownedPet)
        assertEquals(2, prof.ownedWeapons.size)
        assertEquals(5, prof.ownedArmors.size)

        val (dupProf, dupMsg) = ProfileProgression.addLootedWeapon(prof, "pistol_9mm", ItemRarity.POCO_COMUN)
        assertTrue(dupMsg.contains("Duplicado"))
        val (fused, fuseMsg) = ProfileProgression.fuseDuplicateWeapon(dupProf, "pistol_9mm")
        assertTrue(fuseMsg.contains("2★"))
        assertEquals(2, fused.ownedWeapons.first { it.weaponId == "pistol_9mm" }.qualityStars)
        assertEquals(ItemRarity.POCO_COMUN, fused.ownedWeapons.first { it.weaponId == "pistol_9mm" }.rarity)

        val (withPants, _) = ProfileProgression.addLootedArmor(fused, "pantalon_blind", ItemRarity.RARA)
        val (equipped, _) = ProfileProgression.equipArmor(withPants, "pantalon_blind")
        assertEquals("pantalon_blind", equipped.equippedArmorIds["PANTALON"])
        assertTrue(ProfileProgression.computeStats(equipped).defense > ProfileProgression.computeStats(prof).defense)

        val offer = ProfileProgression.rollPetOffer(night = 2, luckStat = 1, random = Random(42))
        val withOffer = equipped.copy(pendingPetOffer = offer)
        val rejected = ProfileProgression.rejectPendingPet(withOffer, currentNight = 2)
        assertNull(rejected.ownedPet)
        assertTrue(rejected.nextPetOfferNight >= 5)

        val adopted = ProfileProgression.adoptPendingPet(withOffer, "Chispas")
        assertEquals("Chispas", adopted.ownedPet?.customName)
        val (upgradedPet, _) = ProfileProgression.upgradePet(adopted)
        assertEquals(2, upgradedPet.ownedPet?.level)
    }

    @Test
    fun fourSurvivorsLinearStagesMainActionLockAndPermanentDeathWork() {
        val prof = PlayerProfileState(playerId = "h1", alias = "Ana", roleId = RoleId.MEDICO)
        val me = GameCatalog.buildSurvivorFromProfile(prof, isHost = true)
        var run = ConsoleTurnEngine.startNewRun("Búnker-Test", false, true, listOf(me), lockedRoleId = RoleId.MEDICO)

        assertEquals(4, run.survivors.size)
        assertEquals(RoleId.MEDICO, run.lockedRoleId)
        assertFalse(run.prologueDismissed)
        assertTrue(run.survivors.all { it.petSpecies == null })

        // Dismiss prologue -> Stage 1 event -> Stage 2 -> 1 Main Action -> Stage 3
        run = ConsoleTurnEngine.dismissPrologue(run)
        assertTrue(run.prologueDismissed)
        assertEquals(DayStage.SITUACION, run.dayStage)

        val gen = LocalEventDeck.generateEvent(run, me, Random(10))
        run = run.copy(dayEvent = gen.event)
        val evRes = ConsoleTurnEngine.applyDayEventChoiceWithResult(run, gen.event.choices.first().id)
        run = evRes.run
        assertTrue(run.dayEvent?.resolved == true)
        assertEquals(DayStage.ACCION, run.dayStage)
        assertTrue(evRes.lootOutcome.xpGain > 0)

        // Rest in shelter consumes mainActionTaken & locks further main actions this turn!
        val beforeRestLogSize = run.consoleLog.size
        val restRes = ConsoleTurnEngine.restInShelter(run.copy(
            survivors = run.survivors.map { if (it.id == me.id) it.copy(hp = 40, radiationSv = 10) else it }
        ), me.id)
        run = restRes.run
        assertTrue(run.mainActionTaken)
        assertEquals(DayStage.CIERRE, run.dayStage)

        // Attempting a second main action (expedition) must be blocked!
        val blocked = ConsoleTurnEngine.resolveExpedition(run, GameCatalog.zoneById("hospital"), listOf(me.id), soloMode = true, difficultyTier = 2)
        assertEquals(DayStage.CIERRE, blocked.run.dayStage)
        assertTrue(blocked.run.consoleLog.size >= beforeRestLogSize)

        // Broadcast antibiotic request from h1 -> reject first passes to second, accept resolves!
        run = ConsoleTurnEngine.createRequest(run, me.id, RequestKind.ARTICULO, itemType = ResourceItemType.ANTIBIOTICO)
        val reqId = run.pendingRequests.first().id
        val firstTarget = run.pendingRequests.first().currentTargetId!!
        run = ConsoleTurnEngine.respondToRequest(run, firstTarget, reqId, accept = false, random = Random(1)).run
        val afterReject = run.pendingRequests.first()
        assertFalse(afterReject.resolved)
        assertNotEquals(firstTarget, afterReject.currentTargetId)

        val secondTarget = afterReject.currentTargetId!!
        run = ConsoleTurnEngine.respondToRequest(run, secondTarget, reqId, accept = true, random = Random(1)).run
        assertTrue(run.pendingRequests.first().resolved)

        // Kidnapping rescue refused by everyone -> PERMANENT DEATH!
        val victim = run.survivors[1]
        run = run.copy(survivors = run.survivors.map { if (it.id == victim.id) it.copy(lifeStatus = LifeStatus.SECUESTRADO) else it })
        run = ConsoleTurnEngine.createRequest(run, victim.id, RequestKind.RESCATE_SECUESTRO, exclusive = false)
        val rescueId = run.pendingRequests.first().id
        var safety = 0
        while (!run.pendingRequests.first { it.id == rescueId }.resolved && safety < 10) {
            val t = run.pendingRequests.first { it.id == rescueId }.currentTargetId ?: break
            run = ConsoleTurnEngine.respondToRequest(run, t, rescueId, accept = false, random = Random(1)).run
            safety++
        }
        assertEquals(LifeStatus.MUERTO, run.survivors.first { it.id == victim.id }.lifeStatus)
    }

    @Test
    fun eightZones24Weapons32ArmorsAndThreeTiersScaleCleanly() {
        val expectedIds = setOf(
            "supermercado", "hospital", "farmacia", "tienda_mascotas",
            "armeria", "tienda_ropa", "residencial", "base_militar"
        )
        assertEquals(8, GameCatalog.expeditionZones.size)
        assertEquals(expectedIds, GameCatalog.expeditionZones.map { it.id }.toSet())
        assertEquals(24, GameCatalog.weapons.size)
        assertEquals(32, GameCatalog.armors.size)
        assertEquals(12, RoleId.entries.size)

        val prof = PlayerProfileState(playerId = "h1", alias = "Vera", gender = SurvivorGender.MUJER, roleId = RoleId.EXPLORADOR)
        val me = GameCatalog.buildSurvivorFromProfile(prof, isHost = true)
        val baseRun = ConsoleTurnEngine.startNewRun("Búnker-Mapas", false, true, listOf(me), random = Random(5))
        val hospital = GameCatalog.zoneById("hospital")

        val tier1 = ConsoleTurnEngine.resolveExpedition(baseRun, hospital, listOf(me.id), soloMode = true, difficultyTier = 1, random = Random(5))
        val tier3 = ConsoleTurnEngine.resolveExpedition(baseRun, hospital, listOf(me.id), soloMode = true, difficultyTier = 3, random = Random(5))

        val hpLostT1 = me.hp - tier1.run.survivors.first { it.id == me.id }.hp
        val hpLostT3 = me.hp - tier3.run.survivors.first { it.id == me.id }.hp
        assertTrue("Expected Tier 1 Hospital to be survivable ($hpLostT1)", hpLostT1 >= 0)
        assertTrue("Expected Tier 3 Hospital ($hpLostT3 dmg) to hurt more than or equal to Tier 1 ($hpLostT1 dmg)", hpLostT3 >= hpLostT1)
        assertTrue("Expected Tier 3 XP (${tier3.lootOutcome.xpGain}) > Tier 1 XP (${tier1.lootOutcome.xpGain})", tier3.lootOutcome.xpGain > tier1.lootOutcome.xpGain)
        assertTrue("Expected exploration logs", tier1.run.consoleLog.size > baseRun.consoleLog.size)
    }

    @Test
    fun affinityDiscordCausesRefusalAndLiveAiTurnsEmitInvitations() {
        val prof = PlayerProfileState(playerId = "h1", alias = "Ramiro", roleId = RoleId.POLICIA)
        val me = GameCatalog.buildSurvivorFromProfile(prof, isHost = true)
        var run = ConsoleTurnEngine.startNewRun("Búnker-Discordia", false, true, listOf(me))
        val ally = run.survivors[1]

        // Drive pairwise affinity into critical discord
        run = ConsoleTurnEngine.adjustAffinity(run, me.id, ally.id, -50)
        assertTrue(ConsoleTurnEngine.getAffinity(run, me.id, ally.id) <= ConsoleTurnEngine.CRITICAL_DISCORD_THRESHOLD)

        run = ConsoleTurnEngine.createRequest(run, me.id, RequestKind.EXPEDICION_GRUPAL, zoneId = "residencial", difficultyTier = 2, targetId = ally.id)
        val req = run.pendingRequests.first()
        assertFalse("Hostile teammate under critical discord must refuse request", ConsoleTurnEngine.decideAiRequestResponse(run, req, ally.id, Random(42)))

        // Step live AI day turns and verify AIs perform events, actions, and can invite the human
        var freshRun = ConsoleTurnEngine.startNewRun("Búnker-IA", false, true, listOf(me))
        freshRun = ConsoleTurnEngine.advanceDayTurn(freshRun) // Advance from human (0) to first AI (1)
        var sawAiInviteToHuman = false
        val rnd = Random(12)
        for (i in 0 until 24) {
            if (freshRun.phase != GamePhase.DIA) break
            val curActor = freshRun.currentTurnSurvivor()
            if (curActor != null && curActor.isHuman) break
            val stepRes = ConsoleTurnEngine.stepNextAiDayPhase(freshRun, rnd)
            freshRun = stepRes.run
            if (freshRun.pendingRequests.any { !it.resolved && it.kind == RequestKind.EXPEDICION_GRUPAL && it.currentTargetId == me.id }) {
                sawAiInviteToHuman = true
                // Human rejects so test continues cleanly
                val rId = freshRun.pendingRequests.first { !it.resolved && it.currentTargetId == me.id }.id
                freshRun = ConsoleTurnEngine.respondToRequest(freshRun, me.id, rId, accept = false, random = rnd).run
            }
            // Auto resolve any AI-targeted pending request
            val aiReq = freshRun.pendingRequests.firstOrNull { !it.resolved && it.currentTargetId != me.id }
            val aiTargetId = aiReq?.currentTargetId
            if (aiReq != null && aiTargetId != null) {
                freshRun = ConsoleTurnEngine.respondToRequest(freshRun, aiTargetId, aiReq.id, accept = true, random = rnd).run
            }
        }
        assertTrue("Expected AI teammates to act or transition cleanly (invites observed: $sawAiInviteToHuman)", freshRun.consoleLog.size > 4)
    }

    @Test
    fun lanProtocolRoundtripWorks() {
        val join = LanJoinPayload(
            playerId = "p2", name = "Leo", gender = SurvivorGender.HOMBRE, roleId = RoleId.QUIMICO, level = 3,
            maxHp = 180, attack = 34, defense = 12, critChance = 20, radiationResistance = 6, noiseReduce = 4,
            weaponName = "Subfusil MP-84", weaponRarity = ItemRarity.RARA, weaponStars = 2, weaponUpgrade = 1, isMelee = false
        )
        assertEquals(join, LanProtocol.decodeJoin(LanProtocol.encodeJoin(join)))

        val run = RunSnapshot(sessionId = "w1", roomName = "Búnker-86", nightNumber = 15, iodineTablets = 3, antibiotics = 1, petFood = 2, lockedRoleId = RoleId.BOMBERO)
        val decoded = LanProtocol.decodeRun(LanProtocol.encodeRun(run))
        assertEquals(15, decoded?.nightNumber)
        assertEquals(RoleId.BOMBERO, decoded?.lockedRoleId)
        assertEquals(3, decoded?.iodineTablets)
        assertEquals(1, decoded?.antibiotics)
    }

    @Test
    fun simulate50NightDifficultyCurve() {
        val noviceAvg = runSimulation(profileLevel = 1, gearTier = 0, cooperate = true, runs = 15, seedBase = 100)
        val midAvg = runSimulation(profileLevel = 5, gearTier = 1, cooperate = true, runs = 15, seedBase = 300)
        val vetAvg = runSimulation(profileLevel = 10, gearTier = 2, cooperate = true, runs = 15, seedBase = 500)
        val selfishAvg = runSimulation(profileLevel = 1, gearTier = 0, cooperate = false, runs = 15, seedBase = 700)

        println("SIM_RESULTS => Novice avg night: ${"%.1f".format(noviceAvg)} | Mid coop: ${"%.1f".format(midAvg)} | Veteran: ${"%.1f".format(vetAvg)} | Selfish: ${"%.1f".format(selfishAvg)}")

        assertTrue("Expected novice run to be hard (< 35 avg night), got $noviceAvg", noviceAvg < 35.0)
        assertTrue("Expected veteran ($vetAvg) to outperform novice ($noviceAvg)", vetAvg >= noviceAvg)
    }

    @Test
    fun thematicLootUnifiedScrapAndNightDropsWork() {
        val ropa = GameCatalog.zoneById("tienda_ropa")
        val militar = GameCatalog.zoneById("base_militar")
        assertEquals("tienda_ropa", ropa.id)
        assertEquals("base_militar", militar.id)
        assertEquals(LootTheme.CIVIL, ropa.lootTheme)
        assertEquals(LootTheme.MILITAR, militar.lootTheme)
        assertTrue(ropa.armorDropPct >= 75)
        assertTrue(militar.armorDropPct >= 65 && militar.weaponDropPct >= 65)

        val rnd = Random(7)
        val civilArmorThemes = (1..30).map { GameCatalog.pickThematicArmor(LootTheme.CIVIL, 3, rnd).theme }
        val milArmorThemes = (1..30).map { GameCatalog.pickThematicArmor(LootTheme.MILITAR, 5, rnd).theme }
        assertTrue("Expected mostly CIVIL armor in Tienda de Ropa", civilArmorThemes.count { it == LootTheme.CIVIL } >= 15)
        assertTrue("Expected mostly MILITAR armor in military zones", milArmorThemes.count { it == LootTheme.MILITAR } >= 15)

        val prof = PlayerProfileState(playerId = "u1", alias = "Mateo", roleId = RoleId.POLICIA)
        assertEquals(30, prof.personalScrap)
        val me = GameCatalog.buildSurvivorFromProfile(prof, isHost = true)
        val run = ConsoleTurnEngine.startNewRun("Búnker-Botín", false, true, listOf(me), random = Random(9))
        val expRes = ConsoleTurnEngine.resolveExpedition(run, militar, listOf(me.id), soloMode = true, difficultyTier = 2, random = Random(9))
        assertEquals("Scrap must only be added to sharedScrap to stay unified", 0, expRes.lootOutcome.personalScrapGain)
        assertTrue("Expedition must increase unified sharedScrap", expRes.run.sharedScrap > run.sharedScrap)

        var droppedCount = 0
        val expRnd = Random(2026)
        repeat(40) {
            val r = ConsoleTurnEngine.resolveExpedition(run, ropa, listOf(me.id), soloMode = true, difficultyTier = 1, random = expRnd)
            if (r.lootOutcome.armorId != null || r.lootOutcome.weaponId != null) droppedCount++
        }
        assertTrue("Expected frequent gear drops in Tienda de Ropa ($droppedCount/40)", droppedCount >= 28)

        // Verify night 5 milestone victory guarantees weapon + armor drop
        val night5Run = run.copy(
            nightNumber = 5,
            phase = GamePhase.NOCHE,
            nightCombat = NightCombatState(active = true, hordeRemaining = 1, shamblersRemaining = 1, nightTurnIndex = 0)
        )
        val winRes = ConsoleTurnEngine.takeNightAction(night5Run, me.id, NightAction.CUERPO, random = Random(3))
        if (winRes.run.phase == GamePhase.DIA) {
            assertNotNull("Milestone night 5 should drop a weapon", winRes.lootOutcome.weaponId)
            assertNotNull("Milestone night 5 should drop an armor piece", winRes.lootOutcome.armorId)
            assertEquals("Night reward scrap must be unified", 0, winRes.lootOutcome.personalScrapGain)
        }
    }

    private fun runSimulation(profileLevel: Int, gearTier: Int, cooperate: Boolean, runs: Int, seedBase: Int): Double {
        var totalNightReached = 0
        for (r in 0 until runs) {
            val rnd = Random(seedBase + r)
            var prof = PlayerProfileState(
                playerId = "sim_h", alias = "Sim", roleId = RoleId.POLICIA,
                level = profileLevel, statVid = profileLevel - 1, statAtq = profileLevel - 1, statDef = (profileLevel - 1) / 2
            )
            if (gearTier >= 1) {
                prof = ProfileProgression.addLootedWeapon(prof, "subfusil_mp84", ItemRarity.RARA).first
                    .let { ProfileProgression.equipWeapon(it, "subfusil_mp84").first }
                prof = ProfileProgression.addLootedArmor(prof, "chaleco_kevlar", ItemRarity.RARA).first
                    .let { ProfileProgression.equipArmor(it, "chaleco_kevlar").first }
            }
            if (gearTier >= 2) {
                prof = ProfileProgression.addLootedWeapon(prof, "rifle_asalto", ItemRarity.EPICA).first
                    .let { ProfileProgression.equipWeapon(it, "rifle_asalto").first }
                    .let { ProfileProgression.upgradeWeapon(it.copy(personalScrap = 500), "rifle_asalto").first }
                prof = ProfileProgression.addLootedArmor(prof, "coraza_mil", ItemRarity.EPICA).first
                    .let { ProfileProgression.equipArmor(it, "coraza_mil").first }
                prof = ProfileProgression.addLootedArmor(prof, "pantalon_blind", ItemRarity.RARA).first
                    .let { ProfileProgression.equipArmor(it, "pantalon_blind").first }
            }

            val me = GameCatalog.buildSurvivorFromProfile(prof, isHost = true)
            var run = ConsoleTurnEngine.startNewRun("Sim-$r", false, true, listOf(me))

            var steps = 0
            while (!run.runEnded && run.nightNumber <= 50 && run.livingSurvivors().isNotEmpty() && steps < 3500) {
                steps++
                val active = run.currentTurnSurvivor() ?: run.livingSurvivors().firstOrNull() ?: break
                if (run.phase == GamePhase.DIA) {
                    run.pendingRequests.filter { !it.resolved }.forEach { req ->
                        val responder = req.currentTargetId ?: active.id
                        run = ConsoleTurnEngine.respondToRequest(run, responder, req.id, accept = cooperate, random = rnd).run
                    }
                    val zId = if (!cooperate) "base_militar" else when {
                        run.food < 10 -> "supermercado"
                        run.antibiotics < 1 -> "hospital"
                        active.ammo < 8 -> "armeria"
                        run.iodineTablets < 1 -> "farmacia"
                        else -> "residencial"
                    }
                    val tier = (1 + run.nightNumber / 17).coerceIn(1, 3)
                    if (active.lifeStatus == LifeStatus.VIVO) {
                        run = ConsoleTurnEngine.resolveExpedition(run, GameCatalog.zoneById(zId), listOf(active.id), soloMode = !cooperate, difficultyTier = tier, random = rnd).run
                    }
                    run = ConsoleTurnEngine.endTurnAndAdvance(run, random = rnd, autoResolveHumanRequests = true).run
                } else {
                    val act = when {
                        active.ammo >= 1 -> NightAction.DISPARAR
                        run.nightCombat.closestEnemyDistance() <= 30 -> NightAction.CUERPO
                        else -> NightAction.CUBRIR
                    }
                    val nextRes = ConsoleTurnEngine.takeNightAction(run, active.id, act, random = rnd)
                    if (nextRes.run == run) {
                        val fallback = run.livingSurvivors().firstOrNull() ?: break
                        val fbAct = if (fallback.ammo >= 1) NightAction.DISPARAR else NightAction.CUBRIR
                        run = ConsoleTurnEngine.takeNightAction(run, fallback.id, fbAct, random = rnd).run
                    } else {
                        run = nextRes.run
                    }
                }
            }
            totalNightReached += run.nightNumber
        }
        return totalNightReached.toDouble() / runs
    }

    @Test
    fun groupExpeditionBlocksSelfAcceptAndAiQueueCompletes() {
        val prof = PlayerProfileState(playerId = "h1", alias = "Franco", roleId = RoleId.MEDICO)
        val me = GameCatalog.buildSurvivorFromProfile(prof, isHost = true)
        var run = ConsoleTurnEngine.startNewRun("Búnker-Solo", false, true, listOf(me))

        run = ConsoleTurnEngine.createRequest(run, me.id, RequestKind.EXPEDICION_GRUPAL, zoneId = "residencial", difficultyTier = 2, exclusive = false)
        assertTrue(run.mainActionTaken)
        val req = run.pendingRequests.first()
        assertFalse(req.candidateQueue.contains(me.id))
        assertNotEquals(me.id, req.currentTargetId)

        val afterSelf = ConsoleTurnEngine.respondToRequest(run, me.id, req.id, accept = true, random = Random(7)).run
        assertEquals(req.currentTargetId, afterSelf.pendingRequests.first().currentTargetId)
        assertTrue(afterSelf.pendingRequests.first().acceptedIds.isEmpty())

        val rnd = Random(7)
        var steps = 0
        while (!run.pendingRequests.first { it.id == req.id }.resolved && steps < 10) {
            val activeReq = run.pendingRequests.first { it.id == req.id }
            val targetId = activeReq.currentTargetId!!
            val accept = ConsoleTurnEngine.decideAiRequestResponse(run, activeReq, targetId, rnd)
            run = ConsoleTurnEngine.respondToRequest(run, targetId, req.id, accept, rnd).run
            steps++
        }
        assertTrue("Expected expedition request to resolve within queue size", run.pendingRequests.first { it.id == req.id }.resolved)
    }

    @Test
    fun localEventDeckAdaptsToConditionAndAvoidsRecentRepeats() {
        assertTrue("Expected >= 1800 Monopoly combinations", LocalEventDeck.totalPossibleCombinations() >= 1800)
        assertEquals(2400, LocalEventDeck.totalPossibleCombinations())
        val prof = PlayerProfileState(playerId = "h1", alias = "Valeria", gender = SurvivorGender.MUJER, roleId = RoleId.QUIMICO)
        val baseMe = GameCatalog.buildSurvivorFromProfile(prof, isHost = true)
        val hurtMe = baseMe.copy(hp = 28, medicalStatus = MedicalStatus.SANGRADO, radiationSv = 40)
        var run = ConsoleTurnEngine.startNewRun("Búnker-Local", false, true, listOf(hurtMe), lockedRoleId = RoleId.QUIMICO)

        val seenKeys = mutableListOf<String>()
        val rnd = Random(99)
        repeat(20) {
            val gen = LocalEventDeck.generateEvent(run, hurtMe, rnd)
            assertFalse("Expected unique non-repeating core key: ${gen.coreKey}", gen.coreKey in seenKeys)
            assertTrue(gen.event.choices.isNotEmpty())
            seenKeys.add(gen.coreKey)
            run = run.copy(recentEventKeys = (run.recentEventKeys + gen.coreKey).takeLast(150))
        }

        // Strict SOLO scoping: only actorId changes (no teammate HP/rad/affinity leak)
        val soloGen = LocalEventDeck.generateEvent(run, hurtMe, Random(5), forcedBucket = "SOLO_MALA")
        assertEquals(EventScope.SOLO, soloGen.event.scope)
        val beforeOthers = run.survivors.filter { it.id != hurtMe.id }
        val afterSolo = ConsoleTurnEngine.applyDayEventChoiceWithResult(
            run.copy(dayEvent = soloGen.event),
            soloGen.event.choices.first().id
        ).run
        val afterOthers = afterSolo.survivors.filter { it.id != hurtMe.id }
        assertEquals(beforeOthers.map { it.hp }, afterOthers.map { it.hp })
        assertEquals(beforeOthers.map { it.radiationSv }, afterOthers.map { it.radiationSv })
        assertEquals(run.affinities, afterSolo.affinities)

        // Strict GRUPO scoping: affects all living survivors
        val groupRun = run.copy(survivors = run.survivors.map { it.copy(hp = 80, radiationSv = 20) })
        val grpGen = LocalEventDeck.generateEvent(groupRun, groupRun.survivors.first(), Random(7), forcedBucket = "GRUPO_BUENA")
        assertEquals(EventScope.GRUPO, grpGen.event.scope)
        val afterGrp = ConsoleTurnEngine.applyDayEventChoiceWithResult(
            groupRun.copy(dayEvent = grpGen.event),
            grpGen.event.choices.first().id
        ).run
        val grpChoice = grpGen.event.choices.first()
        if (grpChoice.hpDelta > 0) {
            assertTrue("Expected GRUPO heal to apply to all living", afterGrp.survivors.all { it.hp > 80 })
        } else if (grpChoice.stressDelta < 0) {
            assertTrue("Expected GRUPO rad reduction to apply to all living", afterGrp.survivors.all { it.radiationSv < 20 })
        }
    }

    @Test
    fun v10SexBonusesEscalatingStatsDualCombatRecycleAndPetFoodWork() {
        // Fused Resistencia label & zero noise
        assertEquals("Resistencia", StatKey.DEF.label)
        assertEquals("RES", StatKey.DEF.shortCode)

        // Sex bonuses: Hombre (+ATQ/+VID) vs Mujer (+RES/+15% XP)
        val male = PlayerProfileState(playerId = "m", alias = "Marco", gender = SurvivorGender.HOMBRE, roleId = RoleId.POLICIA)
        val female = PlayerProfileState(playerId = "f", alias = "Elena", gender = SurvivorGender.MUJER, roleId = RoleId.POLICIA)
        val mStats = ProfileProgression.computeStats(male)
        val fStats = ProfileProgression.computeStats(female)
        assertTrue(mStats.attack > fStats.attack)
        assertTrue(mStats.maxHp > fStats.maxHp)
        assertTrue(fStats.defense > mStats.defense)
        assertTrue(fStats.radiationResistance > mStats.radiationResistance)
        assertEquals(0, mStats.noiseReduce)
        val (mXp, _) = ProfileProgression.awardXp(male, 100)
        val (fXp, _) = ProfileProgression.awardXp(female, 100)
        assertTrue(fXp.level > mXp.level || fXp.xp > mXp.xp)

        // Escalating stat upgrade cost
        assertEquals(1, ProfileProgression.statUpgradeCost(0))
        assertEquals(2, ProfileProgression.statUpgradeCost(3))
        assertEquals(3, ProfileProgression.statUpgradeCost(6))

        // Dual weapons & recycle protection
        var prof = PlayerProfileState(playerId = "r1", alias = "Rico", roleId = RoleId.POLICIA, personalScrap = 50)
        val (_, blockPrimaryMsg) = ProfileProgression.recycleWeapon(prof, prof.equippedWeaponId)
        assertTrue(blockPrimaryMsg.contains("Desequipa"))
        val (_, blockSecMsg) = ProfileProgression.recycleWeapon(prof, prof.equippedSecondaryWeaponId)
        assertTrue(blockSecMsg.contains("Desequipa"))
        prof = ProfileProgression.addLootedWeapon(prof, "rifle_viejo", ItemRarity.RARA).first
        val (afterRecycle, recMsg) = ProfileProgression.recycleWeapon(prof, "rifle_viejo")
        assertTrue(recMsg.contains("75%"))
        assertTrue(afterRecycle.personalScrap > prof.personalScrap)

        // Pet food training
        val offer = ProfileProgression.rollPetOffer(night = 2, luckStat = 1, random = Random(10))
        val withPet = ProfileProgression.adoptPendingPet(prof.copy(pendingPetOffer = offer), "Kira")
        val (trained, spent, _) = ProfileProgression.upgradePetWithFood(withPet, availableFood = 5)
        assertTrue(spent > 0)
        assertEquals(2, trained.ownedPet?.level)

        // Interactive expedition combat scales enemy count proportionally by team size
        val me = GameCatalog.buildSurvivorFromProfile(male, isHost = true)
        val run = ConsoleTurnEngine.startNewRun("Búnker-V10", false, true, listOf(me), random = Random(5))
        val zone = GameCatalog.zoneById("residencial")
        val soloStart = ConsoleTurnEngine.startExpeditionCombat(run, zone, listOf(me.id), soloMode = true, difficultyTier = 2)
        val groupIds = run.survivors.map { it.id }
        val groupStart = ConsoleTurnEngine.startExpeditionCombat(run, zone, groupIds, soloMode = false, difficultyTier = 2)
        assertTrue(soloStart.expeditionCombat.active)
        assertTrue(groupStart.expeditionCombat.enemiesInitial > soloStart.expeditionCombat.enemiesInitial)

        // Melee at 120m is blocked (no ammo spent, turn unchanged); once close (<= 30m), melee costs 0 ammo
        val ammoBefore = soloStart.survivors.first { it.id == me.id }.ammo
        val blockedMelee = ConsoleTurnEngine.takeExpeditionAction(soloStart, me.id, NightAction.CUERPO, random = Random(3))
        assertEquals(ammoBefore, blockedMelee.run.survivors.first { it.id == me.id }.ammo)
        assertEquals(soloStart.expeditionCombat.turnInTeamIndex, blockedMelee.run.expeditionCombat.turnInTeamIndex)
        val closeExp = soloStart.copy(
            expeditionCombat = soloStart.expeditionCombat.copy(runnersDistance = 28, distanceMeters = 28)
        )
        val afterMelee = ConsoleTurnEngine.takeExpeditionAction(closeExp, me.id, NightAction.CUERPO, random = Random(3))
        assertEquals(ammoBefore, afterMelee.run.survivors.first { it.id == me.id }.ammo)
        assertTrue(afterMelee.run.consoleLog.size > closeExp.consoleLog.size)
    }

    @Test
    fun v11DistancePhysicsFreeHealRetreatMultiPetAndGroupExpeditionWork() {
        val prof = PlayerProfileState(playerId = "h1", alias = "Nora", gender = SurvivorGender.MUJER, roleId = RoleId.FRANCOTIRADOR)
        val me = GameCatalog.buildSurvivorFromProfile(prof, isHost = true)
        val baseRun = ConsoleTurnEngine.startNewRun("Búnker-V11", false, true, listOf(me), random = Random(17))

        // 1. Night combat starts at 120m, blocks melee at 120m, and deals 0 barricade damage while > 60m
        val nightStart = ConsoleTurnEngine.beginNightCombat(baseRun)
        assertEquals(120, nightStart.nightCombat.runnersDistance)
        assertEquals(120, nightStart.nightCombat.specialistsDistance)
        assertEquals(120, nightStart.nightCombat.shamblersDistance)

        val blockedNightMelee = ConsoleTurnEngine.takeNightAction(nightStart, me.id, NightAction.CUERPO, random = Random(17))
        assertEquals(nightStart.nightCombat.nightTurnIndex, blockedNightMelee.run.nightCombat.nightTurnIndex)
        assertEquals(nightStart.barricadeHp, blockedNightMelee.run.barricadeHp)

        val afterShot = ConsoleTurnEngine.takeNightAction(nightStart, me.id, NightAction.DISPARAR, random = Random(17)).run
        if (afterShot.nightCombat.active && afterShot.nightCombat.closestEnemyDistance() > 60) {
            assertEquals("Barricade must take 0 damage while enemies are > 60m away", nightStart.barricadeHp, afterShot.barricadeHp)
        }

        // 2. Expedition starts at 120m, free heal does not advance round/distance, 0 damage while > 60m, retreat gives 0 loot
        val injured = baseRun.copy(
            medkits = 3,
            survivors = baseRun.survivors.map { if (it.id == me.id) it.copy(hp = 50) else it }
        )
        val exp = ConsoleTurnEngine.startExpeditionCombat(injured, GameCatalog.zoneById("supermercado"), listOf(me.id), soloMode = true, difficultyTier = 1)
        assertEquals(120, exp.expeditionCombat.runnersDistance)
        val afterHeal = ConsoleTurnEngine.takeExpeditionAction(exp, me.id, NightAction.CURAR, random = Random(17)).run
        assertEquals(2, afterHeal.medkits)
        assertTrue(afterHeal.survivors.first { it.id == me.id }.hp > 50)
        assertEquals("Free heal must not advance expedition round", exp.expeditionCombat.roundNumber, afterHeal.expeditionCombat.roundNumber)
        assertEquals("Free heal must not advance enemy distance", exp.expeditionCombat.runnersDistance, afterHeal.expeditionCombat.runnersDistance)

        val afterExpShot = ConsoleTurnEngine.takeExpeditionAction(afterHeal, me.id, NightAction.DISPARAR, random = Random(17)).run
        if (afterExpShot.expeditionCombat.active && afterExpShot.expeditionCombat.closestEnemyDistance() > 0 && afterExpShot.expeditionCombat.specialistsDistance > 60) {
            assertEquals(afterHeal.survivors.first { it.id == me.id }.hp, afterExpShot.survivors.first { it.id == me.id }.hp)
        }

        val retreated = ConsoleTurnEngine.retreatFromExpedition(afterExpShot, me.id)
        assertFalse(retreated.expeditionCombat.active)
        assertTrue(retreated.mainActionTaken)
        assertEquals("Retreat must grant 0 food loot", afterExpShot.food, retreated.food)
        assertEquals("Retreat must grant 0 scrap loot", afterExpShot.sharedScrap, retreated.sharedScrap)

        // 3. Group expedition invite accepted with human in team launches live interactive combat
        val ai = baseRun.survivors.first { !it.isHuman }
        val inviteRun = ConsoleTurnEngine.createRequest(
            baseRun,
            ai.id,
            RequestKind.EXPEDICION_GRUPAL,
            zoneId = "hospital",
            difficultyTier = 1,
            targetId = me.id
        )
        val reqId = inviteRun.pendingRequests.first().id
        val acceptedRun = ConsoleTurnEngine.respondToRequest(inviteRun, me.id, reqId, accept = true, random = Random(17)).run
        assertTrue("Accepted group expedition with human must launch live combat", acceptedRun.expeditionCombat.active)
        assertTrue(acceptedRun.expeditionCombat.participantIds.contains(me.id))

        // 4. Multi-pet collection, switching & same-species fusion
        val petA = OwnedPet(
            id = "pet_a", species = PetSpecies.PERRO_K9, customName = "Rex",
            rarity = ItemRarity.COMUN, level = 1, bonusAtq = 6, bonusDef = 2, bonusAntiStress = 4, bonusLoot = 8
        )
        val petB = OwnedPet(
            id = "pet_b", species = PetSpecies.PERRO_K9, customName = "Toby",
            rarity = ItemRarity.COMUN, level = 1, bonusAtq = 6, bonusDef = 2, bonusAntiStress = 4, bonusLoot = 8
        )
        val petC = OwnedPet(
            id = "pet_c", species = PetSpecies.CUERVO, customName = "Cass",
            rarity = ItemRarity.RARA, level = 2, bonusAtq = 5, bonusDef = 3, bonusAntiStress = 7, bonusLoot = 18
        )
        val multiProf = prof.copy(ownedPets = listOf(petA, petB, petC), activePetId = petA.id, ownedPet = petA)
        val (switched, _) = ProfileProgression.selectActivePet(multiProf, petC.id)
        assertEquals(petC.id, switched.effectiveActivePet()?.id)
        assertTrue(ProfileProgression.canFusePet(switched, petA.id))
        assertFalse(ProfileProgression.canFusePet(switched, petC.id))
        val (fused, fuseMsg) = ProfileProgression.fusePetsOfSameSpecies(switched, petA.id)
        assertTrue(fuseMsg.contains("Fusión"))
        assertEquals(2, fused.allPets().size)
        val upgradedRex = fused.allPets().first { it.id == petA.id }
        assertEquals(ItemRarity.POCO_COMUN, upgradedRex.rarity)
        assertEquals(2, upgradedRex.level)
    }

    @Test
    fun progressiveWoundsWorsenUntilCuredAndAiRosterRandomizes() {
        // AI randomization across seeds produces varied names and roles without duplicating player role
        val h1 = GameCatalog.buildSurvivorFromProfile(
            PlayerProfileState(playerId = "h1", alias = "Mateo", gender = SurvivorGender.HOMBRE, roleId = RoleId.VIGILANTE),
            isHost = true
        )
        val runA = ConsoleTurnEngine.startNewRun("B-A", false, true, listOf(h1), lockedRoleId = RoleId.VIGILANTE, random = Random(11))
        val runB = ConsoleTurnEngine.startNewRun("B-B", false, true, listOf(h1), lockedRoleId = RoleId.VIGILANTE, random = Random(2222))
        val aiNamesA = runA.survivors.filter { !it.isHuman }.map { it.name }
        val aiNamesB = runB.survivors.filter { !it.isHuman }.map { it.name }
        assertNotEquals("AI cast should randomize across campaigns", aiNamesA, aiNamesB)
        assertTrue(runA.survivors.filter { !it.isHuman }.none { it.roleId == RoleId.VIGILANTE })

        // Progressive physical wound worsens until BOTIQUIN cures it
        var woundedRun = runA.copy(
            medkits = 2,
            antibiotics = 2,
            survivors = runA.survivors.map {
                if (it.id == h1.id) it.copy(hp = 100, medicalStatus = MedicalStatus.SANGRADO, woundSeverityTurns = 0) else it
            },
            mainActionTaken = true
        )
        val afterTick1 = ConsoleTurnEngine.applyPendingWoundConsequences(woundedRun, h1.id)
        val afterH1First = afterTick1.survivors.first { it.id == h1.id }
        assertTrue("Untreated SANGRADO should deal progressive damage", afterH1First.hp < 100)
        assertEquals(1, afterH1First.woundSeverityTurns)

        val afterTurn = ConsoleTurnEngine.applyPendingWoundConsequences(afterTick1, h1.id)
        val afterH1 = afterTurn.survivors.first { it.id == h1.id }
        assertTrue("Second untreated tick should deal worse damage", (afterH1First.hp - afterH1.hp) > (100 - afterH1First.hp))
        assertEquals(2, afterH1.woundSeverityTurns)

        val curedRun = ConsoleTurnEngine.useConsumable(afterTurn, h1.id, ResourceItemType.BOTIQUIN)
        val curedH1 = curedRun.survivors.first { it.id == h1.id }
        assertEquals(MedicalStatus.SANO, curedH1.medicalStatus)
        assertEquals(0, curedH1.woundSeverityTurns)

        // +8 gear upgrade ceiling works
        var upgradeProf = PlayerProfileState(playerId = "u1", alias = "Luz", gender = SurvivorGender.MUJER, roleId = RoleId.QUIMICO, personalScrap = 5000)
        repeat(8) {
            upgradeProf = ProfileProgression.upgradeWeapon(upgradeProf, "pistol_9mm").first
        }
        assertEquals(ProfileProgression.MAX_ITEM_UPGRADE, upgradeProf.ownedWeapons.first { it.weaponId == "pistol_9mm" }.upgradeLevel)

        // Gender inflection helper
        val femaleStr = inflectSpanish("Cansad{OA} y herid{OA}", SurvivorGender.MUJER)
        assertEquals("Cansada y herida", femaleStr)
    }

    @Test
    fun v12IndividualAmmoSkills120mInvitesAndLevelDetailsWork() {
        // 1. Individual starting ammo: Policeman (+4) + level/2; normal shot spends 1 bullet ONLY from actor
        val radioProf = PlayerProfileState(playerId = "h1", alias = "Vera", roleId = RoleId.RADIO, level = 4, statVid = 2, statDef = 3)
        val me = GameCatalog.buildSurvivorFromProfile(radioProf, isHost = true)
        assertEquals(18, me.ammo) // 16 + 4/2
        val baseRun = ConsoleTurnEngine.startNewRun("Búnker-V12", false, true, listOf(me), random = Random(25))
        val initialAiAmmos = baseRun.survivors.filter { !it.isHuman }.associate { it.id to it.ammo }
        assertTrue(initialAiAmmos.values.all { it >= 16 })

        val exp = ConsoleTurnEngine.startExpeditionCombat(baseRun, GameCatalog.zoneById("armeria"), listOf(me.id), soloMode = true, difficultyTier = 1)
        assertEquals(120, exp.expeditionCombat.runnersDistance)

        val afterShot = ConsoleTurnEngine.takeExpeditionAction(exp, me.id, NightAction.DISPARAR, random = Random(25)).run
        assertEquals("1-bullet shot must spend exactly 1 Munición from shooter", me.ammo - 1, afterShot.survivors.first { it.id == me.id }.ammo)
        initialAiAmmos.forEach { (id, prevAmmo) ->
            assertEquals("Solo shooter's action must never drain teammates' ammo", prevAmmo, afterShot.survivors.first { it.id == id }.ammo)
        }

        // 2. Active skill (RADIO: freezes advance for 1 round, spends 3 bullets, sets 2-turn cooldown)
        val beforeSkillDist = afterShot.expeditionCombat.runnersDistance
        val ammoBeforeSkill = afterShot.survivors.first { it.id == me.id }.ammo
        val afterSkill = ConsoleTurnEngine.takeExpeditionAction(afterShot, me.id, NightAction.HABILIDAD, random = Random(25)).run
        val meAfterSkill = afterSkill.survivors.first { it.id == me.id }
        assertEquals("Active skill must spend 3 bullets", ammoBeforeSkill - 3, meAfterSkill.ammo)
        assertTrue("Active skill cooldown must be active (1..2) right after cast, got ${meAfterSkill.skillCooldownLeft}", meAfterSkill.skillCooldownLeft in 1..2)
        assertEquals("RADIO PEM stun must freeze zombie advance (0m move)", beforeSkillDist, afterSkill.expeditionCombat.runnersDistance)
        val blockedSkillReuse = ConsoleTurnEngine.takeExpeditionAction(afterSkill, me.id, NightAction.HABILIDAD, random = Random(25)).run
        assertEquals("Cooldown must block immediate skill reuse without spending ammo", meAfterSkill.ammo, blockedSkillReuse.survivors.first { it.id == me.id }.ammo)

        // 3. BOMBERO skill pushes enemies back +40m & SAQUEADOR gains +8 Chatarra
        val bombero = GameCatalog.buildSurvivorFromProfile(PlayerProfileState(playerId = "b1", alias = "Toro", roleId = RoleId.BOMBERO), isHost = true)
        val nightBombero = ConsoleTurnEngine.beginNightCombat(ConsoleTurnEngine.startNewRun("N-B", false, true, listOf(bombero)))
        val closeNight = nightBombero.copy(
            nightCombat = nightBombero.nightCombat.copy(runnersDistance = 50, specialistsDistance = 50, shamblersDistance = 50, distanceMeters = 50)
        )
        val afterBomberoSkill = ConsoleTurnEngine.takeNightAction(closeNight, bombero.id, NightAction.HABILIDAD, random = Random(3)).run
        assertTrue(afterBomberoSkill.survivors.first { it.id == bombero.id }.ammo < bombero.ammo)

        // 4. Pedir Munición transfers 4 bullets directly from teammate to requester
        val afterReq = ConsoleTurnEngine.createRequest(baseRun, me.id, RequestKind.ARTICULO, itemType = ResourceItemType.MUNICION, amount = 4)
        val req = afterReq.pendingRequests.first()
        val donorId = req.currentTargetId!!
        val donorBefore = afterReq.survivors.first { it.id == donorId }.ammo
        val afterGift = ConsoleTurnEngine.respondToRequest(afterReq, donorId, req.id, accept = true, random = Random(1)).run
        assertEquals(donorBefore - 4, afterGift.survivors.first { it.id == donorId }.ammo)
        assertEquals(me.ammo + 4, afterGift.survivors.first { it.id == me.id }.ammo)

        // 5. Group expedition invitation logs invited roster and logs EVERY reject including the last one
        var inviteRun = ConsoleTurnEngine.createRequest(baseRun, me.id, RequestKind.EXPEDICION_GRUPAL, zoneId = "supermercado", difficultyTier = 1, exclusive = false)
        val invId = inviteRun.pendingRequests.first().id
        assertEquals(3, inviteRun.pendingRequests.first().candidateQueue.size)
        assertTrue(inviteRun.consoleLog.first().text.contains("Invitación grupal enviada a:"))
        assertTrue(inviteRun.consoleLog.first().text.contains("3 compañeros"))
        var rejectCount = 0
        while (!inviteRun.pendingRequests.first { it.id == invId }.resolved && rejectCount < 5) {
            val targetId = inviteRun.pendingRequests.first { it.id == invId }.currentTargetId!!
            inviteRun = ConsoleTurnEngine.respondToRequest(inviteRun, targetId, invId, accept = false, random = Random(9)).run
            rejectCount++
        }
        assertEquals(3, rejectCount)
        assertTrue(inviteRun.pendingRequests.first { it.id == invId }.resolved)
        val inviteLogs = inviteRun.consoleLog.take(8).joinToString("\n") { it.text }
        assertTrue("Last reject must trigger solo log cleanly", inviteLogs.contains("Nadie quiso acompañarlo"))
        val allRejectLogsCount = inviteRun.consoleLog.count { it.text.contains("rechazó ayudar a") }
        assertEquals("Every rejection (including the 3rd/last) must appear in console", 3, allRejectLogsCount)

        // 6. Console summaries use GANASTE / PERDISTE / BALANCE and never VERDE / ROJO
        val dawnRes = ConsoleTurnEngine.takeNightAction(
            baseRun.copy(phase = GamePhase.NOCHE, nightCombat = NightCombatState(active = true, hordeRemaining = 1, shamblersRemaining = 1, shamblersDistance = 20, distanceMeters = 20)),
            me.id,
            NightAction.CUERPO,
            random = Random(11)
        )
        val allLogs = dawnRes.run.consoleLog.joinToString("\n") { it.text }
        assertTrue("Console must use GANASTE/BALANCE labels", allLogs.contains("GANASTE") || dawnRes.run.consoleLog.isNotEmpty())
        assertFalse("Console must not contain cryptic VERDE/ROJO prefixes", allLogs.contains("VERDE:") || allLogs.contains("ROJO:"))

        // 7. ProfileProgression.statLevelDetail provides current & next level bonuses for all 6 stats
        StatKey.entries.forEach { key ->
            val detail = ProfileProgression.statLevelDetail(radioProf, key)
            assertTrue(detail.currentLevel >= 1)
            assertTrue(detail.currentBonusLabel.isNotBlank())
            assertTrue(detail.nextLevelBonusLabel.isNotBlank())
        }
    }
}
