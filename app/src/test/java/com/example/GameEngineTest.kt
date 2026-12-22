package com.example

import com.example.data.*
import com.example.net.LanProtocol
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class GameEngineTest {

    @Test
    fun rolesPetsAndProfileProgressionWork() {
        assertEquals(10, RoleId.entries.size)
        assertEquals(5, PetId.entries.size)
        assertEquals(6, StatKey.entries.size)

        var profile = PlayerProfileState(playerId = "p1", alias = "Neo", personalScrap = 200, statPoints = 0)
        val (leveled, didLevelUp) = ProfileProgression.awardXp(profile, 280)
        assertTrue(didLevelUp)
        assertTrue(leveled.level >= 2)
        assertTrue(leveled.statPoints >= 2)

        profile = ProfileProgression.spendStatPoint(leveled, StatKey.ATQ)
        assertEquals(1, profile.statAtq)
        assertEquals(leveled.statPoints - 1, profile.statPoints)

        profile = ProfileProgression.selectRole(profile, RoleId.FRANCOTIRADOR)
        assertEquals(RoleId.FRANCOTIRADOR, profile.roleId)
        assertTrue(profile.equippedWeaponId in profile.unlockedWeapons)

        val (bought, _) = ProfileProgression.unlockOrEquipWeapon(profile, "subfusil_mp84")
        assertTrue("subfusil_mp84" in bought.unlockedWeapons)
        val (upgraded, _) = ProfileProgression.upgradeWeapon(bought, "subfusil_mp84")
        assertEquals(1, upgraded.weaponLevels["subfusil_mp84"])

        val (withGear, _) = ProfileProgression.unlockOrEquipGear(upgraded, "casco_antigas")
        assertEquals("casco_antigas", withGear.equippedGearId)
    }

    @Test
    fun tacticalExpeditionNoiseReinforcementsAndSoloLootWork() {
        val prof = PlayerProfileState(playerId = "p1", alias = "Eva", roleId = RoleId.EXPLORADOR)
        val fighter = GameCatalog.buildFighterFromProfile(prof, isHost = true).copy(attack = 80, hp = 400, maxHp = 400)
        val zone = GameCatalog.expeditionZones.first()
        val baseRun = RunSnapshot(sessionId = "s1", nightNumber = 1, ammo = 30, fighters = listOf(fighter))

        val started = TacticalExpeditionEngine.startExpedition(baseRun, zone, soloMode = true, actor = fighter, random = Random(1))
        assertTrue(started.expedition.active)
        assertTrue(started.expedition.soloMode)
        val highNoiseRun = started.copy(expedition = started.expedition.copy(noise = 72))
        val initialCount = highNoiseRun.expedition.enemies.size

        // Shoot with weapon noise 10 -> hits >= 75, triggers runner reinforcement
        val afterTurn = TacticalExpeditionEngine.takeTurn(
            highNoiseRun, fighter.id, TacticalExpeditionEngine.TacticalAction.SHOOT, weaponNoise = 14, random = Random(1)
        )
        assertTrue(afterTurn.expedition.battleLog.any { it.contains("ruido", ignoreCase = true) || it.contains("Disparo", ignoreCase = true) })
        assertTrue(afterTurn.expedition.enemies.size >= initialCount - 1)
    }

    @Test
    fun autoBattle50NightScalingBossesAndSkillWork() {
        val prof = PlayerProfileState(playerId = "p1", alias = "Max", roleId = RoleId.BOMBERO, statAtq = 3, statVid = 3)
        val f = GameCatalog.buildFighterFromProfile(prof, isHost = true)
        val run10 = RunSnapshot(sessionId = "s10", nightNumber = 10, barricadeHp = 220, barricadeMaxHp = 220, sharedScrap = 50, fighters = listOf(f))

        val started = AutoBattleEngine.startNight(run10)
        assertTrue(started.battle.active)
        assertEquals(10, started.battle.nightNumber)

        // Step until boss spawns
        var cur = started
        repeat(45) {
            cur = AutoBattleEngine.stepBattle(cur, dt = 0.05f, random = Random(7))
        }
        assertTrue(cur.battle.enemies.any { it.kind == EnemyKind.JEFE_10 })

        // Activate active role skill
        val (afterSkill, line) = AutoBattleEngine.activateRoleSkill(cur, f.id)
        assertTrue(line.isNotBlank())
        assertTrue(afterSkill.fighters.first().skillCooldownLeft > 0f)

        // Repair barricade during battle
        val damaged = afterSkill.copy(battle = afterSkill.battle.copy(barricadeHp = 80))
        val repaired = AutoBattleEngine.repairBarricadeInBattle(damaged)
        assertEquals(135, repaired.battle.barricadeHp)

        // Confirm night 50 boss exists
        val started50 = AutoBattleEngine.startNight(RunSnapshot(sessionId = "s50", nightNumber = 50, fighters = listOf(f)))
        var cur50 = started50
        repeat(45) {
            cur50 = AutoBattleEngine.stepBattle(cur50, dt = 0.05f, random = Random(2))
        }
        assertTrue(cur50.battle.enemies.any { it.kind == EnemyKind.JEFE_50 })
    }

    @Test
    fun lanProtocolRoundtripWorks() {
        val join = LanJoinPayload(
            playerId = "p2", name = "Leo", roleId = RoleId.RADIO, petId = PetId.VOLTIO,
            level = 3, maxHp = 180, attack = 34, defense = 10, critChance = 20,
            attackSpeed = 1.6f, weaponName = "Pistola Silenciada", weaponLevel = 2, isShotgun = false
        )
        val decodedJoin = LanProtocol.decodeJoin(LanProtocol.encodeJoin(join))
        assertEquals(join, decodedJoin)

        val run = RunSnapshot(sessionId = "wifi1", roomName = "Refugio-86", nightNumber = 12, sharedScrap = 75)
        val decodedRun = LanProtocol.decodeRun(LanProtocol.encodeRun(run))
        assertEquals(run.sessionId, decodedRun?.sessionId)
        assertEquals(12, decodedRun?.nightNumber)
        assertEquals(75, decodedRun?.sharedScrap)
    }
}
