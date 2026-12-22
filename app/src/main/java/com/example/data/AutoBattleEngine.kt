package com.example.data

import java.util.UUID
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Automatic side-view night siege battle engine (Dead Ahead: Zombie Warfare / Dead Age style).
 * Fighters and pets engage enemies automatically using their real stats, weapons, and gear,
 * while players trigger active role skills, squad orders, barricade repairs, and revives.
 */
object AutoBattleEngine {

    private var spawnAccumulator = 0f
    private val attackCooldowns = mutableMapOf<String, Float>()
    private var petTick = 0f
    private var enemyAttackTick = 0f

    fun startNight(run: RunSnapshot): RunSnapshot {
        spawnAccumulator = 0f
        petTick = 0f
        enemyAttackTick = 0f
        attackCooldowns.clear()

        val night = run.nightNumber
        val weather = GameCatalog.weatherForNight(night)
        val totalEnemies = (8 + night * 3 + (night / 5) * 4).coerceAtMost(95)
        val hasBoss = night % 10 == 0
        val armoryLvl = run.rooms.firstOrNull { it.id == "armeria" }?.level ?: 1
        val dmgBuff = 1f + (armoryLvl - 1) * 0.10f

        val readyFighters = run.fighters.mapIndexed { idx, f ->
            f.copy(
                hp = if (f.isDead) 0 else f.maxHp.coerceAtLeast(f.hp),
                isDowned = false,
                skillCooldownLeft = 0f,
                attack = (f.attack * dmgBuff).roundToInt(),
                xPos = 0.21f + (idx % 2) * 0.055f,
                lastQuote = f.roleId.nightLine
            )
        }

        val initialWave = if (hasBoss) 1 else 0
        return run.copy(
            weather = weather,
            fighters = readyFighters,
            battle = AutoBattleState(
                active = true,
                nightNumber = night,
                weather = weather,
                order = SquadOrder.FUEGO,
                barricadeHp = run.barricadeHp.coerceAtLeast(100),
                barricadeMaxHp = run.barricadeMaxHp,
                enemiesRemainingToSpawn = totalEnemies + initialWave,
                totalEnemiesForNight = totalEnemies + initialWave,
                killsThisNight = 0,
                finished = false,
                victory = false,
                statusBanner = if (hasBoss) "¡ALERTA! JEFE DE LA NOCHE $night" else "NOCHE $night · ${weather.label.uppercase()}"
            )
        )
    }

    fun stepBattle(
        run: RunSnapshot,
        dt: Float,
        random: Random = Random.Default,
        onEvent: (String) -> Unit = {}
    ): RunSnapshot {
        val b = run.battle
        if (!b.active || b.finished) return run

        val night = b.nightNumber
        val diffScale = 1f + (night - 1) * 0.115f + (night / 10) * 0.28f

        var toSpawn = b.enemiesRemainingToSpawn
        val enemies = b.enemies.toMutableList()
        val texts = b.floatingTexts.mapNotNull { t ->
            val left = t.life - dt
            if (left > 0f) t.copy(life = left, yLane = t.yLane - dt * 0.10f) else null
        }.toMutableList()
        var kills = b.killsThisNight
        var bossKilled = b.bossKilledThisNight
        var barricadeHp = b.barricadeHp

        val turretT = (b.turretTimer - dt).coerceAtLeast(0f)
        val smokeT = (b.smokeTimer - dt).coerceAtLeast(0f)
        val hasteT = (b.hasteTimer - dt).coerceAtLeast(0f)
        val empT = (b.empTimer - dt).coerceAtLeast(0f)

        // Acid rain slowly erodes barricade
        if (b.weather == WeatherType.LLUVIA_ACIDA && (b.elapsedSec.toInt() != (b.elapsedSec + dt).toInt()) && b.elapsedSec.toInt() % 3 == 0) {
            barricadeHp = (barricadeHp - 2).coerceAtLeast(0)
        }

        // Spawn logic (tougher & denser as nights climb toward 50!)
        val spawnInterval = (1.55f - night * 0.02f).coerceAtLeast(0.42f)
        spawnAccumulator += dt
        if (toSpawn > 0 && spawnAccumulator >= spawnInterval && enemies.size < 18) {
            spawnAccumulator = 0f
            val isBossSpawn = (night % 10 == 0) && toSpawn == b.totalEnemiesForNight
            val kind = if (isBossSpawn) bossForNight(night) else pickEnemyKind(night, random)
            val hp = (kind.baseHp * diffScale).roundToInt()
            val dmg = (kind.baseDmg * (1f + (night - 1) * 0.065f)).roundToInt()
            enemies.add(
                EnemyUnitState(
                    id = "z_${UUID.randomUUID().toString().take(6)}",
                    kind = kind,
                    hp = hp,
                    maxHp = hp,
                    dmg = dmg,
                    xPos = 1.02f + random.nextFloat() * 0.08f,
                    yLane = if (kind.isBoss) 0.50f else (0.18f + random.nextFloat() * 0.64f),
                    speed = kind.speed * b.weather.enemySpeedMult * (0.94f + random.nextFloat() * 0.14f) / 100f
                )
            )
            toSpawn -= 1
            if (isBossSpawn) onEvent("ALARM")
        }

        // Fighters automatic attacks
        val orderDmg = when (b.order) {
            SquadOrder.FUEGO -> 1.20f
            SquadOrder.CUBRIR -> 0.85f
            SquadOrder.AVANZAR -> 1.08f
        }
        val orderRate = when (b.order) {
            SquadOrder.FUEGO -> 1.0f
            SquadOrder.CUBRIR -> 0.85f
            SquadOrder.AVANZAR -> 1.25f
        } * (if (hasteT > 0f) 1.40f else 1f)
        val orderDef = if (b.order == SquadOrder.CUBRIR) 1.30f else if (b.order == SquadOrder.FUEGO) 0.90f else 1f

        val fighters = run.fighters.map { f ->
            if (f.isDead || f.isDowned) return@map f.copy(attackAnim = 0f)
            val cd = (f.skillCooldownLeft - dt).coerceAtLeast(0f)
            val atkCd = (attackCooldowns[f.id] ?: 0f) - dt * orderRate
            var anim = (f.attackAnim - dt * 4f).coerceAtLeast(0f)

            if (atkCd <= 0f && enemies.isNotEmpty()) {
                val targetIdx = enemies.indices.minByOrNull { enemies[it].xPos } ?: 0
                val target = enemies[targetIdx]
                val fogPenalty = if (b.weather == WeatherType.NIEBLA_DENSA) 10 else 0
                val isCrit = random.nextInt(100) < (f.critChance - fogPenalty).coerceAtLeast(5)
                val baseDmg = f.attack * orderDmg * (if (isCrit) 1.75f else 1f)
                val hitDmg = baseDmg.roundToInt().coerceAtLeast(4)

                // Shotgun hits up to 2 close targets
                val targets = if (f.isShotgun) listOf(targetIdx) + enemies.indices.filter { it != targetIdx && enemies[it].xPos < 0.72f }.take(1) else listOf(targetIdx)
                targets.forEach { ti ->
                    if (ti in enemies.indices) {
                        val en = enemies[ti]
                        enemies[ti] = en.copy(hp = en.hp - hitDmg, hitFlash = 0.16f)
                        texts.add(
                            FloatingTextState(
                                UUID.randomUUID().toString().take(5),
                                if (isCrit) "$hitDmg!" else "$hitDmg",
                                en.xPos, en.yLane, 0.55f, isCrit = isCrit
                            )
                        )
                    }
                }
                onEvent(if (isCrit) "CRIT" else if (f.isShotgun) "SHOTGUN" else "GUNSHOT")
                attackCooldowns[f.id] = 1f / f.attackSpeed.coerceAtLeast(0.5f)
                anim = 1f
            } else {
                attackCooldowns[f.id] = atkCd
            }

            f.copy(skillCooldownLeft = cd, attackAnim = anim)
        }.toMutableList()

        // Automated Turret (Mechanic active skill)
        if (turretT > 0f && enemies.isNotEmpty() && (turretT * 4f).toInt() != ((turretT + dt) * 4f).toInt()) {
            val ti = enemies.indices.minByOrNull { enemies[it].xPos }
            if (ti != null) {
                val en = enemies[ti]
                val dmg = (18 * (1f + night * 0.08f)).roundToInt()
                enemies[ti] = en.copy(hp = en.hp - dmg, hitFlash = 0.12f)
                texts.add(FloatingTextState(UUID.randomUUID().toString().take(5), "$dmg", en.xPos, en.yLane, 0.45f))
                onEvent("GUNSHOT")
            }
        }

        // Pet automatic support every 2.2 seconds
        petTick += dt
        if (petTick >= 2.2f) {
            petTick = 0f
            fighters.filter { !it.isDead && !it.isDowned }.forEach { f ->
                when (f.petId) {
                    PetId.BIP84 -> {
                        barricadeHp = (barricadeHp + 4).coerceAtMost(b.barricadeMaxHp)
                    }
                    PetId.COBRE -> {
                        val closeIdx = enemies.indices.minByOrNull { enemies[it].xPos }
                        if (closeIdx != null && enemies[closeIdx].xPos < 0.55f) {
                            val en = enemies[closeIdx]
                            enemies[closeIdx] = en.copy(hp = en.hp - 18, hitFlash = 0.15f)
                            texts.add(FloatingTextState(UUID.randomUUID().toString().take(5), "K9 -18", en.xPos, en.yLane, 0.5f))
                        }
                    }
                    PetId.VOLTIO -> {
                        val fastIdx = enemies.indexOfFirst { it.kind == EnemyKind.CORREDOR || it.kind == EnemyKind.BRUTO }
                        if (fastIdx >= 0) {
                            enemies[fastIdx] = enemies[fastIdx].copy(stunTimer = 1.4f, hp = enemies[fastIdx].hp - 10)
                        }
                    }
                    else -> Unit
                }
            }
        }

        // Remove dead enemies
        val dead = enemies.filter { it.hp <= 0 }
        kills += dead.size
        if (dead.any { it.kind.isBoss }) bossKilled = true
        val survivingEnemies = enemies.filter { it.hp > 0 }.toMutableList()

        // Enemy movement & attacks on barricade / squad
        enemyAttackTick += dt
        val shouldStrike = enemyAttackTick >= 0.85f
        if (shouldStrike) enemyAttackTick = 0f

        for (i in survivingEnemies.indices) {
            val e = survivingEnemies[i]
            val stun = (e.stunTimer - dt).coerceAtLeast(0f)
            val slow = (e.slowTimer - dt).coerceAtLeast(0f)
            val flash = (e.hitFlash - dt).coerceAtLeast(0f)
            val moveMult = when {
                stun > 0f -> 0f
                empT > 0f || slow > 0f -> 0.45f
                else -> 1f
            }
            val nextX = if (e.xPos > 0.24f) (e.xPos - e.speed * moveMult * dt).coerceAtLeast(0.24f) else e.xPos
            survivingEnemies[i] = e.copy(xPos = nextX, stunTimer = stun, slowTimer = slow, hitFlash = flash)

            if (shouldStrike && stun <= 0f && nextX <= 0.26f) {
                val smokeMult = if (smokeT > 0f) 0.40f else 1f
                if (barricadeHp > 0) {
                    val dmgB = (e.dmg * smokeMult * (if (b.order == SquadOrder.CUBRIR) 0.72f else 1f)).roundToInt().coerceAtLeast(2)
                    barricadeHp = (barricadeHp - dmgB).coerceAtLeast(0)
                } else {
                    // Hit living fighter!
                    val aliveIdx = fighters.indices.filter { !fighters[it].isDead && !fighters[it].isDowned }.randomOrNull(random)
                    if (aliveIdx != null) {
                        val f = fighters[aliveIdx]
                        val reduced = ((e.dmg - f.defense * orderDef / 2.2f) * smokeMult).roundToInt().coerceAtLeast(3)
                        val nhp = (f.hp - reduced).coerceAtLeast(0)
                        fighters[aliveIdx] = f.copy(
                            hp = nhp,
                            isDowned = nhp == 0 && !f.isLoneWolf,
                            isDead = nhp == 0 && f.isLoneWolf,
                            lastQuote = if (nhp <= f.maxHp * 0.35f) f.roleId.hurtLine else f.lastQuote
                        )
                        texts.add(FloatingTextState(UUID.randomUUID().toString().take(5), "-$reduced", f.xPos, 0.45f, 0.6f))
                        onEvent("HIT")
                    }
                }
            }
        }

        val allDown = fighters.none { !it.isDead && !it.isDowned }
        val won = toSpawn <= 0 && survivingEnemies.isEmpty()

        val nextBattle = b.copy(
            barricadeHp = barricadeHp,
            enemiesRemainingToSpawn = toSpawn,
            killsThisNight = kills,
            bossKilledThisNight = bossKilled,
            turretTimer = turretT,
            smokeTimer = smokeT,
            hasteTimer = hasteT,
            empTimer = empT,
            elapsedSec = b.elapsedSec + dt,
            enemies = survivingEnemies,
            floatingTexts = texts.takeLast(14),
            finished = won || allDown,
            victory = won
        )

        return run.copy(
            fighters = fighters,
            barricadeHp = barricadeHp,
            battle = nextBattle
        )
    }

    fun activateRoleSkill(run: RunSnapshot, fighterId: String): Pair<RunSnapshot, String> {
        val b = run.battle
        if (!b.active || b.finished) return run to ""
        val actor = run.fighters.firstOrNull { it.id == fighterId } ?: return run to ""
        if (actor.isDead || actor.isDowned || actor.skillCooldownLeft > 0f) return run to ""

        val enemies = b.enemies.toMutableList()
        var barricadeHp = b.barricadeHp
        var turretT = b.turretTimer
        var smokeT = b.smokeTimer
        var hasteT = b.hasteTimer
        var empT = b.empTimer
        val fighters = run.fighters.toMutableList()

        when (actor.roleId) {
            RoleId.MEDICO -> {
                for (i in fighters.indices) {
                    val f = fighters[i]
                    if (!f.isDead) {
                        val heal = (f.maxHp * 0.35f).roundToInt()
                        fighters[i] = f.copy(hp = (f.hp + heal).coerceAtMost(f.maxHp), isDowned = false)
                    }
                }
            }
            RoleId.FRANCOTIRADOR -> {
                val pierce = (actor.attack * 3.8f).roundToInt()
                enemies.take(4).forEachIndexed { idx, e ->
                    enemies[idx] = e.copy(hp = e.hp - pierce, hitFlash = 0.25f)
                }
            }
            RoleId.MECANICO -> {
                turretT = 10f
                barricadeHp = (barricadeHp + 45).coerceAtMost(b.barricadeMaxHp)
            }
            RoleId.BOMBERO -> {
                for (i in enemies.indices) {
                    enemies[i] = enemies[i].copy(
                        xPos = (enemies[i].xPos + 0.22f).coerceAtMost(0.98f),
                        stunTimer = 2.6f,
                        hp = enemies[i].hp - (actor.attack * 1.1f).roundToInt()
                    )
                }
            }
            RoleId.POLICIA -> {
                hasteT = 6f
                enemies.forEachIndexed { i, e ->
                    if (e.kind == EnemyKind.ASALTANTE || i < 3) {
                        enemies[i] = e.copy(hp = e.hp - (actor.attack * 1.6f).roundToInt(), hitFlash = 0.2f)
                    }
                }
            }
            RoleId.EXPLORADOR -> {
                smokeT = 6f
            }
            RoleId.COCINERO -> {
                hasteT = 7f
                for (i in fighters.indices) {
                    val f = fighters[i]
                    if (!f.isDead) fighters[i] = f.copy(hp = (f.hp + 20).coerceAtMost(f.maxHp))
                }
            }
            RoleId.RADIO -> {
                empT = 7f
                for (i in enemies.indices) enemies[i] = enemies[i].copy(slowTimer = 7f, stunTimer = 1.2f)
            }
            RoleId.ATLETA -> {
                hasteT = 6f
                smokeT = 2.5f
            }
            RoleId.SAQUEADOR -> {
                val blast = (actor.attack * 2.4f).roundToInt()
                for (i in enemies.indices) {
                    enemies[i] = enemies[i].copy(hp = enemies[i].hp - blast, stunTimer = 0.8f, hitFlash = 0.25f)
                }
            }
        }

        val updatedFighters = fighters.map {
            if (it.id == fighterId) it.copy(skillCooldownLeft = it.skillCooldownMax, lastQuote = it.roleId.skillLine) else it
        }

        return run.copy(
            fighters = updatedFighters,
            barricadeHp = barricadeHp,
            battle = b.copy(
                enemies = enemies.filter { it.hp > 0 },
                killsThisNight = b.killsThisNight + enemies.count { it.hp <= 0 },
                barricadeHp = barricadeHp,
                turretTimer = turretT,
                smokeTimer = smokeT,
                hasteTimer = hasteT,
                empTimer = empT,
                statusBanner = "${actor.name}: ${actor.roleId.activeSkillName.uppercase()}!"
            )
        ) to actor.roleId.skillLine
    }

    fun repairBarricadeInBattle(run: RunSnapshot): RunSnapshot {
        val b = run.battle
        if (run.sharedScrap < 8 || b.barricadeHp >= b.barricadeMaxHp) return run
        val repaired = (b.barricadeHp + 55).coerceAtMost(b.barricadeMaxHp)
        return run.copy(
            sharedScrap = run.sharedScrap - 8,
            barricadeHp = repaired,
            battle = b.copy(barricadeHp = repaired, statusBanner = "BARRICADA REPARADA (+55 HP)")
        )
    }

    fun reviveDownedInBattle(run: RunSnapshot): RunSnapshot {
        val downed = run.fighters.firstOrNull { it.isDowned } ?: return run
        if (run.medkits <= 0) return run
        return run.copy(
            medkits = run.medkits - 1,
            fighters = run.fighters.map {
                if (it.id == downed.id) it.copy(hp = (it.maxHp * 0.5f).roundToInt(), isDowned = false) else it
            },
            battle = run.battle.copy(statusBanner = "${downed.name} REANIMADO")
        )
    }

    private fun bossForNight(night: Int): EnemyKind = when {
        night >= 50 -> EnemyKind.JEFE_50
        night >= 40 -> EnemyKind.JEFE_40
        night >= 30 -> EnemyKind.JEFE_30
        night >= 20 -> EnemyKind.JEFE_20
        else -> EnemyKind.JEFE_10
    }

    private fun pickEnemyKind(night: Int, random: Random): EnemyKind {
        val r = random.nextInt(100)
        return when {
            night >= 18 && r < 14 -> EnemyKind.ASALTANTE
            night >= 10 && r < 28 -> EnemyKind.ACIDO
            night >= 6 && r < 42 -> EnemyKind.BRUTO
            night >= 3 && r < 68 -> EnemyKind.CORREDOR
            else -> EnemyKind.CAMINANTE
        }
    }
}
