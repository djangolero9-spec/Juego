package com.example

import com.example.data.*
import com.example.net.LanProtocol
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class GameEngineTest {

    @Test
    fun lootedWeaponsFusion5SlotsAndDiscoverablePetsWork() {
        var prof = PlayerProfileState(playerId = "p1", alias = "Eva", roleId = RoleId.MEDICO, personalScrap = 150)
        // Nobody starts with a pet!
        assertNull(prof.ownedPet)
        assertEquals(1, prof.ownedWeapons.size)
        assertEquals(5, prof.ownedArmors.size) // 5 starter worn clothes

        // Find duplicate weapon -> fuse to raise quality stars!
        val (dupProf, dupMsg) = ProfileProgression.addLootedWeapon(prof, "pistol_9mm", ItemRarity.POCO_COMUN)
        assertTrue(dupMsg.contains("Duplicado"))
        val (fused, fuseMsg) = ProfileProgression.fuseDuplicateWeapon(dupProf, "pistol_9mm")
        assertTrue(fuseMsg.contains("2★"))
        assertEquals(2, fused.ownedWeapons.first { it.weaponId == "pistol_9mm" }.qualityStars)
        assertEquals(ItemRarity.POCO_COMUN, fused.ownedWeapons.first { it.weaponId == "pistol_9mm" }.rarity)

        // Find new armor in PANTALON slot
        val (withPants, _) = ProfileProgression.addLootedArmor(fused, "pantalon_blind", ItemRarity.RARA)
        val (equipped, _) = ProfileProgression.equipArmor(withPants, "pantalon_blind")
        assertEquals("pantalon_blind", equipped.equippedArmorIds["PANTALON"])
        assertTrue(ProfileProgression.computeStats(equipped).defense > ProfileProgression.computeStats(prof).defense)

        // Discover pet -> reject sets long cooldown -> later adopt & upgrade!
        val offer = ProfileProgression.rollPetOffer(night = 2, luckStat = 1, random = Random(42))
        val withOffer = equipped.copy(pendingPetOffer = offer)
        val rejected = ProfileProgression.rejectPendingPet(withOffer, currentNight = 2)
        assertNull(rejected.ownedPet)
        assertTrue(rejected.nextPetOfferNight >= 6)

        val adopted = ProfileProgression.adoptPendingPet(withOffer, "Chispas")
        assertEquals("Chispas", adopted.ownedPet?.customName)
        val (upgradedPet, _) = ProfileProgression.upgradePet(adopted)
        assertEquals(2, upgradedPet.ownedPet?.level)
    }

    @Test
    fun eightSurvivorsLinearTurnsRequestQueueAndPermanentDeathWork() {
        val prof = PlayerProfileState(playerId = "h1", alias = "Ana", roleId = RoleId.MEDICO)
        val me = GameCatalog.buildSurvivorFromProfile(prof, isHost = true)
        var run = ConsoleTurnEngine.startNewRun("Búnker-Test", false, true, listOf(me))
        assertEquals(8, run.survivors.size)
        assertTrue(run.survivors.all { it.petSpecies == null })

        // Broadcast antibiotic request from h1 -> reject first passes to second!
        run = ConsoleTurnEngine.createRequest(run, me.id, RequestKind.ARTICULO, itemType = ResourceItemType.ANTIBIOTICO)
        val reqId = run.pendingRequests.first().id
        val firstTarget = run.pendingRequests.first().currentTargetId!!
        run = ConsoleTurnEngine.respondToRequest(run, firstTarget, reqId, accept = false, random = Random(1)).run
        val afterReject = run.pendingRequests.first()
        assertFalse(afterReject.resolved)
        assertNotEquals(firstTarget, afterReject.currentTargetId)

        // Accept second -> exclusive request cancels remaining copies!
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
    fun lanProtocolRoundtripWorks() {
        val join = LanJoinPayload(
            playerId = "p2", name = "Leo", roleId = RoleId.RADIO, level = 3,
            maxHp = 180, attack = 34, defense = 12, critChance = 20, antiStress = 6, noiseReduce = 4,
            weaponName = "Subfusil MP-84", weaponRarity = ItemRarity.RARA, weaponStars = 2, weaponUpgrade = 1, isMelee = false
        )
        assertEquals(join, LanProtocol.decodeJoin(LanProtocol.encodeJoin(join)))

        val run = RunSnapshot(sessionId = "w1", roomName = "Búnker-86", nightNumber = 15, energy = 22, antibiotics = 1, calmingItems = 2)
        val decoded = LanProtocol.decodeRun(LanProtocol.encodeRun(run))
        assertEquals(15, decoded?.nightNumber)
        assertEquals(22, decoded?.energy)
        assertEquals(1, decoded?.antibiotics)
    }

    @Test
    fun simulate50NightDifficultyCurve() {
        val noviceAvg = runSimulation(profileLevel = 1, gearTier = 0, cooperate = true, runs = 15, seedBase = 100)
        val midAvg = runSimulation(profileLevel = 5, gearTier = 1, cooperate = true, runs = 15, seedBase = 300)
        val vetAvg = runSimulation(profileLevel = 10, gearTier = 2, cooperate = true, runs = 15, seedBase = 500)
        val selfishAvg = runSimulation(profileLevel = 1, gearTier = 0, cooperate = false, runs = 15, seedBase = 700)

        println("SIM_RESULTS => Novice avg night: ${"%.1f".format(noviceAvg)} | Mid coop: ${"%.1f".format(midAvg)} | Veteran: ${"%.1f".format(vetAvg)} | Selfish: ${"%.1f".format(selfishAvg)}")

        // Verify the game is genuinely demanding for novices (cannot trivially clear 50 nights at Lv.1!)
        assertTrue("Expected novice run to be hard (< 35 avg night), got $noviceAvg", noviceAvg < 35.0)
        // Verify progression / gear meaningfully extends survival
        assertTrue("Expected veteran ($vetAvg) to outperform novice ($noviceAvg)", vetAvg >= noviceAvg)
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
                    // Answer pending requests if cooperative
                    run.pendingRequests.filter { !it.resolved }.forEach { req ->
                        val responder = req.currentTargetId ?: active.id
                        run = ConsoleTurnEngine.respondToRequest(run, responder, req.id, accept = cooperate, random = rnd).run
                    }
                    // Pick smart zone or solo rush if selfish
                    val zId = if (!cooperate) "base_militar" else when {
                        run.food < 10 -> "supermercado"
                        run.antibiotics < 1 -> "hospital"
                        run.ammo < 18 -> "comisaria"
                        run.calmingItems < 1 -> "musica_cine"
                        else -> "subestacion"
                    }
                    if (active.lifeStatus == LifeStatus.VIVO) {
                        run = ConsoleTurnEngine.resolveExpedition(run, GameCatalog.zoneById(zId), listOf(active.id), soloMode = !cooperate, random = rnd).run
                    }
                    run = ConsoleTurnEngine.endTurnAndAdvance(run, random = rnd).run
                } else {
                    val act = if (run.ammo >= 3) NightAction.DISPARAR else NightAction.CUERPO
                    val nextRes = ConsoleTurnEngine.takeNightAction(run, active.id, act, random = rnd)
                    if (nextRes.run == run) {
                        val fallback = run.livingSurvivors().firstOrNull() ?: break
                        run = ConsoleTurnEngine.takeNightAction(run, fallback.id, act, random = rnd).run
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

        run = ConsoleTurnEngine.createRequest(run, me.id, RequestKind.EXPEDICION_GRUPAL, zoneId = "residencial", exclusive = false)
        val req = run.pendingRequests.first()
        assertFalse(req.candidateQueue.contains(me.id))
        assertNotEquals(me.id, req.currentTargetId)

        // Attempting to self-accept must be ignored!
        val afterSelf = ConsoleTurnEngine.respondToRequest(run, me.id, req.id, accept = true, random = Random(7)).run
        assertEquals(req.currentTargetId, afterSelf.pendingRequests.first().currentTargetId)
        assertTrue(afterSelf.pendingRequests.first().acceptedIds.isEmpty())

        // Stepping AI responses resolves the expedition cleanly without looping!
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
        assertTrue("Expected at least 60 handcrafted cores", LocalEventCores.ALL.size >= 60)
        val prof = PlayerProfileState(playerId = "h1", alias = "Franco", roleId = RoleId.MEDICO)
        val baseMe = GameCatalog.buildSurvivorFromProfile(prof, isHost = true)
        val hurtMe = baseMe.copy(hp = 28, medicalStatus = MedicalStatus.HERIDO, stress = 78)
        var run = ConsoleTurnEngine.startNewRun("Búnker-Local", false, true, listOf(hurtMe))

        val seenKeys = mutableListOf<String>()
        val rnd = Random(99)
        repeat(25) {
            val gen = LocalEventDeck.generateEvent(run, hurtMe, rnd)
            assertFalse("Expected unique non-repeating core key: ${gen.coreKey}", gen.coreKey in seenKeys)
            assertEquals(3, gen.event.choices.size)
            assertTrue(gen.event.conditionTag.contains("MED"))
            seenKeys.add(gen.coreKey)
            run = run.copy(recentEventKeys = (run.recentEventKeys + gen.coreKey).takeLast(28))
        }
    }
}
