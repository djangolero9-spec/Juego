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
import com.example.vm.GameUiState
import com.example.vm.NetMode

@Composable
fun ConsoleGameScreen(
    state: GameUiState,
    onSelectTab: (ConsoleTab) -> Unit,
    onSelectDayStage: (DayStage) -> Unit,
    onSelectExploreTier: (Int) -> Unit,
    onDismissPrologue: () -> Unit,
    onSkipTypewriter: () -> Unit,
    onRequestAiEvent: () -> Unit,
    onResolveEventChoice: (String) -> Unit,
    onUpgradeRoom: (String) -> Unit,
    onRepairBarricade: () -> Unit,
    onRestInBunker: () -> Unit,
    onGuardBunker: () -> Unit,
    onUseItem: (ResourceItemType) -> Unit,
    onRequestItem: (ResourceItemType, String?) -> Unit,
    onRespondRequest: (String, Boolean) -> Unit,
    onExploreSolo: (String, Int) -> Unit,
    onInviteGroupExpedition: (String, Int) -> Unit,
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
    val me = run.survivors.firstOrNull { it.id == myId } ?: run.survivors.firstOrNull { it.isHost }
    val pendingReqs = run.pendingRequests.filter { !it.resolved }
    val topUrgentReq = pendingReqs.firstOrNull { it.currentTargetId == myId } ?: pendingReqs.firstOrNull()
    val eventResolved = run.dayEvent?.resolved == true
    val isAiDayActive = run.phase == GamePhase.DIA && currentTurn != null && (!currentTurn.isHuman || currentTurn.lifeStatus != LifeStatus.VIVO)
    val avgAffinity = remember(run.affinities, run.survivors, me?.id) {
        val mId = me?.id
        val others = run.survivors.filter { it.id != mId && it.lifeStatus == LifeStatus.VIVO }
        if (mId == null || others.isEmpty()) 0
        else others.sumOf { ConsoleTurnEngine.getAffinity(run, mId, it.id) } / others.size
    }

    var showSurrenderConfirm by remember { mutableStateOf(false) }
    var reqTargetId by remember { mutableStateOf<String?>(null) }
    var explorePanelExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(run.turnIndex, state.dayStage, run.mainActionTaken) {
        if (run.mainActionTaken || state.dayStage != DayStage.ACCION) {
            explorePanelExpanded = false
        }
    }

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
            title = { Text("¿Rendirse y cerrar esta campaña?", color = NeonCoral, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Terminarás esta ranura de campaña, pero conservarás tu perfil, nivel, stats, armas fusionadas, armaduras y mascota.",
                    color = ParchmentText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSurrenderConfirm = false
                        onSurrender()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCoral, contentColor = PureInk),
                    modifier = Modifier.height(48.dp)
                ) { Text("RENDIRSE", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showSurrenderConfirm = false }, modifier = Modifier.height(48.dp)) {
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
                        ConsoleTab.REFUGIO -> Icons.Default.Groups
                    }
                    val label = if (tab == ConsoleTab.CONSOLA && pendingReqs.isNotEmpty() && !state.isConsoleWriting) {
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
                                    text = "Turno: ${currentTurn?.name ?: "-"} · ${run.livingSurvivors().size}/${GameCatalog.TOTAL_SURVIVORS} vivos",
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
                            item { ResourceChip(Icons.Default.MedicalServices, "Yod", "${run.iodineTablets}", PhosphorMint) }
                            item { ResourceChip(Icons.Default.GppGood, "Mun", "${run.ammo}", NixieAmber) }
                            item { ResourceChip(Icons.Default.Build, "Ch", "${run.sharedScrap}", RadOchre) }
                            item { ResourceChip(Icons.Default.MedicalServices, "Bot", "${run.medkits}", PhosphorMint) }
                            item { ResourceChip(Icons.Default.Medication, "Ant", "${run.antibiotics}", NeonCoral) }
                            item { ResourceChip(Icons.Default.Pets, "Masc", "${run.petFood}", VhsViolet) }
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

                if (run.nightNumber == 1 && !run.prologueDismissed) {
                    ApocalypsePrologueOverlay(
                        roomName = run.roomName,
                        lockedRole = run.lockedRoleId,
                        isClient = state.isAnyClient,
                        onDismiss = onDismissPrologue,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    when (state.activeTab) {
                        // UNIFIED SINGLE-BOARD TAB: CONSOLE + ALWAYS-VISIBLE STATS + LINEAR STAGES
                        ConsoleTab.CONSOLA -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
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
                                    subtitle = if (isAiDayActive) "Turno en vivo de ${currentTurn?.name}..." else "Canal 86.0 · Transmisión en vivo",
                                    accentColor = if (run.phase == GamePhase.NOCHE) NeonCoral else NixieAmber,
                                    height = 56.dp
                                )

                                // ALWAYS-VISIBLE LIVE SURVIVOR STATS STRIP
                                LiveSurvivorStatsStrip(me = me, avgAffinity = avgAffinity)

                                // LIVE CHRONOLOGICAL CONSOLE PANEL
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = CrtSurface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(0.40f)
                                        .border(1.dp, CrtBorder, RoundedCornerShape(14.dp))
                                ) {
                                    Column(modifier = Modifier.fillMaxSize()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(CrtSurfaceElevated)
                                                .padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    "CONSOLA · FM-86",
                                                    color = PhosphorMint,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.sp
                                                )
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = if (state.isConsoleWriting) NixieAmberContainer else PhosphorMintContainer
                                                ) {
                                                    Text(
                                                        text = if (state.isConsoleWriting) "ESCRIBIENDO" else "EN VIVO",
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (state.isConsoleWriting) NixieAmber else PhosphorMint,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            if (state.isConsoleWriting) {
                                                TextButton(
                                                    onClick = onSkipTypewriter,
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                                ) {
                                                    Text(
                                                        "Saltar (${state.queuedEntriesCount})",
                                                        fontSize = 10.sp,
                                                        color = NixieAmber,
                                                        fontWeight = FontWeight.Bold
                                                    )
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

                                // BOTTOM LINEAR STAGE-BASED ACTION DECK (STRICTLY SYNCED WITH TYPEWRITER)
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(0.60f),
                                    contentPadding = PaddingValues(bottom = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (state.isConsoleWriting) {
                                        item(key = "console_typing_gate") {
                                            CrtCard(borderColor = NixieAmber) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    CircularProgressIndicator(
                                                        modifier = Modifier.size(20.dp),
                                                        color = NixieAmber,
                                                        strokeWidth = 2.dp
                                                    )
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            "TRANSMISIÓN EN CURSO...",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = NixieAmber,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                        Text(
                                                            "Leyendo el relato completo antes de habilitar acciones, solicitudes o resultados (${state.queuedEntriesCount + 1} por mostrar).",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = ParchmentText
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        // Urgent inline request card directly inside the board (pauses live AI loop when awaiting human!)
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

                                        // Live AI Turn status banner
                                        if (isAiDayActive && topUrgentReq?.currentTargetId != myId) {
                                            item(key = "ai_turn_live_banner") {
                                                CrtCard(borderColor = RadioCyan) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                    ) {
                                                        CircularProgressIndicator(
                                                            modifier = Modifier.size(18.dp),
                                                            color = RadioCyan,
                                                            strokeWidth = 2.dp
                                                        )
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                "TURNO EN VIVO · ${currentTurn?.name?.uppercase()} (${currentTurn?.roleId?.shortCode})",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = RadioCyan,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                            Text(
                                                                when (run.aiStepStage) {
                                                                    0 -> "Enfrentando situación diaria del refugio..."
                                                                    1 -> "Evaluando suministros, heridas y prioridades..."
                                                                    else -> "Ejecutando acción principal del día..."
                                                                },
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = ParchmentText
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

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
                                                            "Conservas tu perfil, armas fusionadas y mascota para otra ranura."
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
                                                        ) { Text("CERRAR CAMPAÑA", fontWeight = FontWeight.Bold) }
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
                                        item {
                                            DayStageStepper(
                                                current = state.dayStage,
                                                eventResolved = eventResolved,
                                                mainActionTaken = run.mainActionTaken,
                                                onSelect = onSelectDayStage
                                            )
                                        }

                                        when (state.dayStage) {
                                            DayStage.SITUACION -> {
                                                item {
                                                    val ev = run.dayEvent
                                                    CrtCard(borderColor = if (ev != null && !ev.resolved) RadioCyan else PhosphorMint) {
                                                        if (ev == null) {
                                                            Text("PASO 1 OBLIGATORIO · SITUACIÓN DEL DÍA", style = MaterialTheme.typography.labelSmall, color = PhosphorMint, fontWeight = FontWeight.Bold)
                                                            Text(
                                                                "Cada jornada trae un dilema crudo según tu salud, estrés, condición, stats o roces con el grupo.",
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
                                                                Spacer(Modifier.width(6.dp))
                                                                Surface(
                                                                    shape = RoundedCornerShape(6.dp),
                                                                    color = if (ev.scope == EventScope.SOLO) NixieAmberContainer else VhsVioletContainer
                                                                ) {
                                                                    Text(
                                                                        ev.scope.label,
                                                                        style = MaterialTheme.typography.labelSmall,
                                                                        color = if (ev.scope == EventScope.SOLO) NixieAmber else VhsViolet,
                                                                        fontWeight = FontWeight.Bold,
                                                                        maxLines = 1,
                                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                                    )
                                                                }
                                                            }
                                                            if (ev.conditionTag.isNotBlank() || ev.secondaryActorName.isNotBlank()) {
                                                                Text(
                                                                    listOfNotNull(
                                                                        ev.conditionTag.takeIf { it.isNotBlank() },
                                                                        ev.secondaryActorName.takeIf { it.isNotBlank() }?.let { "Involucra a $it" }
                                                                    ).joinToString(" · "),
                                                                    color = NixieAmber,
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    fontWeight = FontWeight.Bold
                                                                )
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
                                                            Text("✓ Situación resuelta. Continúa a Acción.", color = PhosphorMint, fontWeight = FontWeight.Bold)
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
                                                    val actionAvail = isMyTurn && !run.mainActionTaken && me?.lifeStatus == LifeStatus.VIVO
                                                    CrtCard(borderColor = if (run.mainActionTaken) PhosphorMint else NixieAmber) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(
                                                                "1 ACCIÓN PRINCIPAL POR TURNO",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = NixieAmber,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                            Text(
                                                                if (run.mainActionTaken) "COMPLETADA ✓" else "ELIGE UNA",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = if (run.mainActionTaken) PhosphorMint else NeonCoral,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        }
                                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                            OutlinedButton(
                                                                onClick = onRestInBunker,
                                                                enabled = actionAvail,
                                                                contentPadding = PaddingValues(horizontal = 6.dp),
                                                                border = BorderStroke(1.dp, if (actionAvail) PhosphorMint else CrtBorder),
                                                                shape = RoundedCornerShape(9.dp),
                                                                modifier = Modifier.weight(1f).heightIn(min = 50.dp).testTag("action_rest_button")
                                                            ) {
                                                                Text("Descansar\n+HP / -Estrés", fontSize = 10.sp, color = if (actionAvail) PhosphorMint else DimSlateText, fontWeight = FontWeight.Bold)
                                                            }
                                                            OutlinedButton(
                                                                onClick = onGuardBunker,
                                                                enabled = actionAvail,
                                                                contentPadding = PaddingValues(horizontal = 6.dp),
                                                                border = BorderStroke(1.dp, if (actionAvail) RadioCyan else CrtBorder),
                                                                shape = RoundedCornerShape(9.dp),
                                                                modifier = Modifier.weight(1f).heightIn(min = 50.dp).testTag("action_guard_button")
                                                            ) {
                                                                Text("Guardia\n-Ruido / +Bar", fontSize = 10.sp, color = if (actionAvail) RadioCyan else DimSlateText, fontWeight = FontWeight.Bold)
                                                            }
                                                        }
                                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                            OutlinedButton(
                                                                onClick = onRepairBarricade,
                                                                enabled = actionAvail && run.sharedScrap >= 8,
                                                                contentPadding = PaddingValues(horizontal = 6.dp),
                                                                border = BorderStroke(1.dp, if (actionAvail && run.sharedScrap >= 8) RadOchre else CrtBorder),
                                                                shape = RoundedCornerShape(9.dp),
                                                                modifier = Modifier.weight(1f).heightIn(min = 50.dp).testTag("action_repair_button")
                                                            ) {
                                                                Text("Reforzar\nPortón (-8 ch)", fontSize = 10.sp, color = if (actionAvail && run.sharedScrap >= 8) RadOchre else DimSlateText, fontWeight = FontWeight.Bold)
                                                            }
                                                            Button(
                                                                onClick = { explorePanelExpanded = !explorePanelExpanded },
                                                                enabled = actionAvail,
                                                                contentPadding = PaddingValues(horizontal = 6.dp),
                                                                colors = ButtonDefaults.buttonColors(
                                                                    containerColor = if (explorePanelExpanded) NixieAmber else CrtSurfaceElevated,
                                                                    contentColor = if (explorePanelExpanded) PureInk else NixieAmber,
                                                                    disabledContainerColor = CrtSurfaceHigh,
                                                                    disabledContentColor = DimSlateText
                                                                ),
                                                                border = BorderStroke(1.dp, if (actionAvail) NixieAmber else CrtBorder),
                                                                shape = RoundedCornerShape(9.dp),
                                                                modifier = Modifier.weight(1f).heightIn(min = 50.dp).testTag("action_explore_toggle_button")
                                                            ) {
                                                                Text(
                                                                    if (explorePanelExpanded) "Ocultar Zonas ▲" else "Explorar Exterior ▼\n19 zonas × 5 Nv.",
                                                                    fontSize = 10.sp,
                                                                    fontWeight = FontWeight.Bold
                                                                )
                                                            }
                                                        }
                                                        if (run.mainActionTaken) {
                                                            Button(
                                                                onClick = { onSelectDayStage(DayStage.CIERRE) },
                                                                colors = ButtonDefaults.buttonColors(containerColor = PhosphorMint, contentColor = PureInk),
                                                                modifier = Modifier.fillMaxWidth().height(48.dp)
                                                            ) {
                                                                Text("IR AL CIERRE DE TURNO", fontWeight = FontWeight.Bold)
                                                            }
                                                        }
                                                    }
                                                }

                                                if (explorePanelExpanded && !run.mainActionTaken) {
                                                    item(key = "explore_tier_selector") {
                                                        TierSelectorRow(
                                                            selectedTier = state.selectedExploreTier,
                                                            onSelectTier = onSelectExploreTier
                                                        )
                                                    }

                                                    items(GameCatalog.expeditionZones, key = { it.id }) { zone ->
                                                        val canExplore = isMyTurn && !run.mainActionTaken && me?.lifeStatus == LifeStatus.VIVO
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
                                                                    Text("Base ${"★".repeat(zone.danger)} · Nv.${state.selectedExploreTier}", color = if (zone.danger >= 4 || state.selectedExploreTier >= 4) NeonCoral else NixieAmber, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                                                }
                                                                val tierDropFactor = 1.0f + (state.selectedExploreTier - 1) * 0.12f
                                                                val wPct = (zone.weaponDropPct * tierDropFactor).toInt().coerceAtMost(98)
                                                                val aPct = (zone.armorDropPct * tierDropFactor).toInt().coerceAtMost(98)
                                                                Text(zone.desc, color = MutedAshText, style = MaterialTheme.typography.bodySmall)
                                                                Text("${zone.lootTheme.label} · Arma ~$wPct% · Equipo ~$aPct%", color = RadioCyan, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                                                Text("${zone.focusTag} · Secuestro ~${zone.kidnapChancePct + (state.selectedExploreTier - 1) * 4}%", color = PhosphorMint, style = MaterialTheme.typography.labelSmall)
                                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                                    Button(
                                                                        onClick = { onExploreSolo(zone.id, state.selectedExploreTier) },
                                                                        enabled = canExplore,
                                                                        colors = ButtonDefaults.buttonColors(containerColor = NixieAmber, contentColor = PureInk),
                                                                        shape = RoundedCornerShape(9.dp),
                                                                        modifier = Modifier.weight(1f).height(48.dp).testTag("explore_solo_${zone.id}")
                                                                    ) { Text("SOLO (Nv.${state.selectedExploreTier})", fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                                                                    OutlinedButton(
                                                                        onClick = { onInviteGroupExpedition(zone.id, state.selectedExploreTier) },
                                                                        enabled = canExplore,
                                                                        border = BorderStroke(1.dp, if (canExplore) PhosphorMint else CrtBorder),
                                                                        shape = RoundedCornerShape(9.dp),
                                                                        modifier = Modifier.weight(1f).height(48.dp).testTag("explore_group_${zone.id}")
                                                                    ) { Text("GRUPO (Nv.${state.selectedExploreTier})", color = if (canExplore) PhosphorMint else DimSlateText, fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }

                                            DayStage.CIERRE -> {
                                                item {
                                                    CrtCard(borderColor = PhosphorMint) {
                                                        Text(
                                                            "RESUMEN EXACTO DE TU TURNO (DÍA ${run.nightNumber})",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = PhosphorMint,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                        if (run.turnSummaryLines.isEmpty()) {
                                                            Text("Turno listo para cerrar.", style = MaterialTheme.typography.bodySmall, color = MutedAshText)
                                                        } else {
                                                            run.turnSummaryLines.forEach { line ->
                                                                Text("• $line", style = MaterialTheme.typography.bodySmall, color = ParchmentText)
                                                            }
                                                        }
                                                        OutlinedButton(
                                                            onClick = onOpenEquipment,
                                                            border = BorderStroke(1.dp, PhosphorMint),
                                                            shape = RoundedCornerShape(10.dp),
                                                            modifier = Modifier.fillMaxWidth().height(48.dp)
                                                        ) {
                                                            Icon(Icons.Default.Checkroom, contentDescription = null, tint = PhosphorMint, modifier = Modifier.size(18.dp))
                                                            Spacer(Modifier.width(6.dp))
                                                            Text("EQUIPO Y STATS (${state.profile.statPoints} pts)", color = PhosphorMint, fontWeight = FontWeight.Bold, maxLines = 1)
                                                        }
                                                    }
                                                }
                                                item {
                                                    Button(
                                                        onClick = onEndTurn,
                                                        enabled = isMyTurn && run.mainActionTaken,
                                                        colors = ButtonDefaults.buttonColors(containerColor = NixieAmber, contentColor = PureInk),
                                                        shape = RoundedCornerShape(12.dp),
                                                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("end_turn_button")
                                                    ) {
                                                        Icon(Icons.Default.SkipNext, contentDescription = null)
                                                        Spacer(Modifier.width(6.dp))
                                                        Text("TERMINAR TURNO (PASAR A COMPAÑEROS)", fontWeight = FontWeight.Bold, maxLines = 1)
                                                    }
                                                }
                                                item {
                                                    OutlinedButton(
                                                        onClick = { showSurrenderConfirm = true },
                                                        border = BorderStroke(1.dp, NeonCoral.copy(alpha = 0.7f)),
                                                        shape = RoundedCornerShape(10.dp),
                                                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("surrender_button")
                                                    ) {
                                                        Text("RENDIRSE (CERRAR CAMPAÑA)", color = NeonCoral, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    } // closes else (!state.isConsoleWriting)
                                }
                            }
                        }

                        // FIXED BUNKER ROOMS + 4 SURVIVORS + PAIRWISE AFFINITY TAB
                        ConsoleTab.REFUGIO -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                                contentPadding = PaddingValues(vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                item {
                                    Text(
                                        "SALAS DEL REFUGIO FIJO (MEJORA CONSUME ACCIÓN PRINCIPAL)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NixieAmber,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                items(run.rooms, key = { it.id }) { room ->
                                    val cost = ConsoleTurnEngine.roomUpgradeCost(room, me)
                                    val canUpgrade = !state.isConsoleWriting &&
                                        isMyTurn &&
                                        room.level < room.maxLevel &&
                                        run.sharedScrap >= cost &&
                                        (run.phase != GamePhase.DIA || (eventResolved && !run.mainActionTaken))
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
                                            Spacer(Modifier.width(8.dp))
                                            Button(
                                                onClick = { onUpgradeRoom(room.id) },
                                                enabled = canUpgrade,
                                                colors = ButtonDefaults.buttonColors(containerColor = PhosphorMint, contentColor = PureInk),
                                                modifier = Modifier.height(48.dp)
                                            ) {
                                                Text(if (room.level >= room.maxLevel) "MAX" else "$cost ch", fontWeight = FontWeight.Bold, maxLines = 1)
                                            }
                                        }
                                    }
                                }
                                item {
                                    Text(
                                        "SOBREVIVIENTES (${run.livingSurvivors().size}/${GameCatalog.TOTAL_SURVIVORS} vivos)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PhosphorMint,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                items(run.survivors, key = { it.id }) { s ->
                                    val pairAff = if (me != null && s.id != me.id) ConsoleTurnEngine.getAffinity(run, me.id, s.id) else null
                                    val isCriticalDiscord = pairAff != null && pairAff <= ConsoleTurnEngine.CRITICAL_DISCORD_THRESHOLD
                                    CrtCard(
                                        borderColor = when {
                                            s.lifeStatus == LifeStatus.MUERTO -> NeonCoral.copy(alpha = 0.4f)
                                            s.lifeStatus == LifeStatus.SECUESTRADO || isCriticalDiscord -> NeonCoral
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
                                            "HP ${s.hp}/${s.maxHp} · Rad ${s.radiationSv}Sv · Ham ${s.hunger}% · Sed ${s.thirst}% · ${s.weaponName}",
                                            color = MutedAshText,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        if (pairAff != null) {
                                            val affLabel = ConsoleTurnEngine.affinityLabel(pairAff)
                                            Text(
                                                text = "Relación contigo: $affLabel ($pairAff)${if (isCriticalDiscord) " · ¡PELIGRO DE SABOTAJE!" else ""}",
                                                color = when {
                                                    isCriticalDiscord -> NeonCoral
                                                    pairAff < 0 -> NixieAmber
                                                    else -> PhosphorMint
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold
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
