package com.example.data

import java.util.UUID
import kotlin.math.roundToInt
import kotlin.random.Random

data class ComputedStats(
    val maxHp: Int,
    val attack: Int,
    val defense: Int,
    val critChance: Int,
    val radiationResistance: Int,
    val noiseReduce: Int
)

data class StatLevelDetail(
    val currentLevel: Int,
    val currentBonusLabel: String,
    val nextLevelBonusLabel: String
)

object ProfileProgression {

    const val MAX_ITEM_UPGRADE = 8

    fun weaponUpgradeCost(ow: OwnedWeapon): Int = 22 + ow.upgradeLevel * 18
    fun armorUpgradeCost(oa: OwnedArmor): Int = if (oa.duplicates > 0) 0 else 18 + oa.upgradeLevel * 16

    fun statUpgradeCost(currentInvested: Int): Int = 1 + (currentInvested / 3)

    fun statLevelDetail(profile: PlayerProfileState, key: StatKey): StatLevelDetail {
        val base = when (key) {
            StatKey.VID -> profile.roleId.baseVid
            StatKey.ATQ -> profile.roleId.baseAtq
            StatKey.DEF -> profile.roleId.baseDef
            StatKey.PRE -> profile.roleId.basePre
            StatKey.VEL -> profile.roleId.baseVel
            StatKey.SUE -> profile.roleId.baseSue
        }
        val inv = currentInvested(profile, key)
        val lvl = base + inv
        return when (key) {
            StatKey.VID -> {
                val curHp = lvl * 18
                val nextHp = (lvl + 1) * 18
                val curPct = (lvl * 12.5f).roundToInt()
                val nextPct = ((lvl + 1) * 12.5f).roundToInt()
                StatLevelDetail(
                    currentLevel = lvl,
                    currentBonusLabel = "Nv.$lvl: +$curHp HP máx (+$curPct% vida base)",
                    nextLevelBonusLabel = "Sig. Nv.${lvl + 1}: +$nextHp HP (+18 HP · +12.5%)"
                )
            }
            StatKey.ATQ -> {
                val curAtq = lvl * 5
                val nextAtq = (lvl + 1) * 5
                val curPct = lvl * 10
                val nextPct = (lvl + 1) * 10
                StatLevelDetail(
                    currentLevel = lvl,
                    currentBonusLabel = "Nv.$lvl: +$curAtq Daño (+$curPct% potencia)",
                    nextLevelBonusLabel = "Sig. Nv.${lvl + 1}: +$nextAtq Daño (+5 ATQ · +10%)"
                )
            }
            StatKey.DEF -> {
                val curDef = lvl * 4
                val curRad = lvl * 3
                val mitPct = (curDef / 2.2f).roundToInt().coerceAtMost(65)
                val nextDef = (lvl + 1) * 4
                val nextRad = (lvl + 1) * 3
                val nextMitPct = (nextDef / 2.2f).roundToInt().coerceAtMost(65)
                StatLevelDetail(
                    currentLevel = lvl,
                    currentBonusLabel = "Nv.$lvl: $curDef RES (-$mitPct% daño, -$curRad% radiación)",
                    nextLevelBonusLabel = "Sig. Nv.${lvl + 1}: $nextDef RES (-$nextMitPct% daño, -$nextRad% rad)"
                )
            }
            StatKey.PRE -> {
                val curCrit = lvl * 4
                val nextCrit = (lvl + 1) * 4
                StatLevelDetail(
                    currentLevel = lvl,
                    currentBonusLabel = "Nv.$lvl: +$curCrit% Crítico (×1.75 daño)",
                    nextLevelBonusLabel = "Sig. Nv.${lvl + 1}: +$nextCrit% Crítico (+4%)"
                )
            }
            StatKey.VEL -> {
                val curEva = lvl * 4
                val nextEva = (lvl + 1) * 4
                StatLevelDetail(
                    currentLevel = lvl,
                    currentBonusLabel = "Nv.$lvl: +$curEva% Evasión (menos mordidas)",
                    nextLevelBonusLabel = "Sig. Nv.${lvl + 1}: +$nextEva% Evasión (+4%)"
                )
            }
            StatKey.SUE -> {
                val curS = lvl * 6
                val nextS = (lvl + 1) * 6
                StatLevelDetail(
                    currentLevel = lvl,
                    currentBonusLabel = "Nv.$lvl: +$curS% Rareza de botín y rescates",
                    nextLevelBonusLabel = "Sig. Nv.${lvl + 1}: +$nextS% Rareza y suerte (+6%)"
                )
            }
        }
    }

    fun computeStats(profile: PlayerProfileState): ComputedStats {
        val role = profile.roleId
        val wOwned = profile.ownedWeapons.firstOrNull { it.weaponId == profile.equippedWeaponId }
            ?: profile.ownedWeapons.firstOrNull()
        val wDef = wOwned?.let { GameCatalog.weaponById(it.weaponId) } ?: GameCatalog.weapons.first()
        val wMult = if (wOwned != null) {
            wOwned.rarity.powerMult * (1f + (wOwned.qualityStars - 1) * wOwned.rarity.starBonus)
        } else 1f
        val weaponDmg = (wDef.baseDamage * wMult + (wOwned?.upgradeLevel ?: 0) * 7).roundToInt()

        var gearVid = 0
        var gearRes = 0
        var gearAtq = 0
        var gearPre = 0
        var gearRadiationRes = 0
        EquipSlot.entries.forEach { slot ->
            val eqId = profile.equippedArmorIds[slot.name] ?: return@forEach
            val owned = profile.ownedArmors.firstOrNull { it.itemId == eqId && it.slot == slot } ?: return@forEach
            val def = GameCatalog.armorById(owned.itemId)
            val mult = owned.rarity.powerMult * (1f + owned.upgradeLevel * 0.11f)
            gearVid += (def.baseVid * mult).roundToInt()
            gearRes += (def.baseDef * mult).roundToInt()
            gearAtq += (def.baseAtq * mult).roundToInt()
            gearPre += (def.basePre * mult).roundToInt()
            gearRadiationRes += (def.baseAntiStress * mult).roundToInt()
        }

        // Sex bonuses (applied strictly from chosen profile sex)
        val maleAtqBonus = if (profile.gender == SurvivorGender.HOMBRE) 2 else 0
        val maleVidBonus = if (profile.gender == SurvivorGender.HOMBRE) 1 else 0
        val femaleResBonus = if (profile.gender == SurvivorGender.MUJER) 2 else 0

        val pet = profile.effectiveActivePet()
        val maxHp = 105 + (role.baseVid + profile.statVid + maleVidBonus) * 18 + gearVid +
            (if (role == RoleId.BOMBERO) 40 else 0) +
            (if (role == RoleId.VIGILANTE) 20 else 0)
        val sniperFirearmBonus = if (role == RoleId.FRANCOTIRADOR && !wDef.isMelee) (weaponDmg * 0.25f).roundToInt() else 0
        val policeFirearmBonus = if (role == RoleId.POLICIA && !wDef.isMelee) 8 else 0
        val attack = weaponDmg + (role.baseAtq + profile.statAtq + maleAtqBonus) * 5 + gearAtq +
            (pet?.bonusAtq ?: 0) + sniperFirearmBonus + policeFirearmBonus
        val totalResPoints = role.baseDef + profile.statDef + femaleResBonus
        val baseDef = 4 + totalResPoints * 4 + gearRes + (pet?.bonusDef ?: 0)
        val defense = if (role == RoleId.VIGILANTE) (baseDef * 1.25f).roundToInt() else baseDef
        val crit = (8 + (role.basePre + profile.statPre) * 4 + gearPre +
            if (role == RoleId.FRANCOTIRADOR) 15 else 0).coerceIn(5, 85)
        // Fused Resistance: protects against physical damage, wounds, AND radiation!
        val radiationResistance = totalResPoints * 3 + gearRadiationRes + (pet?.bonusAntiStress ?: 0) +
            (if (role == RoleId.QUIMICO) 20 else 0)
        return ComputedStats(maxHp, attack, defense, crit, radiationResistance, 0)
    }

    fun awardXp(profile: PlayerProfileState, xpGain: Int): Pair<PlayerProfileState, Boolean> {
        val intelMult = (if (profile.gender == SurvivorGender.MUJER) 1.15f else 1.0f) +
            (if (profile.roleId == RoleId.RADIO) 0.15f else 0f)
        val effectiveGain = (xpGain * intelMult).roundToInt()
        var lvl = profile.level
        var xp = profile.xp + effectiveGain
        var pts = profile.statPoints
        var leveled = false
        while (true) {
            val req = 100 + (lvl - 1) * 60 + ((lvl - 1) * (lvl - 1)) * 3
            if (xp < req) break
            xp -= req
            lvl += 1
            pts += 2
            leveled = true
        }
        return profile.copy(level = lvl, xp = xp, statPoints = pts) to leveled
    }

    fun currentInvested(profile: PlayerProfileState, key: StatKey): Int = when (key) {
        StatKey.VID -> profile.statVid
        StatKey.ATQ -> profile.statAtq
        StatKey.DEF -> profile.statDef
        StatKey.PRE -> profile.statPre
        StatKey.VEL -> profile.statVel
        StatKey.SUE -> profile.statSue
    }

    fun spendStatPoint(profile: PlayerProfileState, key: StatKey): PlayerProfileState {
        val invested = currentInvested(profile, key)
        val cost = statUpgradeCost(invested)
        if (profile.statPoints < cost) return profile
        val base = profile.copy(statPoints = profile.statPoints - cost)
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
        val starter = role.starterWeaponId
        val hasStarter = profile.ownedWeapons.any { it.weaponId == starter }
        val weapons = if (hasStarter) profile.ownedWeapons else profile.ownedWeapons + OwnedWeapon(starter, ItemRarity.COMUN, 0, 1, 0)
        return profile.copy(
            roleId = role,
            ownedWeapons = weapons,
            equippedWeaponId = if (profile.ownedWeapons.size <= 1) starter else profile.equippedWeaponId
        )
    }

    /**
     * Adds a looted weapon. If the player already owns it, keeps the higher rarity
     * and increments duplicates so they can FUSE it to raise quality stars (1..5)!
     */
    fun addLootedWeapon(profile: PlayerProfileState, weaponId: String, rarity: ItemRarity): Pair<PlayerProfileState, String> {
        val def = GameCatalog.weaponById(weaponId)
        val existing = profile.ownedWeapons.firstOrNull { it.weaponId == weaponId }
        return if (existing != null) {
            val betterRarity = if (rarity.ordinal > existing.rarity.ordinal) rarity else existing.rarity
            val updated = existing.copy(rarity = betterRarity, duplicates = existing.duplicates + 1)
            profile.copy(
                ownedWeapons = profile.ownedWeapons.map { if (it.weaponId == weaponId) updated else it }
            ) to "Duplicado de ${def.name} (${rarity.label}) — listo para fusionar (+★)."
        } else {
            profile.copy(
                ownedWeapons = profile.ownedWeapons + OwnedWeapon(weaponId, rarity, 0, 1, 0)
            ) to "¡Nueva arma encontrada: ${def.name} (${rarity.label})!"
        }
    }

    fun equipWeapon(profile: PlayerProfileState, weaponId: String): Pair<PlayerProfileState, String> {
        val owned = profile.ownedWeapons.firstOrNull { it.weaponId == weaponId }
            ?: return profile to "No posees esa arma todavía. Sal a explorar."
        val def = GameCatalog.weaponById(weaponId)
        return if (def.isMelee) {
            profile.copy(equippedSecondaryWeaponId = owned.weaponId) to "Secundaria equipada: ${def.name}"
        } else {
            profile.copy(equippedWeaponId = owned.weaponId) to "Principal equipada: ${def.name}"
        }
    }

    fun upgradeWeapon(profile: PlayerProfileState, weaponId: String): Pair<PlayerProfileState, String> {
        val owned = profile.ownedWeapons.firstOrNull { it.weaponId == weaponId }
            ?: return profile to "No posees esa arma."
        if (owned.upgradeLevel >= MAX_ITEM_UPGRADE) return profile to "Ya está al máximo (+$MAX_ITEM_UPGRADE)."
        val cost = weaponUpgradeCost(owned)
        if (profile.personalScrap < cost) return profile to "Necesitas $cost chatarra."
        val updated = owned.copy(upgradeLevel = owned.upgradeLevel + 1)
        return profile.copy(
            personalScrap = profile.personalScrap - cost,
            ownedWeapons = profile.ownedWeapons.map { if (it.weaponId == weaponId) updated else it }
        ) to "¡${GameCatalog.weaponById(weaponId).name} mejorada a +${updated.upgradeLevel}!"
    }

    fun recycleWeapon(profile: PlayerProfileState, weaponId: String): Pair<PlayerProfileState, String> {
        val owned = profile.ownedWeapons.firstOrNull { it.weaponId == weaponId }
            ?: return profile to "No posees esa arma."
        if (profile.ownedWeapons.size <= 1) return profile to "No puedes reciclar tu única arma."
        if (weaponId == profile.equippedWeaponId || weaponId == profile.equippedSecondaryWeaponId) {
            return profile to "Desequipa el arma antes de reciclar."
        }
        var invested = 15
        for (lvl in 0 until owned.upgradeLevel) {
            invested += 22 + lvl * 18
        }
        val refund = (invested * 0.75f).roundToInt()
        val nextWeapons = profile.ownedWeapons.filter { it.weaponId != weaponId }
        val nextProf = profile.copy(
            personalScrap = profile.personalScrap + refund,
            ownedWeapons = nextWeapons
        )
        return nextProf to "¡Arma reciclada! Recuperaste $refund chatarra (75%)."
    }

    /**
     * Fuses a duplicate weapon into the owned copy to raise quality stars (★1..★5).
     */
    fun fuseDuplicateWeapon(profile: PlayerProfileState, weaponId: String): Pair<PlayerProfileState, String> {
        val owned = profile.ownedWeapons.firstOrNull { it.weaponId == weaponId }
            ?: return profile to "No posees esa arma."
        if (owned.duplicates <= 0) return profile to "Necesitas encontrar un duplicado en expediciones."
        if (owned.qualityStars >= 5) return profile to "Ya tiene calidad máxima (5★)."
        val updated = owned.copy(
            duplicates = owned.duplicates - 1,
            qualityStars = owned.qualityStars + 1
        )
        return profile.copy(
            ownedWeapons = profile.ownedWeapons.map { if (it.weaponId == weaponId) updated else it }
        ) to "¡Fusión completada! ${GameCatalog.weaponById(weaponId).name} sube a ${updated.qualityStars}★."
    }

    fun addLootedArmor(profile: PlayerProfileState, armorId: String, rarity: ItemRarity): Pair<PlayerProfileState, String> {
        val def = GameCatalog.armorById(armorId)
        val existing = profile.ownedArmors.firstOrNull { it.itemId == armorId }
        return if (existing != null) {
            val betterRarity = if (rarity.ordinal > existing.rarity.ordinal) rarity else existing.rarity
            val updated = existing.copy(rarity = betterRarity, duplicates = existing.duplicates + 1)
            profile.copy(
                ownedArmors = profile.ownedArmors.map { if (it.itemId == armorId) updated else it }
            ) to "Duplicado de ${def.name} (${rarity.label}) — listo para mejorar."
        } else {
            profile.copy(
                ownedArmors = profile.ownedArmors + OwnedArmor(armorId, def.slot, rarity, 0, 0)
            ) to "¡Equipo encontrado [${def.slot.label}]: ${def.name} (${rarity.label})!"
        }
    }

    fun equipArmor(profile: PlayerProfileState, armorId: String): Pair<PlayerProfileState, String> {
        val owned = profile.ownedArmors.firstOrNull { it.itemId == armorId }
            ?: return profile to "No posees esa pieza."
        val nextMap = profile.equippedArmorIds.toMutableMap().apply { put(owned.slot.name, owned.itemId) }
        return profile.copy(equippedArmorIds = nextMap) to "Equipado [${owned.slot.label}]: ${GameCatalog.armorById(armorId).name}"
    }

    fun upgradeArmor(profile: PlayerProfileState, armorId: String): Pair<PlayerProfileState, String> {
        val owned = profile.ownedArmors.firstOrNull { it.itemId == armorId }
            ?: return profile to "No posees esa pieza."
        if (owned.upgradeLevel >= MAX_ITEM_UPGRADE) return profile to "Ya está al máximo (+$MAX_ITEM_UPGRADE)."
        val cost = armorUpgradeCost(owned)
        if (profile.personalScrap < cost) return profile to "Necesitas $cost chatarra."
        val updated = owned.copy(
            upgradeLevel = owned.upgradeLevel + 1,
            duplicates = (owned.duplicates - if (owned.duplicates > 0) 1 else 0).coerceAtLeast(0)
        )
        return profile.copy(
            personalScrap = profile.personalScrap - cost,
            ownedArmors = profile.ownedArmors.map { if (it.itemId == armorId) updated else it }
        ) to "¡${GameCatalog.armorById(armorId).name} mejorado a +${updated.upgradeLevel}!"
    }

    fun recycleArmor(profile: PlayerProfileState, armorId: String): Pair<PlayerProfileState, String> {
        val owned = profile.ownedArmors.firstOrNull { it.itemId == armorId }
            ?: return profile to "No posees esa armadura."
        if (profile.equippedArmorIds.containsValue(armorId)) return profile to "Desequipa la armadura antes de reciclar."
        var invested = 12
        for (lvl in 0 until owned.upgradeLevel) {
            invested += 18 + lvl * 16
        }
        val refund = (invested * 0.75f).roundToInt()
        val nextArmors = profile.ownedArmors.filter { it.itemId != armorId }
        val nextProf = profile.copy(
            personalScrap = profile.personalScrap + refund,
            ownedArmors = nextArmors
        )
        return nextProf to "¡Pieza reciclada! Recuperaste $refund chatarra (75%)."
    }

    // --- Discoverable Pets (EVERYONE starts without a pet!) ---
    fun rollRarity(danger: Int, luckStat: Int, random: Random = Random.Default): ItemRarity {
        val roll = random.nextInt(100) + danger * 4 + luckStat
        return when {
            roll >= 118 -> ItemRarity.LEGENDARIA
            roll >= 98 -> ItemRarity.EPICA
            roll >= 76 -> ItemRarity.RARA
            roll >= 48 -> ItemRarity.POCO_COMUN
            else -> ItemRarity.COMUN
        }
    }

    fun rollPetOffer(night: Int, luckStat: Int, random: Random = Random.Default): PendingPetOffer {
        val species = PetSpecies.entries.random(random)
        val rarity = rollRarity((night / 4).coerceIn(1, 5), luckStat, random)
        val mult = rarity.powerMult
        return PendingPetOffer(
            id = "pet_${UUID.randomUUID().toString().take(6)}",
            species = species,
            rarity = rarity,
            suggestedName = species.defaultName,
            storyText = "Entre unos escombros escuchas un movimiento: es un ${species.speciesName} (${rarity.label}). " +
                "${species.abilityDesc} Si lo rechazas, no volverás a cruzarte otro hasta mucho más adelante.",
            bonusAtq = (species.baseAtq * mult).roundToInt(),
            bonusDef = (species.baseDef * mult).roundToInt(),
            bonusAntiStress = (species.baseAntiStress * mult).roundToInt(),
            bonusLoot = (species.baseLoot * mult).roundToInt()
        )
    }

    private fun syncPetFields(profile: PlayerProfileState, pets: List<OwnedPet>, activeId: String?): PlayerProfileState {
        val active = pets.firstOrNull { it.id == activeId } ?: pets.firstOrNull()
        return profile.copy(
            ownedPets = pets,
            activePetId = active?.id,
            ownedPet = active
        )
    }

    fun adoptPendingPet(profile: PlayerProfileState, customName: String): PlayerProfileState {
        val offer = profile.pendingPetOffer ?: return profile
        val newId = "pet_${UUID.randomUUID().toString().take(8)}"
        val pet = OwnedPet(
            id = newId,
            species = offer.species,
            customName = customName.ifBlank { offer.suggestedName }.take(16),
            rarity = offer.rarity,
            level = 1,
            bonusAtq = offer.bonusAtq,
            bonusDef = offer.bonusDef,
            bonusAntiStress = offer.bonusAntiStress,
            bonusLoot = offer.bonusLoot
        )
        val updatedList = profile.allPets() + pet
        return syncPetFields(profile.copy(pendingPetOffer = null), updatedList, newId)
    }

    fun selectActivePet(profile: PlayerProfileState, petId: String): Pair<PlayerProfileState, String> {
        val pets = profile.allPets()
        val chosen = pets.firstOrNull { it.id == petId } ?: return profile to "Mascota no encontrada."
        return syncPetFields(profile, pets, chosen.id) to "Mascota activa: ${chosen.customName} (${chosen.species.speciesName})"
    }

    fun canFusePet(profile: PlayerProfileState, petId: String): Boolean {
        val pets = profile.allPets()
        val target = pets.firstOrNull { it.id == petId } ?: return false
        return pets.any { it.id != target.id && it.species == target.species }
    }

    /**
     * Fusiona 2 mascotas de la misma especie: consume la repetida, sube la calidad/rareza
     * (Común → Poco Común → Rara → Épica → Legendaria) y suma +1 nivel con bonos mejorados.
     */
    fun fusePetsOfSameSpecies(profile: PlayerProfileState, targetPetId: String): Pair<PlayerProfileState, String> {
        val pets = profile.allPets()
        val target = pets.firstOrNull { it.id == targetPetId } ?: return profile to "Mascota no encontrada."
        val donor = pets.firstOrNull { it.id != target.id && it.species == target.species }
            ?: return profile to "Necesitas otra mascota ${target.species.speciesName} para fusionar."
        val nextRarityOrd = (maxOf(target.rarity.ordinal, donor.rarity.ordinal) + 1)
            .coerceAtMost(ItemRarity.entries.lastIndex)
        val nextRarity = ItemRarity.entries[nextRarityOrd]
        val nextLevel = (target.level + 1).coerceAtMost(10)
        val fused = target.copy(
            rarity = nextRarity,
            level = nextLevel,
            bonusAtq = maxOf(target.bonusAtq, donor.bonusAtq) + 3,
            bonusDef = maxOf(target.bonusDef, donor.bonusDef) + 3,
            bonusAntiStress = maxOf(target.bonusAntiStress, donor.bonusAntiStress) + 4,
            bonusLoot = maxOf(target.bonusLoot, donor.bonusLoot) + 3
        )
        val nextList = pets.filterNot { it.id == donor.id }.map { if (it.id == target.id) fused else it }
        val activeId = if (profile.activePetId == donor.id) fused.id else (profile.activePetId ?: fused.id)
        return syncPetFields(profile, nextList, activeId) to "¡Fusión! ${fused.customName} subió a ${nextRarity.label} Nv.${fused.level}."
    }

    fun rejectPendingPet(profile: PlayerProfileState, currentNight: Int): PlayerProfileState {
        return profile.copy(
            pendingPetOffer = null,
            nextPetOfferNight = currentNight + 3
        )
    }

    fun renamePet(profile: PlayerProfileState, name: String): PlayerProfileState {
        val active = profile.effectiveActivePet() ?: return profile
        val updated = active.copy(customName = name.take(16).ifBlank { active.species.defaultName })
        val nextList = profile.allPets().map { if (it.id == active.id) updated else it }
        return syncPetFields(profile, nextList, updated.id)
    }

    fun petFoodCostForNextLevel(pet: OwnedPet): Int = 1 + (pet.level / 2)

    fun upgradePetWithFood(profile: PlayerProfileState, availableFood: Int): Triple<PlayerProfileState, Int, String> {
        val pet = profile.effectiveActivePet() ?: return Triple(profile, 0, "Aún no tienes mascota.")
        if (pet.level >= 10) return Triple(profile, 0, "${pet.customName} ya está al nivel máximo (10).")
        val cost = petFoodCostForNextLevel(pet)
        if (availableFood < cost) return Triple(profile, 0, "Necesitas $cost Alimento de Mascota (explora Tienda de Mascotas).")
        val next = pet.copy(
            level = pet.level + 1,
            bonusAtq = pet.bonusAtq + 2,
            bonusDef = pet.bonusDef + 2,
            bonusAntiStress = pet.bonusAntiStress + 3,
            bonusLoot = pet.bonusLoot + 2
        )
        val nextList = profile.allPets().map { if (it.id == pet.id) next else it }
        return Triple(syncPetFields(profile, nextList, next.id), cost, "¡${next.customName} subió a nivel ${next.level} (-$cost Alimento)!")
    }

    fun upgradePet(profile: PlayerProfileState): Pair<PlayerProfileState, String> {
        val pet = profile.effectiveActivePet() ?: return profile to "Aún no tienes mascota."
        if (pet.level >= 10) return profile to "${pet.customName} ya está al nivel máximo (10)."
        val cost = pet.level * 28
        if (profile.personalScrap < cost) return profile to "Necesitas $cost chatarra."
        val next = pet.copy(
            level = pet.level + 1,
            bonusAtq = pet.bonusAtq + 2,
            bonusDef = pet.bonusDef + 2,
            bonusAntiStress = pet.bonusAntiStress + 2,
            bonusLoot = pet.bonusLoot + 2
        )
        val nextList = profile.allPets().map { if (it.id == pet.id) next else it }
        return syncPetFields(profile.copy(personalScrap = profile.personalScrap - cost), nextList, next.id) to "¡${next.customName} subió a nivel ${next.level}!"
    }
}
