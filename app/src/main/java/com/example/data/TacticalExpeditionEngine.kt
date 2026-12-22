package com.example.data

import java.util.UUID
import kotlin.math.roundToInt
import kotlin.random.Random

object ProfileProgression {

    fun awardXp(profile: PlayerProfileState, xpGain: Int): Pair<PlayerProfileState, Boolean> {
        var lvl = profile.level
        var xp = profile.xp + xpGain
        var pts = profile.statPoints
        var leveledUp = false
        while (xp >= 100 + (lvl - 1) * 55) {
            xp -= (100 + (lvl - 1) * 55)
            lvl += 1
            pts += 2
            leveledUp = true
        }
        return profile.copy(level = lvl, xp = xp, statPoints = pts) to leveledUp
    }

    fun spendStatPoint(profile: PlayerProfileState, key: StatKey): PlayerProfileState {
        if (profile.statPoints <= 0) return profile
        val base = profile.copy(statPoints = profile.statPoints - 1)
        return when (key) {
            StatKey.VID -> base.copy(statVid = base.statVid + 1)
            StatKey.ATQ -> base.copy(statAtq = base.statAtq + 1)
            StatKey.DEF -> base.copy(statDef = base.statDef + 1)
            StatKey.PRE -> base.copy(statPre = base.statPre + 1)
            StatKey.VEL -> base.copy(statVel = base.statVel + 1)
            StatKey.SUE -> base.copy(statSue = base.statSue + 1)
        }
    }

    fun selectRole(profile: PlayerProfileState, role: RoleId): PlayerProfileState {
        val defaultW = role.defaultWeaponId
        val unlocked = (profile.unlockedWeapons + defaultW).distinct()
        val levels = profile.weaponLevels.toMutableMap()
        if (!levels.containsKey(defaultW)) levels[defaultW] = 0
        return profile.copy(
            roleId = role,
            equippedWeaponId = defaultW,
            unlockedWeapons = unlocked,
            weaponLevels = levels
        )
    }

    fun unlockOrEquipWeapon(profile: PlayerProfileState, weaponId: String): Pair<PlayerProfileState, String> {
        val w = GameCatalog.weaponById(weaponId)
        if (weaponId in profile.unlockedWeapons) {
            return profile.copy(equippedWeaponId = weaponId) to "Equipada: ${w.name}"
        }
        if (profile.personalScrap < w.unlockCostScrap) {
            return profile to "Necesitas ${w.unlockCostScrap} chatarra personal."
        }
        val levels = profile.weaponLevels.toMutableMap().apply { put(weaponId, 0) }
        return profile.copy(
            personalScrap = profile.personalScrap - w.unlockCostScrap,
            unlockedWeapons = profile.unlockedWeapons + weaponId,
            weaponLevels = levels,
            equippedWeaponId = weaponId
        ) to "¡Desbloqueada y equipada: ${w.name}!"
    }

    fun upgradeWeapon(profile: PlayerProfileState, weaponId: String): Pair<PlayerProfileState, String> {
        if (weaponId !in profile.unlockedWeapons) return profile to "Desbloquea el arma primero."
        val lvl = profile.weaponLevels[weaponId] ?: 0
        if (lvl >= 5) return profile to "Ya está al nivel máximo (+5)."
        val cost = (lvl + 1) * 25
        if (profile.personalScrap < cost) return profile to "Necesitas $cost chatarra personal."
        val map = profile.weaponLevels.toMutableMap().apply { put(weaponId, lvl + 1) }
        return profile.copy(
            personalScrap = profile.personalScrap - cost,
            weaponLevels = map
        ) to "¡Arma mejorada a +${lvl + 1}!"
    }

    fun unlockOrEquipGear(profile: PlayerProfileState, gearId: String): Pair<PlayerProfileState, String> {
        val g = GameCatalog.gearById(gearId)
        if (gearId in profile.unlockedGear) {
            return profile.copy(equippedGearId = gearId) to "Equipado: ${g.name}"
        }
        if (profile.personalScrap < g.costScrap) {
            return profile to "Necesitas ${g.costScrap} chatarra personal."
        }
        return profile.copy(
            personalScrap = profile.personalScrap - g.costScrap,
            unlockedGear = profile.unlockedGear + gearId,
            equippedGearId = gearId
        ) to "¡Comprado y equipado: ${g.name}!"
    }
}

object TacticalExpeditionEngine {

    fun startExpedition(
        run: RunSnapshot,
        zone: ExpeditionZoneState,
        soloMode: Boolean,
        actor: SquadFighterState,
        random: Random = Random.Default
    ): RunSnapshot {
        val enemyCount = (2 + zone.danger).coerceIn(2, 6)
        val enemies = (0 until enemyCount).map { idx ->
            val kind = when {
                zone.danger >= 4 && idx == 0 -> EnemyKind.ASALTANTE
                zone.danger >= 3 && idx == 1 -> EnemyKind.BRUTO
                zone.danger >= 2 && idx % 2 == 1 -> EnemyKind.CORREDOR
                else -> EnemyKind.CAMINANTE
            }
            val scale = 1f + (run.nightNumber - 1) * 0.08f
            val hp = (kind.baseHp * scale).roundToInt()
            ExpeditionEnemyState(
                id = "ex_${UUID.randomUUID().toString().take(6)}",
                kind = kind,
                hp = hp,
                maxHp = hp,
                dmg = (kind.baseDmg * scale).roundToInt(),
                inCover = kind == EnemyKind.ASALTANTE
            )
        }
        val noiseStart = (10 + zone.danger * 4)
            .let { if (actor.roleId == RoleId.EXPLORADOR) (it * 0.6f).roundToInt() else it }
            .let { if (actor.petId == PetId.ESTATICA) (it - 6).coerceAtLeast(4) else it }

        val startAmmo = minOf(run.ammo, 12)
        val ex = TacticalExpeditionState(
            active = true,
            zoneId = zone.id,
            zoneName = zone.name,
            noise = noiseStart,
            ammoLeft = startAmmo,
            soloMode = soloMode,
            enemies = enemies,
            battleLog = listOf(
                "Entrando a ${zone.name} (${if (soloMode) "MODO SOLO · BOTÍN ×2" else "ESCUADRÓN"}).",
                "${enemies.size} hostiles detectados. Ruido inicial: $noiseStart%."
            )
        )
        return run.copy(
            ammo = (run.ammo - startAmmo).coerceAtLeast(0),
            expedition = ex
        )
    }

    enum class TacticalAction { SHOOT, SILENT_STRIKE, COVER, SKILL, EXTRACT }

    fun takeTurn(
        run: RunSnapshot,
        actorId: String,
        action: TacticalAction,
        weaponNoise: Int,
        random: Random = Random.Default
    ): RunSnapshot {
        val ex = run.expedition
        if (!ex.active || ex.finished) return run
        val actor = run.fighters.firstOrNull { it.id == actorId } ?: return run
        val log = ex.battleLog.toMutableList()
        var enemies = ex.enemies.toMutableList()
        var ammo = ex.ammoLeft
        var noise = ex.noise
        var inCover = ex.playerInCover
        var lootScrap = ex.lootScrap
        var lootFood = ex.lootFood
        var lootWater = ex.lootWater
        var lootAmmo = ex.lootAmmo
        var lootXp = ex.lootXp

        val mult = if (ex.soloMode) 2f else 1f
        val livingIdx = enemies.indexOfFirst { it.hp > 0 }

        when (action) {
            TacticalAction.EXTRACT -> {
                log.add(0, "Extracción completada. Botín llevado al refugio.")
                return finishExpedition(run, ex.copy(battleLog = log.take(10), finished = true, won = true))
            }
            TacticalAction.COVER -> {
                inCover = true
                noise = (noise - 10).coerceAtLeast(0)
                log.add(0, "${actor.name} toma cobertura (-10 ruido, -50% daño recibido).")
            }
            TacticalAction.SILENT_STRIKE -> {
                if (livingIdx >= 0) {
                    val dmg = (actor.attack * 0.9f + if (actor.roleId == RoleId.ATLETA || actor.roleId == RoleId.EXPLORADOR) 10 else 0).roundToInt()
                    val e = enemies[livingIdx]
                    enemies[livingIdx] = e.copy(hp = (e.hp - dmg).coerceAtLeast(0))
                    noise = (noise + 3).coerceAtMost(100)
                    log.add(0, "Golpe silencioso a ${e.kind.label}: -$dmg HP (+3 ruido).")
                }
            }
            TacticalAction.SHOOT -> {
                if (ammo <= 0) {
                    log.add(0, "¡Sin munición! Usa Golpe Silencioso o Extraer.")
                } else if (livingIdx >= 0) {
                    ammo -= 1
                    val e = enemies[livingIdx]
                    val crit = random.nextInt(100) < actor.critChance
                    val coverMult = if (e.inCover) 0.7f else 1f
                    val dmg = (actor.attack * (if (crit) 1.75f else 1.1f) * coverMult).roundToInt()
                    enemies[livingIdx] = e.copy(hp = (e.hp - dmg).coerceAtLeast(0))
                    val noiseAdd = (weaponNoise * if (actor.roleId == RoleId.EXPLORADOR) 0.6f else 1f).roundToInt()
                    noise = (noise + noiseAdd).coerceAtMost(100)
                    log.add(0, "${if (crit) "¡CRÍTICO! " else ""}Disparo a ${e.kind.label}: -$dmg HP (+$noiseAdd ruido).")
                }
            }
            TacticalAction.SKILL -> {
                val dmg = (actor.attack * 1.6f).roundToInt()
                enemies = enemies.map { e ->
                    if (e.hp > 0) e.copy(hp = (e.hp - dmg).coerceAtLeast(0)) else e
                }.toMutableList()
                noise = (noise + 14).coerceAtMost(100)
                log.add(0, "${actor.roleId.activeSkillName}: -$dmg HP a todos (+14 ruido).")
            }
        }

        // Collect newly defeated enemies
        val defeatedNow = enemies.filter { it.hp <= 0 }
        enemies = enemies.filter { it.hp > 0 }.toMutableList()
        defeatedNow.forEach { d ->
            lootScrap += (d.kind.scrapReward * mult).roundToInt()
            lootXp += (d.kind.xpReward * mult).roundToInt()
            lootAmmo += if (random.nextInt(100) < 40) (2 * mult).roundToInt() else 0
            lootFood += if (random.nextInt(100) < 28) 1 else 0
            lootWater += if (random.nextInt(100) < 28) 1 else 0
        }

        // Noise reinforcements!
        if (noise >= 75 && enemies.isNotEmpty()) {
            val scale = 1f + (run.nightNumber - 1) * 0.08f
            val rHp = (EnemyKind.CORREDOR.baseHp * scale).roundToInt()
            enemies.add(ExpeditionEnemyState("rf_${UUID.randomUUID().toString().take(5)}", EnemyKind.CORREDOR, rHp, rHp, (EnemyKind.CORREDOR.baseDmg * scale).roundToInt()))
            noise = 50
            log.add(0, "⚠ ¡Demasiado ruido! Llega un Corredor de refuerzo.")
        }

        // Enemies counterattack
        var fighterHp = actor.hp
        var totalDmgTaken = 0
        if (enemies.isNotEmpty()) {
            enemies.take(2).forEach { e ->
                val raw = (e.dmg - actor.defense / 2).coerceAtLeast(4)
                val mitigated = if (inCover) (raw * 0.5f).roundToInt() else raw
                totalDmgTaken += mitigated
            }
            fighterHp = (fighterHp - totalDmgTaken).coerceAtLeast(0)
            log.add(0, "Enemigos contraatacan: -$totalDmgTaken HP.")
        }

        val updatedFighters = run.fighters.map { if (it.id == actor.id) it.copy(hp = fighterHp) else it }

        if (fighterHp <= 0) {
            log.add(0, "¡${actor.name} cayó en la expedición!")
            val lost = ex.copy(
                ammoLeft = ammo, noise = noise, playerInCover = false,
                enemies = enemies, lootScrap = lootScrap / 2, lootXp = lootXp / 2,
                battleLog = log.take(10), finished = true, won = false
            )
            return finishExpedition(run.copy(fighters = updatedFighters), lost)
        }

        if (enemies.isEmpty()) {
            val zone = GameCatalog.expeditionZones.firstOrNull { it.id == ex.zoneId }
            lootScrap += ((zone?.scrapReward ?: 16) * mult).roundToInt()
            lootFood += ((zone?.foodReward ?: 2) * mult).roundToInt()
            lootWater += ((zone?.waterReward ?: 2) * mult).roundToInt()
            lootAmmo += ((zone?.ammoReward ?: 8) * mult).roundToInt()
            lootXp += ((zone?.xpReward ?: 45) * mult).roundToInt()
            log.add(0, "¡Zona asegurada! +$lootScrap chatarra, +$lootFood comida, +$lootWater agua, +$lootAmmo mun.")
            return finishExpedition(
                run.copy(fighters = updatedFighters),
                ex.copy(
                    ammoLeft = ammo, noise = noise, playerInCover = false,
                    enemies = emptyList(), lootScrap = lootScrap, lootFood = lootFood,
                    lootWater = lootWater, lootAmmo = lootAmmo, lootXp = lootXp,
                    battleLog = log.take(10), finished = true, won = true
                )
            )
        }

        return run.copy(
            fighters = updatedFighters,
            expedition = ex.copy(
                ammoLeft = ammo, noise = noise, playerInCover = inCover,
                enemies = enemies, lootScrap = lootScrap, lootFood = lootFood,
                lootWater = lootWater, lootAmmo = lootAmmo, lootXp = lootXp,
                battleLog = log.take(10)
            )
        )
    }

    private fun finishExpedition(run: RunSnapshot, finishedEx: TacticalExpeditionState): RunSnapshot {
        return run.copy(
            sharedScrap = run.sharedScrap + finishedEx.lootScrap,
            food = run.food + finishedEx.lootFood,
            water = run.water + finishedEx.lootWater,
            ammo = run.ammo + finishedEx.lootAmmo + finishedEx.ammoLeft,
            noiseLevel = (run.noiseLevel + (finishedEx.noise / 3)).coerceIn(0, 100),
            expedition = finishedEx,
            chronicle = (listOf("Expedición ${finishedEx.zoneName}: ${if (finishedEx.won) "ÉXITO" else "RETIRADA"} (+${finishedEx.lootScrap} chatarra)") + run.chronicle).take(40)
        )
    }
}
