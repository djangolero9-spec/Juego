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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.CrtCard
import com.example.ui.theme.*
import com.example.vm.GameUiState

private enum class EquipTab(val label: String) {
    EQUIPO("Equipo (6)"),
    MASCOTA("Mascota"),
    STATS("Stats"),
    ROLES("Roles")
}

private fun slotIcon(slot: EquipSlot): ImageVector = when (slot) {
    EquipSlot.CABEZA -> Icons.Default.HealthAndSafety
    EquipSlot.TORSO -> Icons.Default.Checkroom
    EquipSlot.PANTALON -> Icons.Default.AccessibilityNew
    EquipSlot.CALZADO -> Icons.Default.DirectionsRun
    EquipSlot.GUANTES -> Icons.Default.PanTool
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EquipmentScreen(
    state: GameUiState,
    onBack: () -> Unit,
    onAliasChange: (String) -> Unit,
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
                        Text("EQUIPAMIENTO Y PERFIL", style = MaterialTheme.typography.titleMedium, color = NixieAmber, fontWeight = FontWeight.Bold)
                        Text(
                            "Nv.${prof.level} · ${prof.personalScrap} chatarra · ${prof.statPoints} pts",
                            style = MaterialTheme.typography.labelSmall,
                            color = PhosphorMint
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
                    .widthIn(max = 660.dp)
            ) {
                // Live summary strip
                Surface(color = CrtSurfaceElevated, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("HP ${computed.maxHp}", color = PhosphorMint, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Text("ATQ ${computed.attack}", color = NixieAmber, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Text("DEF ${computed.defense}", color = Color(0xFF6BC5FF), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Text("CRIT ${computed.critChance}%", color = RadOchre, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Text("CALM +${computed.antiStress}", color = Color(0xFFB388FF), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }

                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CrtSurface)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(EquipTab.entries) { t ->
                        val active = tab == t
                        val badge = if (t == EquipTab.MASCOTA && prof.pendingPetOffer != null) " •" else ""
                        FilterChip(
                            selected = active,
                            onClick = { tab = t },
                            label = { Text("${t.label}$badge", fontWeight = if (active) FontWeight.Bold else FontWeight.Normal) },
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
                            modifier = Modifier.testTag("equip_tab_${t.name.lowercase()}")
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (tab) {
                        EquipTab.EQUIPO -> {
                            // Visual 6-slot Overview Grid
                            item {
                                CrtCard(borderColor = NixieAmber.copy(alpha = 0.7f)) {
                                    Text("6 RANURAS EQUIPADAS (toca para filtrar)", style = MaterialTheme.typography.labelSmall, color = NixieAmber, fontWeight = FontWeight.Bold)
                                    val eqW = prof.ownedWeapons.firstOrNull { it.weaponId == prof.equippedWeaponId } ?: prof.ownedWeapons.firstOrNull()
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        SlotTile(
                                            icon = Icons.Default.GppGood,
                                            label = "Arma",
                                            value = eqW?.let { "${GameCatalog.weaponById(it.weaponId).name.take(9)} ★${it.qualityStars}" } ?: "Vacío",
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
                                                value = owned?.let { GameCatalog.armorById(it.itemId).name.take(10) } ?: "Vacío",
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
                                                value = owned?.let { GameCatalog.armorById(it.itemId).name.take(10) } ?: "Vacío",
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
                                    Text("MIS ARMAS (solo halladas — fusiona duplicados para ★)", style = MaterialTheme.typography.labelSmall, color = PhosphorMint, fontWeight = FontWeight.Bold)
                                }
                                items(prof.ownedWeapons) { ow ->
                                    val def = GameCatalog.weaponById(ow.weaponId)
                                    val rColor = Color(ow.rarity.hex)
                                    val equipped = ow.weaponId == prof.equippedWeaponId
                                    val upCost = (ow.upgradeLevel + 1) * 22
                                    CrtCard(borderColor = if (equipped) PhosphorMint else rColor.copy(alpha = 0.7f)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    "${def.name}${if (ow.upgradeLevel > 0) " +${ow.upgradeLevel}" else ""}",
                                                    color = rColor,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    "${ow.rarity.label} · ${"★".repeat(ow.qualityStars)} · Dup: ${ow.duplicates} · Daño base ${def.baseDamage}",
                                                    color = MutedAshText,
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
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
                                            if (ow.upgradeLevel < 5) {
                                                OutlinedButton(
                                                    onClick = { onUpgradeWeapon(ow.weaponId) },
                                                    enabled = prof.personalScrap >= upCost,
                                                    border = BorderStroke(1.dp, NixieAmber),
                                                    modifier = Modifier.weight(1f).height(48.dp)
                                                ) {
                                                    Text("MEJORAR ($upCost CH)", color = NixieAmber, fontWeight = FontWeight.Bold, maxLines = 1)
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
                                    Text("MIS PIEZAS DE ${slot.label.uppercase()} (${itemsOwned.size})", style = MaterialTheme.typography.labelSmall, color = PhosphorMint, fontWeight = FontWeight.Bold)
                                }
                                items(itemsOwned) { oa ->
                                    val def = GameCatalog.armorById(oa.itemId)
                                    val rColor = Color(oa.rarity.hex)
                                    val equipped = prof.equippedArmorIds[slot.name] == oa.itemId
                                    val cost = if (oa.duplicates > 0) 0 else (oa.upgradeLevel + 1) * 18
                                    CrtCard(borderColor = if (equipped) PhosphorMint else rColor.copy(alpha = 0.7f)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(slotIcon(slot), contentDescription = slot.label, tint = rColor)
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("${def.name}${if (oa.upgradeLevel > 0) " +${oa.upgradeLevel}" else ""}", color = rColor, fontWeight = FontWeight.Bold)
                                                Text("${oa.rarity.label} · VID+${def.baseVid} DEF+${def.baseDef} CALM+${def.baseAntiStress} · Dup:${oa.duplicates}", color = MutedAshText, style = MaterialTheme.typography.labelSmall)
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
                                        if (oa.upgradeLevel < 5) {
                                            OutlinedButton(
                                                onClick = { onUpgradeArmor(oa.itemId) },
                                                enabled = prof.personalScrap >= cost,
                                                border = BorderStroke(1.dp, NixieAmber),
                                                modifier = Modifier.fillMaxWidth().height(48.dp)
                                            ) {
                                                Text(if (cost == 0) "FUSIONAR DUPLICADO (+1)" else "MEJORAR ($cost CH)", color = NixieAmber, fontWeight = FontWeight.Bold)
                                            }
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
                                            "Todos empiezan sin mascota. Sal a explorar (sobre todo Barrio Residencial) para encontrarte una con suerte aleatoria. Si la rechazas, tardará mucho en aparecer otra.",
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

                        EquipTab.STATS -> {
                            item {
                                CrtCard(borderColor = if (prof.statPoints > 0) PhosphorMint else CrtBorder) {
                                    OutlinedTextField(
                                        value = prof.alias,
                                        onValueChange = onAliasChange,
                                        label = { Text("Nombre de superviviente") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Text("Nivel ${prof.level} · XP ${prof.xp}/${prof.xpForNextLevel()} · ${prof.statPoints} puntos disponibles", color = PhosphorMint, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                }
                            }
                            items(StatKey.entries) { key ->
                                val inv = when (key) {
                                    StatKey.VID -> prof.statVid
                                    StatKey.ATQ -> prof.statAtq
                                    StatKey.DEF -> prof.statDef
                                    StatKey.PRE -> prof.statPre
                                    StatKey.VEL -> prof.statVel
                                    StatKey.SUE -> prof.statSue
                                }
                                CrtCard {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${key.label}: +$inv invertidos", color = ParchmentText, fontWeight = FontWeight.Bold)
                                            Text(key.desc, color = MutedAshText, style = MaterialTheme.typography.bodySmall)
                                        }
                                        Button(
                                            onClick = { onSpendStat(key) },
                                            enabled = prof.statPoints > 0,
                                            colors = ButtonDefaults.buttonColors(containerColor = PhosphorMint, contentColor = PureInk),
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Text("+1", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }

                        EquipTab.ROLES -> {
                            val activeRun = state.run?.takeIf { !it.runEnded }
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
                            items(RoleId.entries) { role ->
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
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text("${role.displayName} [${role.shortCode}]", color = color, fontWeight = FontWeight.Bold)
                                            when {
                                                selected && activeRun != null -> Icon(Icons.Default.Lock, contentDescription = "Clase bloqueada en campaña", tint = color, modifier = Modifier.size(18.dp))
                                                selected -> Icon(Icons.Default.CheckCircle, contentDescription = "Activo", tint = color, modifier = Modifier.size(18.dp))
                                                lockedOther -> Icon(Icons.Default.Lock, contentDescription = "Bloqueado", tint = DimSlateText, modifier = Modifier.size(16.dp))
                                            }
                                        }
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
