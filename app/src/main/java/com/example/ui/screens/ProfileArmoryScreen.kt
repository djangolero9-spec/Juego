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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.components.CrtCard
import com.example.ui.theme.*
import com.example.vm.GameUiState

private enum class ProfileTab(val label: String) {
    ROLES("Roles y Mascota"),
    STATS("Stats"),
    ARMERIA("Armería"),
    CINTAS("Cintas")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileArmoryScreen(
    state: GameUiState,
    onBack: () -> Unit,
    onAliasChange: (String) -> Unit,
    onSelectRole: (RoleId) -> Unit,
    onSelectPet: (PetId) -> Unit,
    onSpendStat: (StatKey) -> Unit,
    onWeaponAction: (String) -> Unit,
    onUpgradeWeapon: (String) -> Unit,
    onGearAction: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val prof = state.profile
    var activeTab by remember { mutableStateOf(ProfileTab.ROLES) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = CrtVoid,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CrtSurface),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("profile_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = ParchmentText)
                    }
                },
                title = {
                    Column {
                        Text("PERFIL Y ARMERÍA", style = MaterialTheme.typography.titleMedium, color = NixieAmber, fontWeight = FontWeight.Bold)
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
                .widthIn(max = 640.dp)
        ) {
            // Compact sub-tabs
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CrtSurface)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(ProfileTab.entries) { tab ->
                    val selected = activeTab == tab
                    FilterChip(
                        selected = selected,
                        onClick = { activeTab = tab },
                        label = {
                            Text(
                                text = tab.label,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1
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
                            selected = selected,
                            borderColor = CrtBorder,
                            selectedBorderColor = NixieAmber
                        ),
                        modifier = Modifier.testTag("profile_tab_${tab.name.lowercase()}")
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (activeTab) {
                    ProfileTab.ROLES -> {
                        item {
                            CrtCard {
                                OutlinedTextField(
                                    value = prof.alias,
                                    onValueChange = onAliasChange,
                                    label = { Text("Nombre de superviviente") },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = PhosphorMint,
                                        unfocusedBorderColor = CrtBorder,
                                        focusedTextColor = ParchmentText,
                                        unfocusedTextColor = ParchmentText,
                                        focusedLabelColor = PhosphorMint,
                                        unfocusedLabelColor = MutedAshText
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("profile_alias_input")
                                )
                            }
                        }

                        item {
                            Text(
                                "10 ROLES ÚNICOS (toca para escuchar su voz)",
                                style = MaterialTheme.typography.labelSmall,
                                color = NixieAmber,
                                letterSpacing = 1.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        items(RoleId.entries) { role ->
                            val selected = prof.roleId == role
                            val color = Color(role.accentHex)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) CrtSurfaceElevated else CrtSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(if (selected) 2.dp else 1.dp, if (selected) color else CrtBorder, RoundedCornerShape(14.dp))
                                    .clickable { onSelectRole(role) }
                                    .testTag("role_card_${role.name.lowercase()}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(color.copy(alpha = 0.16f))
                                                .border(1.dp, color, RoundedCornerShape(8.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(role.shortCode, color = color, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(role.displayName, color = ParchmentText, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                "Arma: ${GameCatalog.weaponById(role.defaultWeaponId).name} · CD ${role.skillCooldownSec.toInt()}s",
                                                color = MutedAshText,
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                        if (selected) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = "Seleccionado", tint = color)
                                        } else {
                                            Icon(Icons.Default.RecordVoiceOver, contentDescription = "Escuchar voz", tint = DimSlateText, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    Text("Activa: ${role.activeSkillName} — ${role.activeSkillDesc}", color = PhosphorMint, style = MaterialTheme.typography.bodySmall)
                                    Text("Pasiva: ${role.passiveDesc}", color = MutedAshText, style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        "VID ${role.baseVid} · ATQ ${role.baseAtq} · DEF ${role.baseDef} · PRE ${role.basePre} · VEL ${role.baseVel} · SUE ${role.baseSue}",
                                        color = NixieAmber,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }

                        item {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "5 MASCOTAS ESPECIALES",
                                style = MaterialTheme.typography.labelSmall,
                                color = PhosphorMint,
                                letterSpacing = 1.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        items(PetId.entries) { pet ->
                            val selected = prof.petId == pet
                            val color = Color(pet.accentHex)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) CrtSurfaceElevated else CrtSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(if (selected) 2.dp else 1.dp, if (selected) color else CrtBorder, RoundedCornerShape(12.dp))
                                    .clickable { onSelectPet(pet) }
                                    .testTag("pet_card_${pet.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Default.Pets, contentDescription = pet.displayName, tint = color)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${pet.displayName} · ${pet.species}", color = ParchmentText, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                        Text(pet.abilityDesc, color = MutedAshText, style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (selected) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = "Activa", tint = color)
                                    }
                                }
                            }
                        }
                    }

                    ProfileTab.STATS -> {
                        item {
                            CrtCard(borderColor = if (prof.statPoints > 0) PhosphorMint else CrtBorder) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Nivel ${prof.level}", style = MaterialTheme.typography.titleLarge, color = ParchmentText, fontWeight = FontWeight.Bold)
                                        Text("XP ${prof.xp} / ${prof.xpForNextLevel()}", style = MaterialTheme.typography.bodySmall, color = MutedAshText)
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (prof.statPoints > 0) PhosphorMintContainer else CrtSurfaceElevated,
                                        modifier = Modifier.border(1.dp, if (prof.statPoints > 0) PhosphorMint else CrtBorder, RoundedCornerShape(10.dp))
                                    ) {
                                        Text(
                                            text = "${prof.statPoints} PTS",
                                            color = if (prof.statPoints > 0) PhosphorMint else DimSlateText,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                                Text(
                                    "Estos stats se CONSERVAN siempre aunque el refugio caiga y reinicies en la Noche 1.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NixieAmber
                                )
                            }
                        }

                        items(StatKey.entries) { key ->
                            val invested = when (key) {
                                StatKey.VID -> prof.statVid
                                StatKey.ATQ -> prof.statAtq
                                StatKey.DEF -> prof.statDef
                                StatKey.PRE -> prof.statPre
                                StatKey.VEL -> prof.statVel
                                StatKey.SUE -> prof.statSue
                            }
                            val base = when (key) {
                                StatKey.VID -> prof.roleId.baseVid
                                StatKey.ATQ -> prof.roleId.baseAtq
                                StatKey.DEF -> prof.roleId.baseDef
                                StatKey.PRE -> prof.roleId.basePre
                                StatKey.VEL -> prof.roleId.baseVel
                                StatKey.SUE -> prof.roleId.baseSue
                            }
                            CrtCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "${key.label}: ${base + invested} (base $base + $invested)",
                                            color = ParchmentText,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(key.desc, color = MutedAshText, style = MaterialTheme.typography.bodySmall)
                                    }
                                    Button(
                                        onClick = { onSpendStat(key) },
                                        enabled = prof.statPoints > 0,
                                        colors = ButtonDefaults.buttonColors(containerColor = PhosphorMint, contentColor = PureInk),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("stat_plus_${key.name.lowercase()}")
                                    ) {
                                        Text("+1", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        item {
                            CrtCard {
                                Text("RÉCORDS PERSONALES", style = MaterialTheme.typography.labelMedium, color = NixieAmber, fontWeight = FontWeight.Bold)
                                Text("Mejor noche: ${prof.bestNight} / 50", color = ParchmentText, style = MaterialTheme.typography.bodySmall)
                                Text("Bajas totales: ${prof.totalKills} · Jefes caídos: ${prof.bossesKilled}", color = ParchmentText, style = MaterialTheme.typography.bodySmall)
                                Text("Intentos: ${prof.totalRuns} · Caídas totales: ${prof.totalDeaths}", color = MutedAshText, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    ProfileTab.ARMERIA -> {
                        item {
                            Text(
                                "11 ARMAS (Chatarra personal: ${prof.personalScrap})",
                                style = MaterialTheme.typography.labelSmall,
                                color = NixieAmber,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }
                        items(GameCatalog.weapons) { w ->
                            val unlocked = w.id in prof.unlockedWeapons
                            val equipped = prof.equippedWeaponId == w.id
                            val wLvl = prof.weaponLevels[w.id] ?: 0
                            val upCost = (wLvl + 1) * 25
                            CrtCard(borderColor = if (equipped) PhosphorMint else CrtBorder) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${w.name}${if (wLvl > 0) " +$wLvl" else ""}",
                                            color = if (equipped) PhosphorMint else ParchmentText,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${w.category} · Daño ${w.baseDamage + wLvl * 7} · Cad ${w.fireRate}/s · Ruido ${w.noise}",
                                            color = MutedAshText,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                    Button(
                                        onClick = { onWeaponAction(w.id) },
                                        enabled = !equipped,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (unlocked) NixieAmber else RadOchre,
                                            contentColor = PureInk
                                        ),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("weapon_btn_${w.id}")
                                    ) {
                                        Text(
                                            text = when {
                                                equipped -> "ACTIVA"
                                                unlocked -> "EQUIPAR"
                                                else -> "${w.unlockCostScrap} CH"
                                            },
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                }
                                if (unlocked && wLvl < 5) {
                                    OutlinedButton(
                                        onClick = { onUpgradeWeapon(w.id) },
                                        border = BorderStroke(1.dp, NixieAmber),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("weapon_upgrade_${w.id}")
                                    ) {
                                        Text("MEJORAR A +${wLvl + 1} ($upCost chatarra)", color = NixieAmber, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        item {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "6 PIEZAS DE EQUIPO",
                                style = MaterialTheme.typography.labelSmall,
                                color = PhosphorMint,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }
                        items(GameCatalog.gears) { g ->
                            val unlocked = g.id in prof.unlockedGear
                            val equipped = prof.equippedGearId == g.id
                            CrtCard(borderColor = if (equipped) PhosphorMint else CrtBorder) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(g.name, color = if (equipped) PhosphorMint else ParchmentText, fontWeight = FontWeight.Bold)
                                        Text(g.desc, color = MutedAshText, style = MaterialTheme.typography.bodySmall)
                                    }
                                    Button(
                                        onClick = { onGearAction(g.id) },
                                        enabled = !equipped,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (unlocked) PhosphorMint else NixieAmber,
                                            contentColor = PureInk
                                        ),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("gear_btn_${g.id}")
                                    ) {
                                        Text(
                                            when {
                                                equipped -> "ACTIVO"
                                                unlocked -> "EQUIPAR"
                                                else -> "${g.costScrap} CH"
                                            },
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    ProfileTab.CINTAS -> {
                        item {
                            CrtCard {
                                Text("ARCHIVO DE LAS 50 NOCHES", style = MaterialTheme.typography.titleSmall, color = NixieAmber, fontWeight = FontWeight.Bold)
                                Text(
                                    "Cintas desbloqueadas: ${prof.unlockedTapes.size} / 50. Cada noche superada revela la historia de 1986.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedAshText
                                )
                            }
                        }
                        val shown = (prof.unlockedTapes + listOf(1)).distinct().sorted()
                        items(shown) { night ->
                            CrtCard(borderColor = if (night % 10 == 0) NeonCoral else CrtBorder) {
                                Text("CINTA NOCHE $night · ${GameCatalog.chapterTitle(night)}", color = NixieAmber, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                Text(GameCatalog.storySnippetForNight(night), color = ParchmentText, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
        }
    }
}
