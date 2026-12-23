package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
    EQUIPO("Armería (6)"),
    STATS("Ficha & Stats"),
    MASCOTA("Mascota"),
    ROLES("12 Clases")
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
    onAliasChange: (String) -> Unit,
    onGenderChange: (SurvivorGender) -> Unit,
    onSelectRole: (RoleId) -> Unit,
    onSpendStat: (StatKey) -> Unit,
    onEquipWeapon: (String) -> Unit,
    onUpgradeWeapon: (String) -> Unit,
    onFuseWeapon: (String) -> Unit,
    onEquipArmor: (String) -> Unit,
    onUpgradeArmor: (String) -> Unit,
    onAdoptPet: (String) -> Unit,
    onRejectPet: () -> Unit,
    onRenamePet: (String) -> Unit,
    onUpgradePet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prof = state.profile
    val computed = remember(prof) { ProfileProgression.computeStats(prof) }
    val activeRun = state.run?.takeIf { !it.runEnded }
    val roleColor = Color(prof.roleId.accentHex)
    val xpReq = prof.xpForNextLevel().coerceAtLeast(1)

    var tab by remember { mutableStateOf(EquipTab.EQUIPO) }
    var selectedSlot by remember { mutableStateOf<EquipSlot?>(null) }
    var petNameDraft by remember(prof.pendingPetOffer?.id, prof.ownedPet?.customName) {
        mutableStateOf(prof.pendingPetOffer?.suggestedName ?: prof.ownedPet?.customName.orEmpty())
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
                            "FICHA TÁCTICA · FM-86",
                            style = MaterialTheme.typography.titleMedium,
                            color = NixieAmber,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "EXPEDIENTE DE CAMPO // ${prof.alias.uppercase()}",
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
                            "${prof.personalScrap} CH",
                            color = NixieAmber,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelSmall,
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
                // 80s Military Classified Dossier Header + Glowing XP Bar
                Surface(
                    color = CrtSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .border(1.dp, roleColor.copy(alpha = 0.6f), RoundedCornerShape(14.dp)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .background(
                                Brush.horizontalGradient(
                                    0f to roleColor.copy(alpha = 0.14f),
                                    0.65f to CrtSurfaceElevated.copy(alpha = 0.3f),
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
                            // Role Military Emblem Box
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = roleColor.copy(alpha = 0.18f),
                                modifier = Modifier
                                    .size(52.dp)
                                    .border(2.dp, roleColor, RoundedCornerShape(10.dp))
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        prof.roleId.shortCode,
                                        color = roleColor,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        "NV.${prof.level}",
                                        color = ParchmentText,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        prof.alias.uppercase(),
                                        color = ParchmentText,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    DossierStampBadge(
                                        text = prof.gender.label.uppercase(),
                                        color = if (prof.gender == SurvivorGender.MUJER) NeonCoral else RadioCyan
                                    )
                                    if (activeRun != null) {
                                        DossierStampBadge(text = "FIJA", color = NixieAmber)
                                    }
                                }
                                Text(
                                    prof.roleId.displayName,
                                    color = roleColor,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                SegmentedGlowingBar(
                                    progress = (prof.xp.toFloat() / xpReq.toFloat()).coerceIn(0f, 1f),
                                    segments = 14,
                                    fillColor = PhosphorMint,
                                    height = 7.dp
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "XP ${prof.xp}/$xpReq",
                                        color = MutedAshText,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp
                                    )
                                    Text(
                                        if (prof.statPoints > 0) "+${prof.statPoints} PTS LIBRES" else "Récord N.${prof.bestNight}/50",
                                        color = if (prof.statPoints > 0) PhosphorMint else MutedAshText,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }

                        // Derived Tactical Combat Readouts
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            TacticalReadoutTile("HP", "${computed.maxHp}", PhosphorMint, Modifier.weight(1f))
                            TacticalReadoutTile("ATQ", "${computed.attack}", NeonCoral, Modifier.weight(1f))
                            TacticalReadoutTile("DEF", "${computed.defense}", RadioCyan, Modifier.weight(1f))
                            TacticalReadoutTile("CRIT", "${computed.critChance}%", NixieAmber, Modifier.weight(1f))
                            TacticalReadoutTile("RAD", "+${computed.radiationResistance}", RadioCyan, Modifier.weight(1f))
                            TacticalReadoutTile("SIG", "-${computed.noiseReduce}", RadOchre, Modifier.weight(1f))
                        }
                    }
                }

                // Clean Filter Tabs
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CrtSurface)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(EquipTab.entries) { t ->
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
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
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
                            // 3x2 Loadout Schematic
                            item {
                                CrtCard(borderColor = NixieAmber.copy(alpha = 0.7f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "ESQUEMA DE COMBATE (TOCA UNA RANURA)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NixieAmber,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            "MEJORA MÁX +${ProfileProgression.MAX_ITEM_UPGRADE}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = RadioCyan,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    val eqW = prof.ownedWeapons.firstOrNull { it.weaponId == prof.equippedWeaponId } ?: prof.ownedWeapons.firstOrNull()
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        SlotTile(
                                            icon = Icons.Default.GppGood,
                                            label = "Arma",
                                            value = eqW?.let {
                                                val plus = if (it.upgradeLevel > 0) "+${it.upgradeLevel}" else ""
                                                "${GameCatalog.weaponById(it.weaponId).name.take(8)}$plus ★${it.qualityStars}"
                                            } ?: "Vacío",
                                            color = Color(eqW?.rarity?.hex ?: 0xFF9AA6A3L),
                                            selected = selectedSlot == null,
                                            onClick = { selectedSlot = null },
                                            modifier = Modifier.weight(1f)
                                        )
                                        EquipSlot.entries.take(2).forEach { slot ->
                                            val id = prof.equippedArmorIds[slot.name]
                                            val owned = prof.ownedArmors.firstOrNull { it.itemId == id && it.slot == slot }
                                            SlotTile(
                                                icon = slotIcon(slot),
                                                label = slot.label,
                                                value = owned?.let {
                                                    val plus = if (it.upgradeLevel > 0) " +${it.upgradeLevel}" else ""
                                                    "${GameCatalog.armorById(it.itemId).name.take(8)}$plus"
                                                } ?: "Vacío",
                                                color = Color(owned?.rarity?.hex ?: 0xFF9AA6A3L),
                                                selected = selectedSlot == slot,
                                                onClick = { selectedSlot = slot },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        EquipSlot.entries.drop(2).forEach { slot ->
                                            val id = prof.equippedArmorIds[slot.name]
                                            val owned = prof.ownedArmors.firstOrNull { it.itemId == id && it.slot == slot }
                                            SlotTile(
                                                icon = slotIcon(slot),
                                                label = slot.label,
                                                value = owned?.let {
                                                    val plus = if (it.upgradeLevel > 0) " +${it.upgradeLevel}" else ""
                                                    "${GameCatalog.armorById(it.itemId).name.take(8)}$plus"
                                                } ?: "Vacío",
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
                                        "ARSENAL (${prof.ownedWeapons.size} ARMAS HALLADAS · FUSIÓN HASTA ★★★★★)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PhosphorMint,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                items(prof.ownedWeapons, key = { it.weaponId }) { ow ->
                                    val def = GameCatalog.weaponById(ow.weaponId)
                                    val rColor = Color(ow.rarity.hex)
                                    val equipped = ow.weaponId == prof.equippedWeaponId
                                    val upCost = ProfileProgression.weaponUpgradeCost(ow)
                                    CrtCard(borderColor = if (equipped) PhosphorMint else rColor.copy(alpha = 0.65f)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        "${def.name}${if (ow.upgradeLevel > 0) " +${ow.upgradeLevel}" else ""}",
                                                        color = rColor,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    DossierStampBadge(ow.rarity.label.uppercase(), rColor)
                                                }
                                                Text(
                                                    "${def.category} · Daño ${def.baseDamage} · Ruido ${def.noise} · ${"★".repeat(ow.qualityStars)} · Dup: ${ow.duplicates}",
                                                    color = MutedAshText,
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                                SegmentedGlowingBar(
                                                    progress = ow.upgradeLevel.toFloat() / ProfileProgression.MAX_ITEM_UPGRADE.toFloat(),
                                                    segments = ProfileProgression.MAX_ITEM_UPGRADE,
                                                    fillColor = rColor,
                                                    height = 5.dp
                                                )
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            Button(
                                                onClick = { onEquipWeapon(ow.weaponId) },
                                                enabled = !equipped,
                                                colors = ButtonDefaults.buttonColors(containerColor = PhosphorMint, contentColor = PureInk),
                                                modifier = Modifier.height(48.dp)
                                            ) {
                                                Text(if (equipped) "ACTIVA" else "USAR", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (ow.upgradeLevel < ProfileProgression.MAX_ITEM_UPGRADE) {
                                                OutlinedButton(
                                                    onClick = { onUpgradeWeapon(ow.weaponId) },
                                                    enabled = prof.personalScrap >= upCost,
                                                    border = BorderStroke(1.dp, NixieAmber),
                                                    modifier = Modifier.weight(1f).height(48.dp)
                                                ) {
                                                    Text("MEJORAR +${ow.upgradeLevel + 1} ($upCost CH)", color = NixieAmber, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
                                                }
                                            }
                                            if (ow.duplicates > 0 && ow.qualityStars < 5) {
                                                Button(
                                                    onClick = { onFuseWeapon(ow.weaponId) },
                                                    colors = ButtonDefaults.buttonColors(containerColor = RadOchre, contentColor = PureInk),
                                                    modifier = Modifier.weight(1f).height(48.dp).testTag("fuse_weapon_${ow.weaponId}")
                                                ) {
                                                    Text("FUSIONAR +★", fontWeight = FontWeight.Bold, maxLines = 1)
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
                                        "EQUIPO DE ${slot.label.uppercase()} (${itemsOwned.size} PIEZAS)",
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
                                    CrtCard(borderColor = if (equipped) PhosphorMint else rColor.copy(alpha = 0.65f)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(slotIcon(slot), contentDescription = slot.label, tint = rColor)
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        "${def.name}${if (oa.upgradeLevel > 0) " +${oa.upgradeLevel}" else ""}",
                                                        color = rColor,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    DossierStampBadge(oa.rarity.label.uppercase(), rColor)
                                                }
                                                Text(
                                                    "VID+${def.baseVid} DEF+${def.baseDef} ATQ+${def.baseAtq} CALM+${def.baseAntiStress} SIG+${def.baseNoiseReduce} · Dup:${oa.duplicates}",
                                                    color = MutedAshText,
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                                SegmentedGlowingBar(
                                                    progress = oa.upgradeLevel.toFloat() / ProfileProgression.MAX_ITEM_UPGRADE.toFloat(),
                                                    segments = ProfileProgression.MAX_ITEM_UPGRADE,
                                                    fillColor = rColor,
                                                    height = 5.dp
                                                )
                                            }
                                            Button(
                                                onClick = { onEquipArmor(oa.itemId) },
                                                enabled = !equipped,
                                                colors = ButtonDefaults.buttonColors(containerColor = PhosphorMint, contentColor = PureInk),
                                                modifier = Modifier.height(48.dp)
                                            ) {
                                                Text(if (equipped) "PUESTO" else "PONER", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        if (oa.upgradeLevel < ProfileProgression.MAX_ITEM_UPGRADE) {
                                            OutlinedButton(
                                                onClick = { onUpgradeArmor(oa.itemId) },
                                                enabled = prof.personalScrap >= cost,
                                                border = BorderStroke(1.dp, NixieAmber),
                                                modifier = Modifier.fillMaxWidth().height(48.dp)
                                            ) {
                                                Text(
                                                    if (cost == 0) "FUSIONAR DUPLICADO (+1)" else "MEJORAR +${oa.upgradeLevel + 1} ($cost CH)",
                                                    color = NixieAmber,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        EquipTab.STATS -> {
                            item {
                                CrtCard(borderColor = if (prof.statPoints > 0) PhosphorMint else RadioCyan.copy(alpha = 0.6f)) {
                                    Text(
                                        "DATOS DE IDENTIFICACIÓN PERSONAL",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RadioCyan,
                                        fontWeight = FontWeight.Bold
                                    )
                                    OutlinedTextField(
                                        value = prof.alias,
                                        onValueChange = onAliasChange,
                                        label = { Text("Nombre de superviviente") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        SurvivorGender.entries.forEach { g ->
                                            val sel = prof.gender == g
                                            val c = if (g == SurvivorGender.HOMBRE) RadioCyan else NeonCoral
                                            Surface(
                                                shape = RoundedCornerShape(9.dp),
                                                color = if (sel) c.copy(alpha = 0.2f) else CrtSurfaceElevated,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .clip(RoundedCornerShape(9.dp))
                                                    .border(if (sel) 2.dp else 1.dp, if (sel) c else CrtBorder, RoundedCornerShape(9.dp))
                                                    .clickable { onGenderChange(g) }
                                                    .testTag("equip_gender_${g.name.lowercase()}")
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        g.label.uppercase(),
                                                        color = if (sel) c else ParchmentText,
                                                        fontWeight = FontWeight.Bold,
                                                        style = MaterialTheme.typography.labelMedium
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Text(
                                        "HOJA DE SERVICIO · Nv.${prof.level} · ${prof.statPoints} puntos disponibles para asignar",
                                        color = PhosphorMint,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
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
                                val inv = when (key) {
                                    StatKey.VID -> prof.statVid
                                    StatKey.ATQ -> prof.statAtq
                                    StatKey.DEF -> prof.statDef
                                    StatKey.PRE -> prof.statPre
                                    StatKey.VEL -> prof.statVel
                                    StatKey.SUE -> prof.statSue
                                }
                                val total = baseVal + inv
                                val sColor = statColor(key)
                                CrtCard(borderColor = sColor.copy(alpha = 0.55f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    "${key.name} · ${key.label.uppercase()}",
                                                    color = sColor,
                                                    fontWeight = FontWeight.Bold,
                                                    style = MaterialTheme.typography.labelMedium
                                                )
                                                Text(
                                                    "$total ($baseVal +$inv)",
                                                    color = ParchmentText,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontWeight = FontWeight.Bold,
                                                    style = MaterialTheme.typography.labelMedium
                                                )
                                            }
                                            SegmentedGlowingBar(
                                                progress = (total.toFloat() / 20f).coerceIn(0f, 1f),
                                                segments = 16,
                                                fillColor = sColor,
                                                height = 8.dp
                                            )
                                            Text(key.desc, color = MutedAshText, style = MaterialTheme.typography.bodySmall)
                                        }
                                        Button(
                                            onClick = { onSpendStat(key) },
                                            enabled = prof.statPoints > 0,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = sColor,
                                                contentColor = PureInk,
                                                disabledContainerColor = CrtSurfaceHigh,
                                                disabledContentColor = DimSlateText
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Text("+1", fontWeight = FontWeight.Bold)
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
                                        Text("¡MASCOTA ENCONTRADA! (${offer.rarity.label.uppercase()})", color = rColor, fontWeight = FontWeight.Bold)
                                        Text("${offer.species.speciesName} — ${offer.storyText}", color = ParchmentText, style = MaterialTheme.typography.bodySmall)
                                        Text(
                                            "ATQ+${offer.bonusAtq} · DEF+${offer.bonusDef} · Anti-Estrés+${offer.bonusAntiStress} · Botín+${offer.bonusLoot}%",
                                            color = PhosphorMint,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        OutlinedTextField(
                                            value = petNameDraft,
                                            onValueChange = { petNameDraft = it.take(16) },
                                            label = { Text("Nombre personalizado") },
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

                            val pet = prof.ownedPet
                            item {
                                if (pet == null) {
                                    CrtCard {
                                        Icon(Icons.Default.Pets, contentDescription = null, tint = MutedAshText, modifier = Modifier.size(32.dp))
                                        Text("SIN MASCOTA TODAVÍA", color = NixieAmber, fontWeight = FontWeight.Bold)
                                        Text(
                                            "Todos empiezan sin mascota. Sal a explorar (sobre todo Barrio Residencial o Bomberos) para encontrarte una con suerte aleatoria.",
                                            color = MutedAshText,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        if (prof.nextPetOfferNight > 1) {
                                            Text("Próxima aparición posible desde la Noche ${prof.nextPetOfferNight}.", color = PhosphorMint, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                } else {
                                    val rColor = Color(pet.rarity.hex)
                                    val upCost = pet.level * 20
                                    CrtCard(borderColor = rColor) {
                                        Text("${pet.customName} · ${pet.species.speciesName} (${pet.rarity.label}) · Nv.${pet.level}/10", color = rColor, fontWeight = FontWeight.Bold)
                                        SegmentedGlowingBar(
                                            progress = pet.level / 10f,
                                            segments = 10,
                                            fillColor = rColor,
                                            height = 7.dp
                                        )
                                        Text(pet.species.abilityDesc, color = ParchmentText, style = MaterialTheme.typography.bodySmall)
                                        Text(
                                            "ATQ+${pet.bonusAtq} · DEF+${pet.bonusDef} · Anti-Estrés+${pet.bonusAntiStress} · Botín+${pet.bonusLoot}%",
                                            color = PhosphorMint,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        OutlinedTextField(
                                            value = petNameDraft,
                                            onValueChange = {
                                                petNameDraft = it.take(16)
                                                onRenamePet(petNameDraft)
                                            },
                                            label = { Text("Cambiar nombre") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        if (pet.level < 10) {
                                            Button(
                                                onClick = onUpgradePet,
                                                enabled = prof.personalScrap >= upCost,
                                                colors = ButtonDefaults.buttonColors(containerColor = NixieAmber, contentColor = PureInk),
                                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("upgrade_pet_button")
                                            ) {
                                                Text("ENTRENAR / MEJORAR ($upCost CH)", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        EquipTab.ROLES -> {
                            if (activeRun != null) {
                                item {
                                    CrtCard(borderColor = NeonCoral) {
                                        Text(
                                            "CLASE BLOQUEADA EN ESTA CAMPAÑA",
                                            color = NeonCoral,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            "Estableciste ${activeRun.lockedRoleId.displayName} al iniciar '${activeRun.roomName}'. Para usar otra clase, crea una nueva ranura de campaña en la portada.",
                                            color = ParchmentText,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                            items(RoleId.entries, key = { it.name }) { role ->
                                val selected = prof.roleId == role
                                val lockedOther = activeRun != null && activeRun.lockedRoleId != role
                                val color = Color(role.accentHex)
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) CrtSurfaceElevated else CrtSurface.copy(alpha = if (lockedOther) 0.55f else 1f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(if (selected) 2.dp else 1.dp, if (selected) color else CrtBorder, RoundedCornerShape(12.dp))
                                        .clickable { onSelectRole(role) }
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text("${role.displayName} [${role.shortCode}]", color = color, fontWeight = FontWeight.Bold)
                                            when {
                                                selected && activeRun != null -> Icon(Icons.Default.Lock, contentDescription = "Clase bloqueada en campaña", tint = color, modifier = Modifier.size(18.dp))
                                                selected -> Icon(Icons.Default.CheckCircle, contentDescription = "Activo", tint = color, modifier = Modifier.size(18.dp))
                                                lockedOther -> Icon(Icons.Default.Lock, contentDescription = "Bloqueado", tint = DimSlateText, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                        Text(
                                            "Base: VID ${role.baseVid} · ATQ ${role.baseAtq} · DEF ${role.baseDef} · PRE ${role.basePre} · VEL ${role.baseVel} · SUE ${role.baseSue}",
                                            color = RadioCyan,
                                            fontFamily = FontFamily.Monospace,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                        Text("Activa: ${role.activeSkillName} — ${role.activeSkillDesc}", color = PhosphorMint, style = MaterialTheme.typography.bodySmall)
                                        Text("Pasiva: ${role.passiveDesc}", color = MutedAshText, style = MaterialTheme.typography.bodySmall)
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
private fun DossierStampBadge(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(5.dp),
        color = color.copy(alpha = 0.16f),
        modifier = Modifier.border(1.dp, color.copy(alpha = 0.7f), RoundedCornerShape(5.dp))
    ) {
        Text(
            text = text,
            color = color,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun TacticalReadoutTile(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = CrtVoid,
        modifier = modifier.border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, color = MutedAshText, fontFamily = FontFamily.Monospace, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(value, color = color, fontFamily = FontFamily.Monospace, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
private fun SegmentedGlowingBar(
    progress: Float,
    segments: Int,
    fillColor: Color,
    height: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    val activeSegments = (progress.coerceIn(0f, 1f) * segments).toInt().let {
        if (progress > 0f && it == 0) 1 else it
    }
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        for (i in 0 until segments) {
            val lit = i < activeSegments
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(height)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (lit) fillColor else CrtVoid)
                    .border(
                        width = 0.5.dp,
                        color = if (lit) fillColor.copy(alpha = 0.9f) else CrtBorder,
                        shape = RoundedCornerShape(2.dp)
                    )
            )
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
        color = if (selected) color.copy(alpha = 0.16f) else CrtVoid,
        modifier = modifier
            .height(66.dp)
            .clip(RoundedCornerShape(10.dp))
            .border(if (selected) 2.dp else 1.dp, if (selected) color else CrtBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(18.dp))
            Text(label, color = MutedAshText, style = MaterialTheme.typography.labelSmall, maxLines = 1)
            Text(value, color = ParchmentText, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
