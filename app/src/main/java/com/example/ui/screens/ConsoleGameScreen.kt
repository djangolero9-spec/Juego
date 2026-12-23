package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.vm.ConsoleTab
import com.example.vm.DayStage
import com.example.vm.GameUiState
import com.example.vm.NarrativeSpeed
import com.example.vm.NetMode

@Composable
fun ConsoleGameScreen(
    state: GameUiState,
    onSelectTab: (ConsoleTab) -> Unit,
    onSelectDayStage: (DayStage) -> Unit,
    onSelectSpeed: (NarrativeSpeed) -> Unit,
    onSkipTypewriter: () -> Unit,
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
    val topUrgentReq = pendingReqs.firstOrNull { it.currentTargetId == myId } ?: pendingReqs.firstOrNull()
    var showSurrenderConfirm by remember { mutableStateOf(false) }
    var reqTargetId by remember { mutableStateOf<String?>(null) }

    val consoleListState = rememberLazyListState()
    LaunchedEffect(state.visibleConsoleLog.size, state.typingEntry?.id, state.typingText.length) {
        val total = state.visibleConsoleLog.size + if (state.typingEntry != null) 1 else 0
        if (total > 0) {
            consoleListState.animateScrollToItem(total - 1)
        }
    }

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
                        ConsoleTab.PETICIONES -> Icons.Default.NotificationsActive
                        ConsoleTab.REFUGIO -> Icons.Default.Groups
                    }
                    val label = if (tab == ConsoleTab.PETICIONES && pendingReqs.isNotEmpty()) {
                        "Avisos (${pendingReqs.size})"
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
                // Compact Non-Clipping Fixed-Bunker Header
                Surface(color = CrtSurface, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "N.${run.nightNumber}/50 · ${run.phase.label}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (run.phase == GamePhase.NOCHE) NeonCoral else NixieAmber,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                    if (state.onlineRoomCode.isNotBlank()) {
                                        Text(
                                            text = "● ${state.onlineRoomCode}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = RadioCyan,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Text(
                                    text = "Turno: ${currentTurn?.name ?: "-"} · ${run.livingSurvivors().size}/8 vivos",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isMyTurn) PhosphorMint else MutedAshText,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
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

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            item { ResourceChip(Icons.Default.Restaurant, "Com", "${run.food}", PhosphorMint) }
                            item { ResourceChip(Icons.Default.WaterDrop, "Ag", "${run.water}", RadioCyan) }
                            item { ResourceChip(Icons.Default.Bolt, "En", "${run.energy}", RadOchre) }
                            item { ResourceChip(Icons.Default.GppGood, "Mun", "${run.ammo}", NixieAmber) }
                            item { ResourceChip(Icons.Default.Build, "Ch", "${run.sharedScrap}", RadOchre) }
                            item { ResourceChip(Icons.Default.MedicalServices, "Bot", "${run.medkits}", PhosphorMint) }
                            item { ResourceChip(Icons.Default.Medication, "Ant", "${run.antibiotics}", NeonCoral) }
                            item { ResourceChip(Icons.Default.MusicNote, "Calm", "${run.calmingItems}", VhsViolet) }
                        }

                        VitalBar(
                            label = "BARRICADA",
                            current = run.barricadeHp,
                            max = run.barricadeMaxHp,
                            fillColor = if (run.barricadeHp < run.barricadeMaxHp * 0.35f) NeonCoral else PhosphorMint
                        )
                    }
                }

                state.errorBanner?.let { err ->
                    ErrorBanner(
                        message = err,
                        onDismiss = onDismissError,
                        onRetry = if (!state.isAnyClient) onRequestAiEvent else null,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }

                when (state.activeTab) {
                    // UNIFIED SINGLE-BOARD TAB: LIVE CONSOLE ON TOP + STAGE CONTROLS BELOW
                    ConsoleTab.CONSOLA -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val bannerRes = when {
                                run.phase == GamePhase.NOCHE -> R.drawable.img_scene_night_siege_1797991824507
                                state.dayStage == DayStage.ACCION -> R.drawable.img_scene_expedition_1797991826654
                                else -> R.drawable.img_scene_bunker
                            }
                            SceneHeaderBanner(
                                imageResId = bannerRes,
                                badge = "${run.weather.label.uppercase()} · RUIDO ${run.noiseLevel}%",
                                title = if (run.phase == GamePhase.NOCHE) "ASEDIO NOCTURNO" else GameCatalog.chapterTitle(run.nightNumber),
                                subtitle = if (state.isAiLoading) state.aiStatus.ifBlank { "Sintonizando FM-86..." } else "Canal 86.0 · Transmisión en vivo",
                                accentColor = if (run.phase == GamePhase.NOCHE) NeonCoral else NixieAmber,
                                height = 66.dp
                            )

                            // LIVE CHRONOLOGICAL CONSOLE PANEL
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = CrtSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(0.44f)
                                    .border(1.dp, CrtBorder, RoundedCornerShape(14.dp))
                            ) {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    // Speed control header
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(CrtSurfaceElevated)
                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Text("CONSOLA", color = PhosphorMint, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                                            NarrativeSpeed.entries.forEach { spd ->
                                                val sel = state.narrativeSpeed == spd
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = if (sel) PhosphorMint else CrtSurface,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .clickable { onSelectSpeed(spd) }
                                                        .padding(0.dp)
                                                ) {
                                                    Text(
                                                        spd.label,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (sel) PureInk else MutedAshText,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                        }
                                        if (state.typingEntry != null || state.queuedEntriesCount > 0) {
                                            TextButton(
                                                onClick = onSkipTypewriter,
                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                                modifier = Modifier.height(28.dp)
                                            ) {
                                                Text("Saltar (${state.queuedEntriesCount})", fontSize = 10.sp, color = NixieAmber, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }

                                    LazyColumn(
                                        state = consoleListState,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 8.dp),
                                        contentPadding = PaddingValues(vertical = 6.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        items(state.visibleConsoleLog, key = { it.id }) { entry ->
                                            ConsoleLogLine(entry = entry, overrideText = null, isTyping = false)
                                        }
                                        state.typingEntry?.let { entry ->
                                            item(key = "typing_${entry.id}") {
                                                ConsoleLogLine(entry = entry, overrideText = state.typingText + "▌", isTyping = true)
                                            }
                                        }
                                    }
                                }
                            }

                            // BOTTOM STAGE-BASED ACTION DECK
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(0.56f),
                                contentPadding = PaddingValues(bottom = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Urgent inline request card directly inside the board!
                                topUrgentReq?.let { req ->
                                    item(key = "urgent_${req.id}") {
                                        val target = run.survivors.firstOrNull { it.id == req.currentTargetId }
                                        InlineRequestCard(
                                            req = req,
                                            myId = myId,
                                            targetName = target?.name ?: "grupo",
                                            targetIsAi = target != null && !target.isHuman,
                                            canRespond = req.currentTargetId == myId && req.fromId != myId,
                                            onRespond = onRespondRequest
                                        )
                                    }
                                }

                                // Dead or Kidnapped alert card
                                if (me != null && me.lifeStatus != LifeStatus.VIVO) {
                                    item {
                                        CrtCard(borderColor = NeonCoral, backgroundColor = NeonCoralContainer) {
                                            Text(
                                                if (me.lifeStatus == LifeStatus.MUERTO) "HAS CAÍDO DEFINITIVAMENTE" else "ESTÁS SECUESTRADO",
                                                color = NeonCoral,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                if (me.lifeStatus == LifeStatus.MUERTO)
                                                    "Conservas tu perfil, armas fusionadas y mascota para la próxima campaña."
                                                else
                                                    "Espera a que el grupo responda tu solicitud de rescate.",
                                                color = ParchmentText,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                            if (me.lifeStatus == LifeStatus.MUERTO) {
                                                Button(
                                                    onClick = { showSurrenderConfirm = true },
                                                    colors = ButtonDefaults.buttonColors(containerColor = NeonCoral, contentColor = PureInk),
                                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                                ) { Text("RENDIRSE Y REINICIAR", fontWeight = FontWeight.Bold) }
                                            }
                                        }
                                    }
                                }

                                if (run.phase == GamePhase.NOCHE) {
                                    item {
                                        TacticalNightDeck(
                                            run = run,
                                            me = me,
                                            isMyTurn = isMyTurn && me?.lifeStatus == LifeStatus.VIVO,
                                            onNightAction = onNightAction
                                        )
                                    }
                                } else {
                                    // DAY PHASE: Clear 3-step stepper!
                                    item {
                                        DayStageStepper(current = state.dayStage, onSelect = onSelectDayStage)
                                    }

                                    when (state.dayStage) {
                                        DayStage.SITUACION -> {
                                            item {
                                                val ev = run.dayEvent
                                                CrtCard(borderColor = if (ev != null && !ev.resolved) RadioCyan else PhosphorMint) {
                                                    if (ev == null) {
                                                        Text("SITUACIÓN DEL DÍA", style = MaterialTheme.typography.labelSmall, color = PhosphorMint, fontWeight = FontWeight.Bold)
                                                        Text(
                                                            "Revisa un evento personalizado según tu salud, estrés, ánimo, condición y stats.",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MutedAshText
                                                        )
                                                        Button(
                                                            onClick = onRequestAiEvent,
                                                            enabled = !state.isAiLoading && isMyTurn && !state.isAnyClient,
                                                            colors = ButtonDefaults.buttonColors(containerColor = PhosphorMint, contentColor = PureInk),
                                                            shape = RoundedCornerShape(10.dp),
                                                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("request_daily_event_button")
                                                        ) {
                                                            Icon(Icons.Default.Radio, contentDescription = null, modifier = Modifier.size(18.dp))
                                                            Spacer(Modifier.width(6.dp))
                                                            Text("LEER SITUACIÓN DEL DÍA", fontWeight = FontWeight.Bold, maxLines = 1)
                                                        }
                                                        TextButton(
                                                            onClick = { onSelectDayStage(DayStage.ACCION) },
                                                            modifier = Modifier.fillMaxWidth()
                                                        ) {
                                                            Text("Ir directo a Acción →", color = NixieAmber, fontWeight = FontWeight.Bold)
                                                        }
                                                    } else if (!ev.resolved) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(
                                                                "${ev.speakerName.uppercase()} · ${ev.title}",
                                                                color = RadioCyan,
                                                                fontWeight = FontWeight.Bold,
                                                                style = MaterialTheme.typography.titleSmall,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                            if (ev.conditionTag.isNotBlank()) {
                                                                Spacer(Modifier.width(6.dp))
                                                                Surface(
                                                                    shape = RoundedCornerShape(6.dp),
                                                                    color = NixieAmberContainer
                                                                ) {
                                                                    Text(
                                                                        ev.conditionTag,
                                                                        style = MaterialTheme.typography.labelSmall,
                                                                        color = NixieAmber,
                                                                        fontWeight = FontWeight.Bold,
                                                                        maxLines = 1,
                                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                                    )
                                                                }
                                                            }
                                                        }
                                                        Text(ev.story, color = ParchmentText, style = MaterialTheme.typography.bodySmall)
                                                        ev.choices.forEach { c ->
                                                            OutlinedButton(
                                                                onClick = { onResolveEventChoice(c.id) },
                                                                enabled = isMyTurn,
                                                                border = BorderStroke(1.dp, NixieAmber),
                                                                shape = RoundedCornerShape(10.dp),
                                                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                                            ) {
                                                                Text(
                                                                    "${c.label}${if (c.requestHelpItem.isNotBlank()) " [Pedir ${c.requestHelpItem}]" else ""}",
                                                                    color = NixieAmber,
                                                                    fontWeight = FontWeight.Bold,
                                                                    style = MaterialTheme.typography.bodySmall
                                                                )
                                                            }
                                                        }
                                                    } else {
                                                        Text("✓ Situación de hoy resuelta. Continúa a Acción.", color = PhosphorMint, fontWeight = FontWeight.Bold)
                                                        Button(
                                                            onClick = { onSelectDayStage(DayStage.ACCION) },
                                                            colors = ButtonDefaults.buttonColors(containerColor = NixieAmber, contentColor = PureInk),
                                                            modifier = Modifier.fillMaxWidth().height(48.dp)
                                                        ) { Text("CONTINUAR A ACCIÓN", fontWeight = FontWeight.Bold) }
                                                    }
                                                }
                                            }
                                        }

                                        DayStage.ACCION -> {
                                            item {
                                                CompactSupplyPanel(
                                                    run = run,
                                                    myId = myId,
                                                    reqTargetId = reqTargetId,
                                                    onSelectTarget = { reqTargetId = it },
                                                    onUseItem = onUseItem,
                                                    onRequestItem = onRequestItem
                                                )
                                            }
                                            item {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text("EXPEDICIONES", style = MaterialTheme.typography.labelSmall, color = RadOchre, fontWeight = FontWeight.Bold)
                                                    OutlinedButton(
                                                        onClick = onRepairBarricade,
                                                        enabled = isMyTurn && run.sharedScrap >= 10,
                                                        border = BorderStroke(1.dp, PhosphorMint),
                                                        contentPadding = PaddingValues(horizontal = 10.dp),
                                                        modifier = Modifier.height(38.dp)
                                                    ) {
                                                        Text("Reparar (-10 ch)", color = PhosphorMint, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                            items(GameCatalog.expeditionZones, key = { it.id }) { zone ->
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = CrtSurface,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .border(1.dp, CrtBorder, RoundedCornerShape(12.dp))
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(10.dp),
                                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(zone.name, color = ParchmentText, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                            Text("Peligro ${"★".repeat(zone.danger)}", color = if (zone.danger >= 4) NeonCoral else NixieAmber, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                                        }
                                                        Text("${zone.focusTag} · Secuestro ${zone.kidnapChancePct}%", color = PhosphorMint, style = MaterialTheme.typography.labelSmall)
                                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                            Button(
                                                                onClick = { onExploreSolo(zone.id) },
                                                                enabled = isMyTurn && me?.lifeStatus == LifeStatus.VIVO,
                                                                colors = ButtonDefaults.buttonColors(containerColor = NixieAmber, contentColor = PureInk),
                                                                shape = RoundedCornerShape(9.dp),
                                                                modifier = Modifier.weight(1f).height(44.dp).testTag("explore_solo_${zone.id}")
                                                            ) { Text("SOLO", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                                                            OutlinedButton(
                                                                onClick = { onInviteGroupExpedition(zone.id) },
                                                                enabled = isMyTurn && me?.lifeStatus == LifeStatus.VIVO,
                                                                border = BorderStroke(1.dp, PhosphorMint),
                                                                shape = RoundedCornerShape(9.dp),
                                                                modifier = Modifier.weight(1f).height(44.dp).testTag("explore_group_${zone.id}")
                                                            ) { Text("EN GRUPO", color = PhosphorMint, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        DayStage.CIERRE -> {
                                            me?.let { s ->
                                                item {
                                                    CrtCard(borderColor = if (s.medicalStatus == MedicalStatus.INFECCION || s.stress >= 70) NeonCoral else PhosphorMint) {
                                                        Text("TU ESTADO · ${s.name} (${s.medicalStatus.label})", color = ParchmentText, fontWeight = FontWeight.Bold)
                                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                            VitalBar("HP", s.hp, s.maxHp, PhosphorMint, Modifier.weight(1f))
                                                            VitalBar("ESTRÉS", s.stress, 100, if (s.stress >= 70) NeonCoral else VhsViolet, Modifier.weight(1f))
                                                        }
                                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                            VitalBar("HAMBRE", s.hunger, 100, if (s.hunger < 35) NeonCoral else NixieAmber, Modifier.weight(1f))
                                                            VitalBar("SED", s.thirst, 100, if (s.thirst < 35) NeonCoral else RadioCyan, Modifier.weight(1f))
                                                        }
                                                        OutlinedButton(
                                                            onClick = onOpenEquipment,
                                                            border = BorderStroke(1.dp, PhosphorMint),
                                                            shape = RoundedCornerShape(10.dp),
                                                            modifier = Modifier.fillMaxWidth().height(46.dp)
                                                        ) {
                                                            Icon(Icons.Default.Checkroom, contentDescription = null, tint = PhosphorMint, modifier = Modifier.size(18.dp))
                                                            Spacer(Modifier.width(6.dp))
                                                            Text("EQUIPO, STATS (${state.profile.statPoints} pts)", color = PhosphorMint, fontWeight = FontWeight.Bold, maxLines = 1)
                                                        }
                                                    }
                                                }
                                            }
                                            item {
                                                Button(
                                                    onClick = onEndTurn,
                                                    enabled = isMyTurn,
                                                    colors = ButtonDefaults.buttonColors(containerColor = NixieAmber, contentColor = PureInk),
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("end_turn_button")
                                                ) {
                                                    Icon(Icons.Default.SkipNext, contentDescription = null)
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("TERMINAR TURNO", fontWeight = FontWeight.Bold, maxLines = 1)
                                                }
                                            }
                                            item {
                                                OutlinedButton(
                                                    onClick = { showSurrenderConfirm = true },
                                                    border = BorderStroke(1.dp, NeonCoral.copy(alpha = 0.7f)),
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier.fillMaxWidth().height(46.dp).testTag("surrender_button")
                                                ) {
                                                    Text("RENDIRSE (REINICIAR N.1)", color = NeonCoral, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // FULL REQUESTS QUEUE TAB
                    ConsoleTab.PETICIONES -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                            contentPadding = PaddingValues(vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (pendingReqs.isEmpty()) {
                                item {
                                    CrtCard {
                                        Text("SIN SOLICITUDES PENDIENTES", color = PhosphorMint, fontWeight = FontWeight.Bold)
                                        Text("Cuando alguien pida un artículo, invite a una expedición o sea secuestrado, aparecerá aquí y en el tablero.", color = MutedAshText, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            } else {
                                items(pendingReqs, key = { it.id }) { req ->
                                    val target = run.survivors.firstOrNull { it.id == req.currentTargetId }
                                    InlineRequestCard(
                                        req = req,
                                        myId = myId,
                                        targetName = target?.name ?: "grupo",
                                        targetIsAi = target != null && !target.isHuman,
                                        canRespond = req.currentTargetId == myId && req.fromId != myId,
                                        onRespond = onRespondRequest
                                    )
                                }
                            }
                        }
                    }

                    // FIXED BUNKER ROOMS + 8 SURVIVORS TAB
                    ConsoleTab.REFUGIO -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                            contentPadding = PaddingValues(vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item {
                                Text("SALAS DEL REFUGIO FIJO", style = MaterialTheme.typography.labelSmall, color = NixieAmber, fontWeight = FontWeight.Bold)
                            }
                            items(run.rooms, key = { it.id }) { room ->
                                val cost = (room.level * 22 * if (me?.roleId == RoleId.MECANICO) 0.75f else 1f).toInt()
                                CrtCard {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${room.name} · Nv.${room.level}/${room.maxLevel}", color = ParchmentText, fontWeight = FontWeight.Bold)
                                            Text(room.desc, color = MutedAshText, style = MaterialTheme.typography.bodySmall)
                                        }
                                        Button(
                                            onClick = { onUpgradeRoom(room.id) },
                                            enabled = isMyTurn && room.level < room.maxLevel && run.sharedScrap >= cost,
                                            colors = ButtonDefaults.buttonColors(containerColor = PhosphorMint, contentColor = PureInk),
                                            modifier = Modifier.height(44.dp)
                                        ) {
                                            Text(if (room.level >= room.maxLevel) "MAX" else "$cost ch", fontWeight = FontWeight.Bold, maxLines = 1)
                                        }
                                    }
                                }
                            }
                            item {
                                Text("SOBREVIVIENTES (${run.livingSurvivors().size}/8 vivos)", style = MaterialTheme.typography.labelSmall, color = PhosphorMint, fontWeight = FontWeight.Bold)
                            }
                            items(run.survivors, key = { it.id }) { s ->
                                CrtCard(
                                    borderColor = when {
                                        s.lifeStatus == LifeStatus.MUERTO -> NeonCoral.copy(alpha = 0.4f)
                                        s.lifeStatus == LifeStatus.SECUESTRADO -> NeonCoral
                                        s.id == currentTurn?.id -> NixieAmber
                                        else -> CrtBorder
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "${s.name} (${s.roleId.shortCode})",
                                            color = Color(s.roleId.accentHex),
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            "${s.lifeStatus.label} · ${s.medicalStatus.label}",
                                            color = if (s.lifeStatus == LifeStatus.VIVO) Color(s.medicalStatus.hex) else NeonCoral,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        "HP ${s.hp}/${s.maxHp} · Estrés ${s.stress}% · Hambre ${s.hunger}% · ${s.weaponName}",
                                        color = MutedAshText,
                                        style = MaterialTheme.typography.bodySmall
                                    )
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
private fun ConsoleLogLine(
    entry: ConsoleEntry,
    overrideText: String?,
    isTyping: Boolean
) {
    val tagColor = Color(entry.tag.hex)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (isTyping) tagColor.copy(alpha = 0.12f) else CrtSurfaceElevated.copy(alpha = 0.72f))
            .border(1.dp, if (isTyping) tagColor.copy(alpha = 0.6f) else Color.Transparent, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .heightIn(min = 24.dp)
                .background(tagColor, RoundedCornerShape(2.dp))
        )
        Column(verticalArrangement = Arrangement.spacedBy(1.dp), modifier = Modifier.weight(1f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "[${entry.tag.prefix}]",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = tagColor
                )
                Text(
                    entry.author,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = ParchmentText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "N${entry.nightNumber}",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    color = DimSlateText
                )
            }
            Text(
                text = overrideText ?: entry.text,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.5.sp,
                lineHeight = 15.5.sp,
                color = if (entry.tag == ConsoleTag.MUERTE || entry.tag == ConsoleTag.SECUESTRO) NeonCoral else ParchmentText
            )
        }
    }
}
