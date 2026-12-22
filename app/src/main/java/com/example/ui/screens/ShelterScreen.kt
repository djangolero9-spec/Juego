package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ExpeditionZoneState
import com.example.data.GameCatalog
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.vm.GameUiState
import com.example.vm.NetMode
import com.example.vm.ShelterTab

@Composable
fun ShelterScreen(
    state: GameUiState,
    onSelectTab: (ShelterTab) -> Unit,
    onRequestAiEvent: () -> Unit,
    onResolveChoice: (String) -> Unit,
    onUpgradeRoom: (String) -> Unit,
    onRepairBarricade: () -> Unit,
    onStartExpedition: (ExpeditionZoneState, Boolean) -> Unit,
    onStartNightBattle: () -> Unit,
    onToggleLoneWolf: () -> Unit,
    onBetraySkim: () -> Unit,
    onOpenProfile: () -> Unit,
    onExitToTitle: () -> Unit,
    onDismissError: () -> Unit,
    onDismissDawnSummary: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleVoice: () -> Unit,
    modifier: Modifier = Modifier
) {
    val run = state.run ?: return
    val isClient = state.netMode == NetMode.CLIENT
    val me = run.fighters.firstOrNull { it.id == state.profile.playerId }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = CrtVoid,
        bottomBar = {
            NavigationBar(
                containerColor = CrtSurface,
                tonalElevation = 0.dp
            ) {
                ShelterTab.entries.forEach { tab ->
                    val icon = when (tab) {
                        ShelterTab.REFUGIO -> Icons.Default.Home
                        ShelterTab.EXPEDICION -> Icons.Default.Explore
                        ShelterTab.ESCUADRON -> Icons.Default.Groups
                    }
                    NavigationBarItem(
                        selected = state.shelterTab == tab,
                        onClick = { onSelectTab(tab) },
                        icon = { Icon(icon, contentDescription = tab.label) },
                        label = { Text(tab.label, fontWeight = FontWeight.Bold) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = PureInk,
                            selectedTextColor = NixieAmber,
                            indicatorColor = NixieAmber,
                            unselectedIconColor = MutedAshText,
                            unselectedTextColor = MutedAshText
                        ),
                        modifier = Modifier.testTag("shelter_tab_${tab.name.lowercase()}")
                    )
                }
            }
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
            // Compact Top Status Header
            Surface(color = CrtSurface, tonalElevation = 0.dp, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "NOCHE ${run.nightNumber} / 50${if (run.nightNumber > 50) " (INF)" else ""}",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (run.nightNumber % 10 == 0) NeonCoral else NixieAmber,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${run.weather.label} · ${GameCatalog.chapterTitle(run.nightNumber)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedAshText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        AudioToggleRow(
                            soundEnabled = state.soundEnabled,
                            voiceEnabled = state.voiceEnabled,
                            onToggleSound = onToggleSound,
                            onToggleVoice = onToggleVoice
                        )
                        IconButton(onClick = onOpenProfile, modifier = Modifier.testTag("shelter_profile_button")) {
                            Icon(Icons.Default.Shield, contentDescription = "Perfil y armería", tint = PhosphorMint)
                        }
                        IconButton(onClick = onExitToTitle, modifier = Modifier.testTag("shelter_exit_button")) {
                            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Salir al menú", tint = DimSlateText)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ResourceChip(Icons.Default.Restaurant, "Comida", "${run.food}", PhosphorMint, Modifier.weight(1f))
                        ResourceChip(Icons.Default.WaterDrop, "Agua", "${run.water}", Color(0xFF6BC5FF), Modifier.weight(1f))
                        ResourceChip(Icons.Default.GppGood, "Mun", "${run.ammo}", NixieAmber, Modifier.weight(1f))
                        ResourceChip(Icons.Default.Build, "Chatarra", "${run.sharedScrap}", RadOchre, Modifier.weight(1f))
                        ResourceChip(Icons.Default.VolumeUp, "Ruido", "${run.noiseLevel}%", if (run.noiseLevel >= 70) NeonCoral else MutedAshText, Modifier.weight(1f))
                    }

                    VitalBar(
                        label = "BARRICADA PRINCIPAL",
                        current = run.barricadeHp,
                        max = run.barricadeMaxHp,
                        fillColor = if (run.barricadeHp < run.barricadeMaxHp * 0.35f) NeonCoral else PhosphorMint
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                state.errorBanner?.let { err ->
                    item {
                        ErrorBanner(
                            message = err,
                            onDismiss = onDismissError,
                            onRetry = if (!isClient) onRequestAiEvent else null
                        )
                    }
                }

                if (state.dawnSummaryVisible) {
                    item {
                        CrtCard(borderColor = PhosphorMint, backgroundColor = PhosphorMintContainer) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("¡AMANECER EN EL REFUGIO!", color = PhosphorMint, fontWeight = FontWeight.Bold)
                                TextButton(onClick = onDismissDawnSummary) {
                                    Text("OK", color = ParchmentText)
                                }
                            }
                            Text("+${run.lastDawnXp} XP · +${run.lastDawnScrap} chatarra", color = NixieAmber, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                            Text(run.lastDawnTape, color = ParchmentText, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                when (state.shelterTab) {
                    ShelterTab.REFUGIO -> {
                        // Primary Night Battle CTA
                        item {
                            Button(
                                onClick = onStartNightBattle,
                                enabled = !isClient,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (run.nightNumber % 10 == 0) NeonCoral else NixieAmber,
                                    contentColor = PureInk
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(58.dp)
                                    .testTag("start_night_battle_button")
                            ) {
                                Icon(Icons.Default.NightsStay, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = when {
                                        isClient -> "ESPERANDO AL ANFITRIÓN (NOCHE ${run.nightNumber})"
                                        run.nightNumber % 10 == 0 -> "¡JEFE · INICIAR NOCHE ${run.nightNumber}/50!"
                                        else -> "¡INICIAR NOCHE ${run.nightNumber}/50!"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Single AI Event / Day button (NO local event button!)
                        item {
                            CrtCard(borderColor = PhosphorMint.copy(alpha = 0.7f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("RADIO DEL DÍA · IA LIGERA", style = MaterialTheme.typography.labelSmall, color = PhosphorMint, fontWeight = FontWeight.Bold)
                                        Text(
                                            if (state.isAiLoading) state.aiStatus.ifBlank { "Sintonizando señal..." }
                                            else "Genera un evento interactivo único para hoy.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MutedAshText
                                        )
                                    }
                                    if (state.isAiLoading) {
                                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = PhosphorMint)
                                    }
                                }

                                Button(
                                    onClick = onRequestAiEvent,
                                    enabled = !state.isAiLoading && !isClient,
                                    colors = ButtonDefaults.buttonColors(containerColor = PhosphorMint, contentColor = PureInk),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("ai_next_event_button")
                                ) {
                                    Icon(Icons.Default.Radio, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("SIGUIENTE EVENTO / DÍA", fontWeight = FontWeight.Bold)
                                }

                                run.dayEvent?.let { ev ->
                                    HorizontalDivider(color = CrtBorder)
                                    Text(ev.title, style = MaterialTheme.typography.titleSmall, color = NixieAmber, fontWeight = FontWeight.Bold)
                                    Text(ev.story, style = MaterialTheme.typography.bodySmall, color = ParchmentText)
                                    if (ev.resolved) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = PhosphorMintContainer,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "Resultado: ${ev.resolutionText}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = PhosphorMint,
                                                modifier = Modifier.padding(10.dp)
                                            )
                                        }
                                    } else {
                                        ev.choices.forEach { ch ->
                                            OutlinedButton(
                                                onClick = { onResolveChoice(ch.id) },
                                                border = BorderStroke(1.dp, NixieAmber),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .testTag("event_choice_${ch.id}")
                                            ) {
                                                Text(ch.label, color = ParchmentText, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Repair shortcut
                        item {
                            OutlinedButton(
                                onClick = onRepairBarricade,
                                enabled = run.sharedScrap >= 10 && run.barricadeHp < run.barricadeMaxHp,
                                border = BorderStroke(1.dp, RadOchre),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("shelter_repair_barricade_button")
                            ) {
                                Icon(Icons.Default.Build, contentDescription = null, tint = RadOchre, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("REPARAR BARRICADA (+60 HP · 10 chatarra)", color = RadOchre, fontWeight = FontWeight.Bold)
                            }
                        }

                        item {
                            Text(
                                "SALAS MEJORABLES DEL REFUGIO",
                                style = MaterialTheme.typography.labelSmall,
                                color = NixieAmber,
                                letterSpacing = 1.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        items(run.rooms) { room ->
                            val cost = room.level * 22
                            val maxed = room.level >= room.maxLevel
                            CrtCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${room.name} · Nv.${room.level}/${room.maxLevel}", color = ParchmentText, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                        Text(room.desc, color = MutedAshText, style = MaterialTheme.typography.bodySmall)
                                    }
                                    Button(
                                        onClick = { onUpgradeRoom(room.id) },
                                        enabled = !maxed && run.sharedScrap >= cost && !isClient,
                                        colors = ButtonDefaults.buttonColors(containerColor = RadOchre, contentColor = PureInk),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("upgrade_room_${room.id}")
                                    ) {
                                        Text(if (maxed) "MAX" else "$cost CH", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    ShelterTab.EXPEDICION -> {
                        item {
                            Text(
                                "SALIR A EXPLORAR (Combate táctico por turnos)",
                                style = MaterialTheme.typography.labelSmall,
                                color = NixieAmber,
                                letterSpacing = 1.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        items(GameCatalog.expeditionZones) { zone ->
                            CrtCard(borderColor = if (zone.danger >= 4) NeonCoral.copy(alpha = 0.7f) else CrtBorder) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(zone.name, color = ParchmentText, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Peligro ${"★".repeat(zone.danger)}",
                                        color = if (zone.danger >= 4) NeonCoral else NixieAmber,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(zone.desc, color = MutedAshText, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    "Botín: ${zone.scrapReward} chatarra · ${zone.foodReward} com · ${zone.waterReward} agua · ${zone.ammoReward} mun · ${zone.xpReward} XP",
                                    color = PhosphorMint,
                                    style = MaterialTheme.typography.labelSmall
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onStartExpedition(zone, false) },
                                        enabled = !isClient,
                                        colors = ButtonDefaults.buttonColors(containerColor = PhosphorMint, contentColor = PureInk),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("exp_squad_${zone.id}")
                                    ) {
                                        Text("CON GRUPO", fontWeight = FontWeight.Bold, maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = { onStartExpedition(zone, true) },
                                        enabled = !isClient,
                                        border = BorderStroke(1.dp, NixieAmber),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("exp_solo_${zone.id}")
                                    ) {
                                        Text("SOLO ×2", color = NixieAmber, fontWeight = FontWeight.Bold, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }

                    ShelterTab.ESCUADRON -> {
                        if (run.betrayalEnabled) {
                            item {
                                CrtCard(borderColor = NeonCoral.copy(alpha = 0.7f)) {
                                    Text("LEALTAD Y RIESGO", style = MaterialTheme.typography.labelSmall, color = NeonCoral, fontWeight = FontWeight.Bold)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = onToggleLoneWolf,
                                            border = BorderStroke(1.dp, NixieAmber),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("toggle_lone_wolf_button")
                                        ) {
                                            Text(
                                                if (me?.isLoneWolf == true) "LOBO: ON" else "LOBO: OFF",
                                                color = NixieAmber,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                        }
                                        Button(
                                            onClick = onBetraySkim,
                                            enabled = run.sharedScrap >= 10,
                                            colors = ButtonDefaults.buttonColors(containerColor = NeonCoral, contentColor = PureInk),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("betray_skim_button")
                                        ) {
                                            Text("SISAR 10 CH", fontWeight = FontWeight.Bold, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }

                        items(run.fighters) { f ->
                            val roleColor = Color(f.roleId.accentHex)
                            CrtCard(borderColor = if (f.isTraitorFlagged) NeonCoral else roleColor.copy(alpha = 0.65f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${f.name} · Nv.${f.level}${if (f.isLoneWolf) " [LOBO]" else ""}${if (f.isTraitorFlagged) " [SOSPECHA]" else ""}",
                                            color = ParchmentText,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${f.roleId.displayName} · ${f.weaponName}${if (f.weaponLevel > 0) " +${f.weaponLevel}" else ""}",
                                            color = roleColor,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                        Text(
                                            text = "Mascota: ${f.petId.displayName} (${f.petId.species}) · Confianza ${f.trustScore}%",
                                            color = MutedAshText,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    Text("ATQ ${f.attack}\nDEF ${f.defense}", color = NixieAmber, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                                VitalBar(
                                    label = "SALUD",
                                    current = f.hp,
                                    max = f.maxHp,
                                    fillColor = if (f.hp < f.maxHp * 0.35f) NeonCoral else roleColor
                                )
                            }
                        }

                        item {
                            CrtCard {
                                Text("CRÓNICA DEL REFUGIO", style = MaterialTheme.typography.labelSmall, color = PhosphorMint, fontWeight = FontWeight.Bold)
                                run.chronicle.take(8).forEach { entry ->
                                    Text("• $entry", style = MaterialTheme.typography.bodySmall, color = MutedAshText)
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
