package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.components.CrtCard
import com.example.ui.theme.*
import com.example.vm.GameUiState

private enum class EquipTab(val label: String) {
    EQUIPO("Armería"),
    STATS("Ficha & Stats"),
    MASCOTA("Mascota")
}

private fun slotIcon(slot: EquipSlot): ImageVector = when (slot) {
    EquipSlot.CABEZA -> Icons.Default.HealthAndSafety
    EquipSlot.TORSO -> Icons.Default.Checkroom
    EquipSlot.PANTALON -> Icons.Default.AccessibilityNew
    EquipSlot.CALZADO -> Icons.Default.DirectionsRun
    EquipSlot.GUANTES -> Icons.Default.PanTool
}

private fun statColor(key: StatKey): Color = when (key) {
    StatKey.VID -> PhosphorMint
    StatKey.ATQ -> NeonCoral
    StatKey.DEF -> RadioCyan
    StatKey.PRE -> NixieAmber
    StatKey.VEL -> RadOchre
    StatKey.SUE -> VhsViolet
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EquipmentScreen(
    state: GameUiState,
    onBack: () -> Unit,
    onSpendStat: (StatKey) -> Unit,
    onEquipWeapon: (String) -> Unit,
    onUpgradeWeapon: (String) -> Unit,
    onRecycleWeapon: (String) -> Unit,
    onFuseWeapon: (String) -> Unit,
    onEquipArmor: (String) -> Unit,
    onUpgradeArmor: (String) -> Unit,
    onRecycleArmor: (String) -> Unit,
    onAdoptPet: (String) -> Unit,
    onRejectPet: () -> Unit,
    onUpgradePet: () -> Unit,
    onSelectActivePet: (String) -> Unit = {},
    onFusePet: (String) -> Unit = {},
    initialTab: Int = 0,
    modifier: Modifier = Modifier
) {
    val prof = state.profile
    val computed = remember(prof) { ProfileProgression.computeStats(prof) }
    val roleColor = Color(prof.roleId.accentHex)
    val xpReq = prof.xpForNextLevel().coerceAtLeast(1)
    val unifiedScrap = state.run?.sharedScrap ?: prof.personalScrap
    val availablePetFood = state.run?.petFood ?: 0

    var tab by remember(initialTab) { mutableStateOf(EquipTab.entries.getOrElse(initialTab) { EquipTab.EQUIPO }) }
    var selectedSlot by remember { mutableStateOf<EquipSlot?>(null) }
    var petNameDraft by remember(prof.pendingPetOffer?.id) {
        mutableStateOf(prof.pendingPetOffer?.suggestedName.orEmpty())
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = CrtVoid,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CrtSurface),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("equip_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = ParchmentText)
                    }
                },
                title = {
                    Column {
                        Text(
                            "FICHA Y ARMERÍA",
                            style = MaterialTheme.typography.titleMedium,
                            color = NixieAmber,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "${prof.alias} · ${prof.roleId.displayName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = RadioCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = NixieAmberContainer,
                        modifier = Modifier
                            .padding(end = 10.dp)
                            .border(1.dp, NixieAmber.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                    ) {
                        Text(
                            "$unifiedScrap CH",
                            color = NixieAmber,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
            ) {
                // Read-only Profile Header Card
                Surface(
                    color = CrtSurface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .border(1.dp, roleColor.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .background(
                                Brush.horizontalGradient(
                                    0f to roleColor.copy(alpha = 0.14f),
                                    0.7f to CrtSurfaceElevated.copy(alpha = 0.25f),
                                    1f to Color.Transparent
                                )
                            )
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = roleColor.copy(alpha = 0.18f),
                                modifier = Modifier
                                    .size(50.dp)
                                    .border(2.dp, roleColor, RoundedCornerShape(10.dp))
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        "NV.${prof.level}",
                                        color = roleColor,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        prof.alias,
                                        color = ParchmentText,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    HorizontalBadgePill(
                                        text = prof.gender.label.uppercase(),
                                        color = if (prof.gender == SurvivorGender.MUJER) NeonCoral else RadioCyan
                                    )
                                }
                                Text(
                                    prof.roleId.displayName,
                                    color = roleColor,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                LinearProgressIndicator(
                                    progress = { (prof.xp.toFloat() / xpReq.toFloat()).coerceIn(0f, 1f) },
                                    color = PhosphorMint,
                                    trackColor = CrtVoid,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("XP ${prof.xp}/$xpReq", color = MutedAshText, fontSize = 10.sp)
                                    Text(
                                        if (prof.statPoints > 0) "${prof.statPoints} pts libres" else "Récord N.${prof.bestNight}/50",
                                        color = if (prof.statPoints > 0) PhosphorMint else MutedAshText,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ReadoutTile("HP", "${computed.maxHp}", PhosphorMint, Modifier.weight(1f))
                            ReadoutTile("ATQ", "${computed.attack}", NeonCoral, Modifier.weight(1f))
                            ReadoutTile("RES", "${computed.defense}", RadioCyan, Modifier.weight(1f))
                            ReadoutTile("CRIT", "${computed.critChance}%", NixieAmber, Modifier.weight(1f))
                        }
                    }
                }

                // 3 Clean Tabs (no 12 Clases tab)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CrtSurface)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EquipTab.entries.forEach { t ->
                        val active = tab == t
                        val badge = when {
                            t == EquipTab.MASCOTA && prof.pendingPetOffer != null -> " •"
                            t == EquipTab.STATS && prof.statPoints > 0 -> " (${prof.statPoints})"
                            else -> ""
                        }
                        FilterChip(
                            selected = active,
                            onClick = { tab = t },
                            label = {
                                Text(
                                    "${t.label}$badge",
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NixieAmberContainer,
                                selectedLabelColor = NixieAmber,
                                containerColor = CrtSurfaceElevated,
                                labelColor = MutedAshText
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = active,
                                borderColor = CrtBorder,
                                selectedBorderColor = NixieAmber
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("equip_tab_${t.name.lowercase()}")
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    contentPadding = PaddingValues(vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (tab) {
                        EquipTab.EQUIPO -> {
                            item {
                                val eqPrimary = prof.ownedWeapons.firstOrNull { it.weaponId == prof.equippedWeaponId }
                                val eqSecondary = prof.ownedWeapons.firstOrNull { it.weaponId == prof.equippedSecondaryWeaponId }
                                CrtCard(borderColor = NixieAmber.copy(alpha = 0.7f)) {
                                    Text(
                                        "ARMAS EQUIPADAS (COMBATE DUAL)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NixieAmber,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        SlotTile(
                                            icon = Icons.Default.GpsFixed,
                                            label = "Principal",
                                            value = eqPrimary?.let { GameCatalog.weaponById(it.weaponId).name } ?: "Sin arma",
                                            color = Color(eqPrimary?.rarity?.hex ?: 0xFF9AA6A3L),
                                            selected = selectedSlot == null,
                                            onClick = { selectedSlot = null },
                                            modifier = Modifier.weight(1f)
                                        )
                                        SlotTile(
                                            icon = Icons.Default.Hardware,
                                            label = "Secundaria",
                                            value = eqSecondary?.let { GameCatalog.weaponById(it.weaponId).name } ?: "Sin arma",
                                            color = Color(eqSecondary?.rarity?.hex ?: 0xFF9AA6A3L),
                                            selected = selectedSlot == null,
                                            onClick = { selectedSlot = null },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    HorizontalDivider(color = CrtBorder)
                                    Text(
                                        "VESTIMENTA (TOCA UNA RANURA)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RadioCyan,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        EquipSlot.entries.take(3).forEach { slot ->
                                            val owned = prof.ownedArmors.firstOrNull { it.itemId == prof.equippedArmorIds[slot.name] && it.slot == slot }
                                            SlotTile(
                                                icon = slotIcon(slot),
                                                label = slot.label,
                                                value = owned?.let { GameCatalog.armorById(it.itemId).name } ?: "Vacío",
                                                color = Color(owned?.rarity?.hex ?: 0xFF9AA6A3L),
                                                selected = selectedSlot == slot,
                                                onClick = { selectedSlot = slot },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        EquipSlot.entries.drop(3).forEach { slot ->
                                            val owned = prof.ownedArmors.firstOrNull { it.itemId == prof.equippedArmorIds[slot.name] && it.slot == slot }
                                            SlotTile(
                                                icon = slotIcon(slot),
                                                label = slot.label,
                                                value = owned?.let { GameCatalog.armorById(it.itemId).name } ?: "Vacío",
                                                color = Color(owned?.rarity?.hex ?: 0xFF9AA6A3L),
                                                selected = selectedSlot == slot,
                                                onClick = { selectedSlot = slot },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }

                            if (selectedSlot == null) {
                                item {
                                    Text(
                                        "ARSENAL (${prof.ownedWeapons.size} armas · recicla al 75% CH)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PhosphorMint,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                items(prof.ownedWeapons, key = { it.weaponId }) { ow ->
                                    val def = GameCatalog.weaponById(ow.weaponId)
                                    val rColor = Color(ow.rarity.hex)
                                    val isPrimary = ow.weaponId == prof.equippedWeaponId
                                    val isSecondary = ow.weaponId == prof.equippedSecondaryWeaponId
                                    val equipped = isPrimary || isSecondary
                                    val upCost = ProfileProgression.weaponUpgradeCost(ow)
                                    CrtCard(borderColor = if (equipped) PhosphorMint else rColor.copy(alpha = 0.6f)) {
                                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    "${def.name}${if (ow.upgradeLevel > 0) " +${ow.upgradeLevel}" else ""}",
                                                    color = rColor,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                HorizontalBadgePill(ow.rarity.label.uppercase(), rColor)
                                            }
                                            Text(
                                                "${if (def.isMelee) "Secundaria (Cuerpo a Cuerpo)" else "Principal (Fuego)"} · Daño ${def.baseDamage} · ${"★".repeat(ow.qualityStars)} · Dup: ${ow.duplicates}",
                                                color = MutedAshText,
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Button(
                                                    onClick = { onEquipWeapon(ow.weaponId) },
                                                    enabled = !equipped,
                                                    colors = ButtonDefaults.buttonColors(containerColor = PhosphorMint, contentColor = PureInk),
                                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                                ) {
                                                    Text(
                                                        when {
                                                            isPrimary -> "PRINCIPAL"
                                                            isSecondary -> "SECUNDARIA"
                                                            else -> "EQUIPAR"
                                                        },
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 11.sp,
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
                                                if (ow.upgradeLevel < ProfileProgression.MAX_ITEM_UPGRADE) {
                                                    OutlinedButton(
                                                        onClick = { onUpgradeWeapon(ow.weaponId) },
                                                        enabled = unifiedScrap >= upCost,
                                                        border = BorderStroke(1.dp, if (unifiedScrap >= upCost) NixieAmber else CrtBorder),
                                                        contentPadding = PaddingValues(horizontal = 8.dp),
                                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                                    ) {
                                                        Text("+$upCost CH", color = if (unifiedScrap >= upCost) NixieAmber else DimSlateText, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1, softWrap = false)
                                                    }
                                                }
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                if (ow.duplicates > 0 && ow.qualityStars < 5) {
                                                    Button(
                                                        onClick = { onFuseWeapon(ow.weaponId) },
                                                        colors = ButtonDefaults.buttonColors(containerColor = RadOchre, contentColor = PureInk),
                                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("fuse_weapon_${ow.weaponId}")
                                                    ) {
                                                        Text("FUSIONAR +★", fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1, softWrap = false)
                                                    }
                                                }
                                                if (!equipped && prof.ownedWeapons.size > 1) {
                                                    OutlinedButton(
                                                        onClick = { onRecycleWeapon(ow.weaponId) },
                                                        border = BorderStroke(1.dp, NeonCoral.copy(alpha = 0.7f)),
                                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("recycle_weapon_${ow.weaponId}")
                                                    ) {
                                                        Text("Reciclar (75%)", color = NeonCoral, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1, softWrap = false)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                val slot = selectedSlot!!
                                val itemsOwned = prof.ownedArmors.filter { it.slot == slot }
                                item {
                                    Text(
                                        "${slot.label.uppercase()} (${itemsOwned.size} piezas)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PhosphorMint,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                items(itemsOwned, key = { it.itemId }) { oa ->
                                    val def = GameCatalog.armorById(oa.itemId)
                                    val rColor = Color(oa.rarity.hex)
                                    val equipped = prof.equippedArmorIds[slot.name] == oa.itemId
                                    val cost = ProfileProgression.armorUpgradeCost(oa)
                                    CrtCard(borderColor = if (equipped) PhosphorMint else rColor.copy(alpha = 0.6f)) {
                                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(slotIcon(slot), contentDescription = slot.label, tint = rColor, modifier = Modifier.size(20.dp))
                                                Text(
                                                    "${def.name}${if (oa.upgradeLevel > 0) " +${oa.upgradeLevel}" else ""}",
                                                    color = rColor,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                HorizontalBadgePill(oa.rarity.label.uppercase(), rColor)
                                            }
                                            Text(
                                                "VID+${def.baseVid} · RES+${def.baseDef + def.baseAntiStress} · ATQ+${def.baseAtq} · Dup:${oa.duplicates}",
                                                color = MutedAshText,
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Button(
                                                    onClick = { onEquipArmor(oa.itemId) },
                                                    enabled = !equipped,
                                                    colors = ButtonDefaults.buttonColors(containerColor = PhosphorMint, contentColor = PureInk),
                                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                                ) {
                                                    Text(if (equipped) "PUESTO" else "PONER", fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1, softWrap = false)
                                                }
                                                if (oa.upgradeLevel < ProfileProgression.MAX_ITEM_UPGRADE) {
                                                    OutlinedButton(
                                                        onClick = { onUpgradeArmor(oa.itemId) },
                                                        enabled = unifiedScrap >= cost,
                                                        border = BorderStroke(1.dp, if (unifiedScrap >= cost) NixieAmber else CrtBorder),
                                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                                    ) {
                                                        Text(
                                                            if (cost == 0) "FUSIONAR" else "+1 ($cost CH)",
                                                            color = if (unifiedScrap >= cost) NixieAmber else DimSlateText,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 11.sp,
                                                            maxLines = 1,
                                                            softWrap = false
                                                        )
                                                    }
                                                }
                                                if (!equipped) {
                                                    OutlinedButton(
                                                        onClick = { onRecycleArmor(oa.itemId) },
                                                        border = BorderStroke(1.dp, NeonCoral.copy(alpha = 0.7f)),
                                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("recycle_armor_${oa.itemId}")
                                                    ) {
                                                        Text("Reciclar", color = NeonCoral, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1, softWrap = false)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        EquipTab.STATS -> {
                            item {
                                val nextStartAmmo = 16 + (if (prof.roleId == RoleId.POLICIA) 4 else 0) + (prof.level / 2)
                                CrtCard(borderColor = NixieAmber.copy(alpha = 0.7f)) {
                                    Text(
                                        "NIVEL DE PERSONAJE · Nv.${prof.level} → Nv.${prof.level + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NixieAmber,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "Cada subida de nivel otorga +2 puntos de atributo libres y refuerza tu munición inicial ($nextStartAmmo Munición).",
                                        color = ParchmentText,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        "XP actual: ${prof.xp}/$xpReq · Faltan ${(xpReq - prof.xp).coerceAtLeast(0)} XP para Nv.${prof.level + 1}",
                                        color = PhosphorMint,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            item {
                                CrtCard(borderColor = if (prof.statPoints > 0) PhosphorMint else RadioCyan.copy(alpha = 0.6f)) {
                                    Text(
                                        "BONIFICACIONES DE PERFIL (${prof.gender.label.uppercase()})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RadioCyan,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(prof.gender.bonusDesc, color = ParchmentText, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        "Puntos libres: ${prof.statPoints} · El costo sube cada 3 mejoras en una misma estadística.",
                                        color = if (prof.statPoints > 0) PhosphorMint else MutedAshText,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }

                            items(StatKey.entries, key = { it.name }) { key ->
                                val baseVal = when (key) {
                                    StatKey.VID -> prof.roleId.baseVid
                                    StatKey.ATQ -> prof.roleId.baseAtq
                                    StatKey.DEF -> prof.roleId.baseDef
                                    StatKey.PRE -> prof.roleId.basePre
                                    StatKey.VEL -> prof.roleId.baseVel
                                    StatKey.SUE -> prof.roleId.baseSue
                                }
                                val inv = ProfileProgression.currentInvested(prof, key)
                                val cost = ProfileProgression.statUpgradeCost(inv)
                                val detail = ProfileProgression.statLevelDetail(prof, key)
                                val total = detail.currentLevel
                                val sColor = statColor(key)
                                CrtCard(borderColor = sColor.copy(alpha = 0.55f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    "${key.label} Nv.$total",
                                                    color = sColor,
                                                    fontWeight = FontWeight.Bold,
                                                    style = MaterialTheme.typography.titleSmall
                                                )
                                                Text(
                                                    "base $baseVal +$inv",
                                                    color = ParchmentText,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontWeight = FontWeight.Bold,
                                                    style = MaterialTheme.typography.labelMedium
                                                )
                                            }
                                            Text(key.desc, color = MutedAshText, style = MaterialTheme.typography.bodySmall)
                                            Text(
                                                detail.currentBonusLabel,
                                                color = sColor,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                detail.nextLevelBonusLabel,
                                                color = PhosphorMint,
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                        Button(
                                            onClick = { onSpendStat(key) },
                                            enabled = prof.statPoints >= cost,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = sColor,
                                                contentColor = PureInk,
                                                disabledContainerColor = CrtSurfaceHigh,
                                                disabledContentColor = DimSlateText
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp),
                                            modifier = Modifier.heightIn(min = 48.dp).testTag("spend_stat_${key.name.lowercase()}")
                                        ) {
                                            Text("+1 ($cost pts)", fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1, softWrap = false)
                                        }
                                    }
                                }
                            }
                        }

                        EquipTab.MASCOTA -> {
                            prof.pendingPetOffer?.let { offer ->
                                item {
                                    val rColor = Color(offer.rarity.hex)
                                    CrtCard(borderColor = rColor, backgroundColor = CrtSurfaceElevated) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("¡MASCOTA ENCONTRADA!", color = rColor, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                            HorizontalBadgePill(offer.rarity.label.uppercase(), rColor)
                                        }
                                        Text("${offer.species.speciesName} — ${offer.species.abilityDesc}", color = ParchmentText, style = MaterialTheme.typography.bodySmall)
                                        Text(
                                            "ATQ+${offer.bonusAtq} · RES+${offer.bonusDef + offer.bonusAntiStress} · Botín+${offer.bonusLoot}%",
                                            color = PhosphorMint,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        OutlinedTextField(
                                            value = petNameDraft,
                                            onValueChange = { petNameDraft = it.take(16) },
                                            label = { Text("Nombre al adoptar") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { onAdoptPet(petNameDraft) },
                                                colors = ButtonDefaults.buttonColors(containerColor = PhosphorMint, contentColor = PureInk),
                                                modifier = Modifier.weight(1f).height(48.dp).testTag("adopt_pet_button")
                                            ) {
                                                Text("ADOPTAR", fontWeight = FontWeight.Bold)
                                            }
                                            OutlinedButton(
                                                onClick = onRejectPet,
                                                border = BorderStroke(1.dp, NeonCoral),
                                                modifier = Modifier.weight(1f).height(48.dp).testTag("reject_pet_button")
                                            ) {
                                                Text("DEJAR IR", color = NeonCoral, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }

                            val activePet = prof.effectiveActivePet()
                            val allPets = prof.allPets()
                            item {
                                if (activePet == null) {
                                    CrtCard {
                                        Icon(Icons.Default.Pets, contentDescription = null, tint = MutedAshText, modifier = Modifier.size(32.dp))
                                        Text("SIN MASCOTA", color = NixieAmber, fontWeight = FontWeight.Bold)
                                        Text(
                                            "Explora Tienda de Mascotas o Barrio Residencial para rescatar mascotas, coleccionarlas y fusionar duplicadas.",
                                            color = MutedAshText,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                } else {
                                    val rColor = Color(activePet.rarity.hex)
                                    val foodCost = ProfileProgression.petFoodCostForNextLevel(activePet)
                                    val canTrain = activePet.level < 10 && availablePetFood >= foodCost
                                    val canFuseActive = ProfileProgression.canFusePet(prof, activePet.id)
                                    CrtCard(borderColor = rColor) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("${activePet.customName} (ACTIVA)", color = rColor, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                                Text("${activePet.species.speciesName} · Nivel ${activePet.level}/10", color = ParchmentText, style = MaterialTheme.typography.bodySmall)
                                            }
                                            HorizontalBadgePill(activePet.rarity.label.uppercase(), rColor)
                                        }
                                        Text(activePet.species.abilityDesc, color = MutedAshText, style = MaterialTheme.typography.bodySmall)
                                        Text(
                                            "ATQ+${activePet.bonusAtq} · RES+${activePet.bonusDef} · RadRes+${activePet.bonusAntiStress}Sv · Botín+${activePet.bonusLoot}%",
                                            color = PhosphorMint,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        HorizontalDivider(color = CrtBorder)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Default.Pets, contentDescription = "Alimento de Mascota", tint = VhsViolet, modifier = Modifier.size(20.dp))
                                            Text(
                                                "Alimento disponible: $availablePetFood",
                                                color = VhsViolet,
                                                fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                        Button(
                                            onClick = onUpgradePet,
                                            enabled = canTrain,
                                            colors = ButtonDefaults.buttonColors(containerColor = NixieAmber, contentColor = PureInk),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("upgrade_pet_button")
                                        ) {
                                            Text(
                                                if (activePet.level >= 10) "NIVEL MÁXIMO (10)"
                                                else "ENTRENAR (-$foodCost Alimento de Mascota)",
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                        if (canFuseActive) {
                                            Button(
                                                onClick = { onFusePet(activePet.id) },
                                                colors = ButtonDefaults.buttonColors(containerColor = RadOchre, contentColor = PureInk),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("fuse_active_pet_button")
                                            ) {
                                                Text("FUSIONAR DUPLICADA (+Rareza +Nv.1)", fontWeight = FontWeight.Bold, maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            }

                            if (allPets.size > 1) {
                                item {
                                    Text(
                                        "COLECCIÓN DE MASCOTAS (${allPets.size})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RadioCyan,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                items(allPets, key = { it.id }) { p ->
                                    val isAct = p.id == activePet?.id
                                    val pColor = Color(p.rarity.hex)
                                    val canFuse = ProfileProgression.canFusePet(prof, p.id)
                                    CrtCard(borderColor = if (isAct) PhosphorMint else pColor.copy(alpha = 0.55f)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(p.customName, color = pColor, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    "${p.species.speciesName} · Nv.${p.level}/10 · ATQ+${p.bonusAtq} RES+${p.bonusDef}",
                                                    color = MutedAshText,
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                            HorizontalBadgePill(p.rarity.label.uppercase(), pColor)
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { onSelectActivePet(p.id) },
                                                enabled = !isAct,
                                                colors = ButtonDefaults.buttonColors(containerColor = PhosphorMint, contentColor = PureInk),
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("select_pet_${p.id}")
                                            ) {
                                                Text(if (isAct) "ACTIVA" else "ACTIVAR", fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
                                            }
                                            if (canFuse) {
                                                Button(
                                                    onClick = { onFusePet(p.id) },
                                                    colors = ButtonDefaults.buttonColors(containerColor = RadOchre, contentColor = PureInk),
                                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("fuse_pet_${p.id}")
                                                ) {
                                                    Text("FUSIONAR", fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HorizontalBadgePill(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.18f),
        modifier = Modifier.border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun ReadoutTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = CrtVoid,
        modifier = modifier.border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(9.dp))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, color = MutedAshText, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            Text(value, color = color, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, softWrap = false)
        }
    }
}

@Composable
private fun SlotTile(
    icon: ImageVector,
    label: String,
    value: String,
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) color.copy(alpha = 0.18f) else CrtSurfaceElevated,
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(10.dp))
            .border(if (selected) 2.dp else 1.dp, if (selected) color else CrtBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(14.dp))
                Text(label, color = MutedAshText, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }
            Text(value, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
