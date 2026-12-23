package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.vm.ConsoleTab
import com.example.vm.GameUiState
import com.example.vm.NetMode

@Composable
fun ConsoleGameScreen(
    state: GameUiState,
    onSelectTab: (ConsoleTab) -> Unit,
    onRequestAiEvent: () -> Unit,
    onResolveEventChoice: (String) -> Unit,
    onUpgradeRoom: (String) -> Unit,
    onRepairBarricade: () -> Unit,
    onUseItem: (ResourceItemType) -> Unit,
    onRequestItem: (ResourceItemType, String?) -> Unit,
    onRespondRequest: (String, Boolean) -> Unit,
    onExploreSolo: (String) -> Unit,
    onInviteGroupExpedition: (String) -> Unit,
    onEndTurn: () -> Unit,
    onNightAction: (NightAction) -> Unit,
    onSurrender: () -> Unit,
    onOpenEquipment: () -> Unit,
    onExitToTitle: () -> Unit,
    onDismissError: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleVoice: () -> Unit,
    modifier: Modifier = Modifier
) {
    val run = state.run ?: return
    val myId = state.profile.playerId
    val currentTurn = run.currentTurnSurvivor()
    val isMyTurn = currentTurn?.id == myId || (state.netMode == NetMode.SOLO && currentTurn?.isHuman == true)
    val me = run.survivors.firstOrNull { it.id == myId }
    val pendingReqs = run.pendingRequests.filter { !it.resolved }
    var showSurrenderConfirm by remember { mutableStateOf(false) }
    var reqTargetId by remember { mutableStateOf<String?>(null) }

    if (showSurrenderConfirm) {
        AlertDialog(
            onDismissRequest = { showSurrenderConfirm = false },
            containerColor = CrtSurface,
            title = { Text("¿Rendirse y reiniciar campaña?", color = NeonCoral, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Reiniciarás en la Noche 1, pero conservarás tu perfil, nivel, stats, armas fusionadas, armaduras y mascota.",
                    color = ParchmentText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSurrenderConfirm = false
                        onSurrender()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCoral, contentColor = PureInk)
                ) { Text("RENDIRSE", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showSurrenderConfirm = false }) {
                    Text("CANCELAR", color = ParchmentText)
                }
            }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = CrtVoid,
        bottomBar = {
            NavigationBar(containerColor = CrtSurface, tonalElevation = 0.dp) {
                ConsoleTab.entries.forEach { tab ->
                    val icon = when (tab) {
                        ConsoleTab.CONSOLA -> Icons.Default.Terminal
                        ConsoleTab.ACCIONES -> if (run.phase == GamePhase.NOCHE) Icons.Default.NightsStay else Icons.Default.PlayArrow
                        ConsoleTab.PETICIONES -> Icons.Default.NotificationsActive
                        ConsoleTab.REFUGIO -> Icons.Default.Groups
                    }
                    val label = if (tab == ConsoleTab.PETICIONES && pendingReqs.isNotEmpty()) {
                        "${tab.label} (${pendingReqs.size})"
                    } else tab.label
                    NavigationBarItem(
                        selected = state.activeTab == tab,
                        onClick = { onSelectTab(tab) },
                        icon = { Icon(icon, contentDescription = tab.label) },
                        label = { Text(label, fontWeight = FontWeight.Bold, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = PureInk,
                            selectedTextColor = NixieAmber,
                            indicatorColor = NixieAmber,
                            unselectedIconColor = MutedAshText,
                            unselectedTextColor = MutedAshText
                        ),
                        modifier = Modifier.testTag("console_tab_${tab.name.lowercase()}")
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
                    .widthIn(max = 720.dp)
            ) {
                // Static Fixed-Bunker Status Bar
                Surface(color = CrtSurface, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "N.${run.nightNumber}/50 · ${run.phase.label} · ${run.weather.label}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (run.phase == GamePhase.NOCHE) NeonCoral else NixieAmber,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "TURNO: ${currentTurn?.name ?: "-"} (${currentTurn?.roleId?.shortCode ?: "-"}) · ${run.livingSurvivors().size}/8 vivos",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isMyTurn) PhosphorMint else MutedAshText,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                            AudioToggleRow(state.soundEnabled, state.voiceEnabled, onToggleSound, onToggleVoice)
                            IconButton(onClick = onOpenEquipment, modifier = Modifier.testTag("console_equipment_button")) {
                                Icon(Icons.Default.Checkroom, contentDescription = "Equipamiento", tint = PhosphorMint)
                            }
                            IconButton(onClick = onExitToTitle, modifier = Modifier.testTag("console_exit_button")) {
                                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Salir", tint = DimSlateText)
                            }
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item { ResourceChip(Icons.Default.Restaurant, "Com", "${run.food}", PhosphorMint) }
                            item { ResourceChip(Icons.Default.WaterDrop, "Ag", "${run.water}", Color(0xFF6BC5FF)) }
                            item { ResourceChip(Icons.Default.Bolt, "En", "${run.energy}", RadOchre) }
                            item { ResourceChip(Icons.Default.GppGood, "Mun", "${run.ammo}", NixieAmber) }
                            item { ResourceChip(Icons.Default.Build, "Ch", "${run.sharedScrap}", RadOchre) }
                            item { ResourceChip(Icons.Default.MedicalServices, "Bot", "${run.medkits}", PhosphorMint) }
                            item { ResourceChip(Icons.Default.Medication, "Ant", "${run.antibiotics}", NeonCoral) }
                            item { ResourceChip(Icons.Default.MusicNote, "Calm", "${run.calmingItems}", Color(0xFFB388FF)) }
                        }

                        VitalBar(
                            label = "BARRICADA FIJA",
                            current = run.barricadeHp,
                            max = run.barricadeMaxHp,
                            fillColor = if (run.barricadeHp < run.barricadeMaxHp * 0.35f) NeonCoral else PhosphorMint
                        )
                    }
                }

                // Error Banner (transparent AI/LAN errors)
                state.errorBanner?.let { err ->
                    ErrorBanner(
                        message = err,
                        onDismiss = onDismissError,
                        onRetry = if (state.netMode != NetMode.CLIENT) onRequestAiEvent else null,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                when (state.activeTab) {
                    ConsoleTab.CONSOLA -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp),
                            contentPadding = PaddingValues(vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (pendingReqs.isNotEmpty()) {
                                item {
                                    Surface(
                                        onClick = { onSelectTab(ConsoleTab.PETICIONES) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = NixieAmberContainer,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(1.dp, NixieAmber, RoundedCornerShape(10.dp))
                                    ) {
                                        Text(
                                            text = "⚠ ${pendingReqs.size} solicitud(es) pendiente(s) — toca para responder.",
                                            color = NixieAmber,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                            }
                            items(run.consoleLog, key = { it.id }) { entry ->
                                val tagColor = Color(entry.tag.hex)
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = CrtSurface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, CrtBorder, RoundedCornerShape(8.dp))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "[N${entry.nightNumber}·${entry.phase.label}]",
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 10.sp,
                                                color = DimSlateText
                                            )
                                            Text(
                                                text = "[${entry.tag.prefix}]",
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = tagColor
                                            )
                                            Text(
                                                text = entry.author,
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = ParchmentText
                                            )
                                        }
                                        Text(
                                            text = entry.text,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 12.sp,
                                            color = if (entry.tag == ConsoleTag.MUERTE || entry.tag == ConsoleTag.SECUESTRO) NeonCoral else ParchmentText
                                        )
                                    }
                                }
                            }
                        }
                    }

                    ConsoleTab.ACCIONES -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            contentPadding = PaddingValues(vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Personal status alert card (hunger, thirst, stress, infection!)
                            me?.let { s ->
                                item {
                                    CrtCard(borderColor = if (s.lifeStatus != LifeStatus.VIVO || s.medicalStatus == MedicalStatus.INFECCION || s.stress >= 70) NeonCoral else CrtBorder) {
                                        Text("MI ESTADO: ${s.name} · ${s.lifeStatus.label} (${s.medicalStatus.label})", color = if (s.lifeStatus != LifeStatus.VIVO) NeonCoral else Color(s.medicalStatus.hex), fontWeight = FontWeight.Bold)
                                        if (s.lifeStatus == LifeStatus.MUERTO) {
                                            Text("Moriste definitivamente en esta campaña. Puedes rendirte y reiniciar en Noche 1 conservando todo tu perfil, armas fusionadas y mascota.", color = NeonCoral, style = MaterialTheme.typography.bodySmall)
                                            Button(
                                                onClick = { showSurrenderConfirm = true },
                                                colors = ButtonDefaults.buttonColors(containerColor = NeonCoral, contentColor = PureInk),
                                                modifier = Modifier.fillMaxWidth().height(48.dp)
                                            ) { Text("RENDIRSE Y REINICIAR", fontWeight = FontWeight.Bold) }
                                        } else if (s.lifeStatus == LifeStatus.SECUESTRADO) {
                                            Text("Estás secuestrado. Espera a que tus compañeros respondan la solicitud de rescate en la pestaña Peticiones.", color = NixieAmber, style = MaterialTheme.typography.bodySmall)
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            VitalBar("HP", s.hp, s.maxHp, PhosphorMint, Modifier.weight(1f))
                                            VitalBar("ESTRÉS", s.stress, 100, if (s.stress >= 70) NeonCoral else Color(0xFFB388FF), Modifier.weight(1f))
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            VitalBar("HAMBRE", s.hunger, 100, if (s.hunger < 35) NeonCoral else NixieAmber, Modifier.weight(1f))
                                            VitalBar("SED", s.thirst, 100, if (s.thirst < 35) NeonCoral else Color(0xFF6BC5FF), Modifier.weight(1f))
                                        }
                                    }
                                }
                            }

                            if (run.phase == GamePhase.NOCHE) {
                                val nc = run.nightCombat
                                item {
                                    CrtCard(borderColor = NeonCoral) {
                                        Text("COMBATE NOCTURNO POR TURNOS · RONDA ${nc.roundNumber}", color = NeonCoral, fontWeight = FontWeight.Bold)
                                        Text(
                                            "Infectados en ${nc.hordeSector}: ${nc.hordeRemaining} / ${nc.hordeInitial}",
                                            color = ParchmentText,
                                            fontFamily = FontFamily.Monospace
                                        )
                                        if (nc.bossActive) {
                                            VitalBar(nc.bossName, nc.bossHp, nc.bossMaxHp, NeonCoral)
                                        }
                                    }
                                }
                                item {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        NightAction.entries.chunked(2).forEach { pair ->
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                pair.forEach { act ->
                                                    val isDanger = act == NightAction.DISPARAR || act == NightAction.CUERPO
                                                    Button(
                                                        onClick = { onNightAction(act) },
                                                        enabled = isMyTurn,
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = if (isDanger) NeonCoral else if (act == NightAction.HABILIDAD) PhosphorMint else CrtSurfaceElevated,
                                                            contentColor = if (isDanger || act == NightAction.HABILIDAD) PureInk else ParchmentText
                                                        ),
                                                        shape = RoundedCornerShape(10.dp),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(50.dp)
                                                            .testTag("night_act_${act.name.lowercase()}")
                                                    ) {
                                                        Text(act.label, fontWeight = FontWeight.Bold, maxLines = 1, fontSize = 12.sp)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                // DAY PHASE: End Turn Button always prominent
                                item {
                                    Button(
                                        onClick = onEndTurn,
                                        enabled = isMyTurn,
                                        colors = ButtonDefaults.buttonColors(containerColor = NixieAmber, contentColor = PureInk),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("end_turn_button")
                                    ) {
                                        Icon(Icons.Default.SkipNext, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            if (isMyTurn) "FINALIZAR MI TURNO (SIGUIENTE JUGADOR)" else "ESPERANDO TURNO DE ${currentTurn?.name ?: "..."}",
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                }

                                // Turn AI Event (Gemini 3.5 Flash-Lite MINIMAL)
                                item {
                                    CrtCard(borderColor = PhosphorMint.copy(alpha = 0.7f)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text("EVENTO IA DEL TURNO", color = PhosphorMint, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                            if (state.isAiLoading) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = PhosphorMint)
                                        }
                                        Button(
                                            onClick = onRequestAiEvent,
                                            enabled = isMyTurn && !state.isAiLoading && state.netMode != NetMode.CLIENT,
                                            colors = ButtonDefaults.buttonColors(containerColor = PhosphorMint, contentColor = PureInk),
                                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ai_turn_event_button")
                                        ) {
                                            Text(if (state.isAiLoading) state.aiStatus.ifBlank { "Sintonizando..." } else "GENERAR EVENTO IA DE TURNO", fontWeight = FontWeight.Bold)
                                        }
                                        run.dayEvent?.let { ev ->
                                            HorizontalDivider(color = CrtBorder)
                                            Text(ev.title, color = NixieAmber, fontWeight = FontWeight.Bold)
                                            Text(ev.story, color = ParchmentText, style = MaterialTheme.typography.bodySmall)
                                            if (!ev.resolved) {
                                                ev.choices.forEach { ch ->
                                                    OutlinedButton(
                                                        onClick = { onResolveEventChoice(ch.id) },
                                                        border = BorderStroke(1.dp, NixieAmber),
                                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                                    ) {
                                                        Text(ch.label, color = ParchmentText, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Consume Items / Ask Teammates
                                item {
                                    CrtCard {
                                        Text("USAR OBJETO O PEDIR AYUDA A COMPAÑEROS", style = MaterialTheme.typography.labelSmall, color = NixieAmber, fontWeight = FontWeight.Bold)
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            item {
                                                FilterChip(
                                                    selected = reqTargetId == null,
                                                    onClick = { reqTargetId = null },
                                                    label = { Text("Pedir a TODOS") }
                                                )
                                            }
                                            items(run.survivors.filter { it.id != myId && it.lifeStatus == LifeStatus.VIVO }) { s ->
                                                FilterChip(
                                                    selected = reqTargetId == s.id,
                                                    onClick = { reqTargetId = s.id },
                                                    label = { Text(s.name) }
                                                )
                                            }
                                        }
                                        val consumables = listOf(
                                            ResourceItemType.COMIDA, ResourceItemType.AGUA, ResourceItemType.BOTIQUIN,
                                            ResourceItemType.ANTIBIOTICO, ResourceItemType.CALMANTE
                                        )
                                        consumables.forEach { itemType ->
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                OutlinedButton(
                                                    onClick = { onUseItem(itemType) },
                                                    border = BorderStroke(1.dp, PhosphorMint),
                                                    modifier = Modifier.weight(1f).height(48.dp)
                                                ) {
                                                    Text("USAR ${itemType.label.uppercase()}", color = PhosphorMint, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                                }
                                                OutlinedButton(
                                                    onClick = { onRequestItem(itemType, reqTargetId) },
                                                    border = BorderStroke(1.dp, NixieAmber),
                                                    modifier = Modifier.weight(0.75f).height(48.dp)
                                                ) {
                                                    Text("PEDIR", color = NixieAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                                }
                                            }
                                        }
                                    }
                                }

                                // Specialized Expeditions (Solo vs Invite Group!)
                                item {
                                    Text("EXPEDICIONES ESPECIALIZADAS (armas, ropa, estrés, antibióticos)", style = MaterialTheme.typography.labelSmall, color = NixieAmber, fontWeight = FontWeight.Bold)
                                }
                                items(GameCatalog.expeditionZones) { z ->
                                    CrtCard(borderColor = if (z.danger >= 4) NeonCoral.copy(alpha = 0.7f) else CrtBorder) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(z.name, color = ParchmentText, fontWeight = FontWeight.Bold)
                                            Text("Peligro ${"★".repeat(z.danger)}", color = if (z.danger >= 4) NeonCoral else NixieAmber, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                        }
                                        Text("Enfoque: ${z.focusTag} · Secuestro ${z.kidnapChancePct}%", color = PhosphorMint, style = MaterialTheme.typography.labelSmall)
                                        Text(z.desc, color = MutedAshText, style = MaterialTheme.typography.bodySmall)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { onInviteGroupExpedition(z.id) },
                                                enabled = isMyTurn,
                                                colors = ButtonDefaults.buttonColors(containerColor = PhosphorMint, contentColor = PureInk),
                                                modifier = Modifier.weight(1f).height(48.dp).testTag("exp_group_${z.id}")
                                            ) { Text("INVITAR GRUPO", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1) }
                                            OutlinedButton(
                                                onClick = { onExploreSolo(z.id) },
                                                enabled = isMyTurn,
                                                border = BorderStroke(1.dp, NixieAmber),
                                                modifier = Modifier.weight(1f).height(48.dp).testTag("exp_solo_${z.id}")
                                            ) { Text("SALIR SOLO", color = NixieAmber, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1) }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    ConsoleTab.PETICIONES -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            contentPadding = PaddingValues(vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (pendingReqs.isEmpty()) {
                                item {
                                    CrtCard {
                                        Text("NO HAY SOLICITUDES PENDIENTES", color = MutedAshText, fontWeight = FontWeight.Bold)
                                        Text("Cuando alguien pida antibióticos, comida, invitación a expedición o rescate tras secuestro aparecerá aquí.", color = DimSlateText, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            } else {
                                items(pendingReqs, key = { it.id }) { req ->
                                    val targetName = run.survivors.firstOrNull { it.id == req.currentTargetId }?.name ?: "?"
                                    val canAnswer = req.currentTargetId == myId || state.netMode == NetMode.SOLO
                                    CrtCard(borderColor = if (req.kind == RequestKind.RESCATE_SECUESTRO) NeonCoral else NixieAmber) {
                                        Text("${req.kind.label} · ${req.title}", color = if (req.kind == RequestKind.RESCATE_SECUESTRO) NeonCoral else NixieAmber, fontWeight = FontWeight.Bold)
                                        Text(req.description, color = ParchmentText, style = MaterialTheme.typography.bodySmall)
                                        Text("Turno de respuesta: $targetName · Aceptan: ${req.acceptedIds.size} · Rechazan: ${req.rejectedIds.size}", color = MutedAshText, style = MaterialTheme.typography.labelSmall)
                                        if (canAnswer) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Button(
                                                    onClick = { onRespondRequest(req.id, true) },
                                                    colors = ButtonDefaults.buttonColors(containerColor = PhosphorMint, contentColor = PureInk),
                                                    modifier = Modifier.weight(1f).height(48.dp).testTag("req_accept_${req.id}")
                                                ) { Text("ACEPTAR", fontWeight = FontWeight.Bold) }
                                                OutlinedButton(
                                                    onClick = { onRespondRequest(req.id, false) },
                                                    border = BorderStroke(1.dp, NeonCoral),
                                                    modifier = Modifier.weight(1f).height(48.dp).testTag("req_reject_${req.id}")
                                                ) { Text("RECHAZAR", color = NeonCoral, fontWeight = FontWeight.Bold) }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    ConsoleTab.REFUGIO -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            contentPadding = PaddingValues(vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item {
                                Text("CONSTRUIR / MEJORAR (cualquier jugador en su turno)", style = MaterialTheme.typography.labelSmall, color = NixieAmber, fontWeight = FontWeight.Bold)
                            }
                            item {
                                OutlinedButton(
                                    onClick = onRepairBarricade,
                                    enabled = isMyTurn && run.sharedScrap >= 8 && run.barricadeHp < run.barricadeMaxHp,
                                    border = BorderStroke(1.dp, RadOchre),
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("repair_barricade_button")
                                ) {
                                    Text("REPARAR BARRICADA (+58/+80 HP · 8-10 CH)", color = RadOchre, fontWeight = FontWeight.Bold)
                                }
                            }
                            items(run.rooms) { r ->
                                val cost = r.level * 22
                                val maxed = r.level >= r.maxLevel
                                CrtCard {
                                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${r.name} · Nv.${r.level}/${r.maxLevel}", color = ParchmentText, fontWeight = FontWeight.Bold)
                                            Text(r.desc, color = MutedAshText, style = MaterialTheme.typography.bodySmall)
                                        }
                                        Button(
                                            onClick = { onUpgradeRoom(r.id) },
                                            enabled = isMyTurn && !maxed && run.sharedScrap >= cost,
                                            colors = ButtonDefaults.buttonColors(containerColor = RadOchre, contentColor = PureInk),
                                            modifier = Modifier.height(48.dp).testTag("upgrade_room_${r.id}")
                                        ) {
                                            Text(if (maxed) "MAX" else "$cost CH", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            item {
                                Text("LOS 8 SOBREVIVIENTES DEL BÚNKER", style = MaterialTheme.typography.labelSmall, color = PhosphorMint, fontWeight = FontWeight.Bold)
                            }
                            items(run.survivors) { s ->
                                val lifeColor = when (s.lifeStatus) {
                                    LifeStatus.VIVO -> Color(s.roleId.accentHex)
                                    LifeStatus.SECUESTRADO -> NixieAmber
                                    LifeStatus.MUERTO -> NeonCoral
                                }
                                CrtCard(borderColor = lifeColor.copy(alpha = 0.65f)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${s.name} [${s.roleId.shortCode}]${if (s.isHuman) " (H)" else " (IA)"}", color = ParchmentText, fontWeight = FontWeight.Bold)
                                        Text("${s.lifeStatus.label} · ${s.medicalStatus.label}", color = lifeColor, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    }
                                    Text(
                                        "HP ${s.hp}/${s.maxHp} · Ham ${s.hunger} · Sed ${s.thirst} · Estrés ${s.stress}/100 · Conf ${s.trustScore}%",
                                        color = MutedAshText,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                    Text(
                                        "Arma: ${s.weaponName} (${s.weaponRarity.label} ${"★".repeat(s.weaponStars)}) · Mascota: ${s.petName ?: "Ninguna"}",
                                        color = NixieAmber,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }

                            item {
                                OutlinedButton(
                                    onClick = { showSurrenderConfirm = true },
                                    border = BorderStroke(1.dp, NeonCoral),
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("surrender_campaign_button")
                                ) {
                                    Text("RENDIRSE / REINICIAR CAMPAÑA", color = NeonCoral, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
