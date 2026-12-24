package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.vm.FloatingPanel
import com.example.vm.GameUiState
import com.example.vm.NetMode

@Composable
fun ConsoleGameScreen(
    state: GameUiState,
    onOpenPanel: (FloatingPanel) -> Unit,
    onClosePanel: () -> Unit,
    onSelectExploreTier: (Int) -> Unit,
    onResetExploreTier: () -> Unit,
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
    onCombatAction: (NightAction) -> Unit,
    onRetreatExpedition: () -> Unit = {},
    onSurrender: () -> Unit,
    onOpenEquipment: () -> Unit,
    onOpenPets: () -> Unit = {},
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
    val isExpeditionActive = run.expeditionCombat.active
    val isNightCombatActive = run.phase == GamePhase.NOCHE && run.nightCombat.active
    val isAnyCombatActive = isExpeditionActive || isNightCombatActive
    val isAiDayActive = !isExpeditionActive && run.phase == GamePhase.DIA && currentTurn != null &&
        (!currentTurn.isHuman || currentTurn.lifeStatus != LifeStatus.VIVO)
    val canTakeMainAction = isMyTurn && eventResolved && !run.mainActionTaken && me?.lifeStatus == LifeStatus.VIVO

    val avgAffinity = remember(run.affinities, run.survivors, me?.id) {
        val mId = me?.id
        val others = run.survivors.filter { it.id != mId && it.lifeStatus == LifeStatus.VIVO }
        if (mId == null || others.isEmpty()) 0
        else others.sumOf { ConsoleTurnEngine.getAffinity(run, mId, it.id) } / others.size
    }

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
            title = { Text("¿Rendirse y cerrar campaña?", color = NeonCoral, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Terminarás esta campaña, pero conservarás tu perfil, nivel, armas, armaduras y mascota.",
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
        containerColor = CrtVoid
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
                // Header with UNIQUE icon per resource + clear MUN / CH tags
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
                                    text = "N.${run.nightNumber}/50 · ${if (isExpeditionActive) "EXPEDICIÓN" else run.phase.label}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isNightCombatActive) NeonCoral else NixieAmber,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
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
                                Icon(Icons.Default.Checkroom, contentDescription = "Equipamiento y Ficha", tint = PhosphorMint)
                            }
                            IconButton(onClick = onExitToTitle, modifier = Modifier.testTag("console_exit_button")) {
                                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Salir", tint = DimSlateText)
                            }
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            item { HudResourceChip(Icons.Default.Restaurant, "Comida", "${run.food}", PhosphorMint) }
                            item { HudResourceChip(Icons.Default.WaterDrop, "Agua", "${run.water}", RadioCyan) }
                            item { HudResourceChip(Icons.Default.MedicalServices, "Botiquín", "${run.medkits}", PhosphorMint) }
                            item { HudResourceChip(Icons.Default.Medication, "Antibiótico", "${run.antibiotics}", NeonCoral) }
                            item { HudResourceChip(Icons.Default.Science, "Yodo", "${run.iodineTablets}", NixieAmber) }
                            item { HudResourceChip(Icons.Default.Pets, "Alim. Masc.", "${run.petFood}", VhsViolet) }
                            item { HudResourceChip(Icons.Default.GpsFixed, "Munición", "${me?.ammo ?: run.ammo} Munición", NixieAmber) }
                            item { HudResourceChip(Icons.Default.Build, "Chatarra", "${run.sharedScrap} Chatarra", RadOchre) }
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
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val bannerRes = when {
                            isNightCombatActive -> R.drawable.img_scene_night_siege_1797991824507
                            isExpeditionActive || state.openPanel == FloatingPanel.EXPLORE -> R.drawable.img_scene_expedition_1797991826654
                            else -> R.drawable.img_scene_bunker
                        }
                        if (state.graphicsQuality != GraphicsQuality.BAJA) {
                            SceneHeaderBanner(
                                imageResId = bannerRes,
                                badge = run.weather.label.uppercase(),
                                title = when {
                                    isExpeditionActive -> run.expeditionCombat.zoneName
                                    isNightCombatActive -> "ASEDIO NOCTURNO"
                                    else -> GameCatalog.chapterTitle(run.nightNumber)
                                },
                                subtitle = if (isAiDayActive) "Turno en vivo de ${currentTurn?.name}..." else "Canal 86.0 · Transmisión en vivo",
                                accentColor = if (isNightCombatActive) NeonCoral else NixieAmber,
                                height = 88.dp
                            )
                        } else {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = CrtSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, if (isNightCombatActive) NeonCoral else NixieAmber, RoundedCornerShape(10.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isNightCombatActive) "ASEDIO NOCTURNO" else GameCatalog.chapterTitle(run.nightNumber),
                                        color = ParchmentText,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(run.weather.label, color = NixieAmber, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        LiveSurvivorStatsStrip(me = me, avgAffinity = avgAffinity)

                        // LIVE CONSOLE PANEL (with color-coded gains/losses & net totals)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CrtSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(if (state.openPanel != FloatingPanel.NONE) 0.30f else 0.42f)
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
                                        Text("CONSOLA · FM-86", color = PhosphorMint, fontWeight = FontWeight.Bold, fontSize = 10.sp)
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
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text(
                                                "Saltar (${state.queuedEntriesCount})",
                                                fontSize = 11.sp,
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

                        // ACTIVE DECK / FLOATING PANEL AREA
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(if (state.openPanel != FloatingPanel.NONE) 0.70f else 0.58f),
                            contentPadding = PaddingValues(bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (state.isConsoleWriting) {
                                item(key = "console_typing_gate") {
                                    CrtCard(borderColor = NixieAmber) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = NixieAmber, strokeWidth = 2.dp)
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("TRANSMISIÓN EN CURSO...", style = MaterialTheme.typography.labelSmall, color = NixieAmber, fontWeight = FontWeight.Bold)
                                                Text(
                                                    "Leyendo el relato (${state.queuedEntriesCount + 1} por mostrar) antes de habilitar acciones.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = ParchmentText
                                                )
                                            }
                                        }
                                    }
                                }
                            } else if (isAnyCombatActive) {
                                item(key = "unified_combat_deck") {
                                    val canActInCombat = if (isExpeditionActive) {
                                        me?.lifeStatus == LifeStatus.VIVO && run.expeditionCombat.participantIds.contains(myId)
                                    } else {
                                        isMyTurn && me?.lifeStatus == LifeStatus.VIVO
                                    }
                                    UnifiedCombatDeck(
                                        run = run,
                                        me = me,
                                        isExpedition = isExpeditionActive,
                                        isMyTurn = canActInCombat,
                                        onCombatAction = onCombatAction,
                                        onRetreatExpedition = onRetreatExpedition
                                    )
                                }
                            } else if (state.openPanel != FloatingPanel.NONE) {
                                // Main action buttons stay HIDDEN while a floating panel is open!
                                item(key = "floating_${state.openPanel.name}") {
                                    when (state.openPanel) {
                                        FloatingPanel.EXPLORE -> FloatingExplorePanel(
                                            selectedTier = state.selectedExploreTier,
                                            tierPicked = state.exploreTierPicked,
                                            canExplore = canTakeMainAction,
                                            onSelectTier = onSelectExploreTier,
                                            onResetTier = onResetExploreTier,
                                            onExploreSolo = onExploreSolo,
                                            onInviteGroup = onInviteGroupExpedition,
                                            onClose = onClosePanel
                                        )
                                        FloatingPanel.SUPPLIES -> FloatingSuppliesPanel(
                                            run = run,
                                            myId = myId,
                                            reqTargetId = reqTargetId,
                                            onSelectTarget = { reqTargetId = it },
                                            onUseItem = onUseItem,
                                            onRequestItem = onRequestItem,
                                            onClose = onClosePanel
                                        )
                                        FloatingPanel.REFUGIO -> FloatingRefugioPanel(
                                            run = run,
                                            me = me,
                                            isMyTurn = isMyTurn,
                                            canTakeMainAction = canTakeMainAction,
                                            onUpgradeRoom = onUpgradeRoom,
                                            onRepairBarricade = onRepairBarricade,
                                            onClose = onClosePanel
                                        )
                                        FloatingPanel.ACTIONS -> FloatingActionsPanel(
                                            canTakeMainAction = canTakeMainAction,
                                            scrap = run.sharedScrap,
                                            onRest = onRestInBunker,
                                            onGuard = onGuardBunker,
                                            onRepair = onRepairBarricade,
                                            onOpenExplore = { onOpenPanel(FloatingPanel.EXPLORE) },
                                            onOpenSupplies = { onOpenPanel(FloatingPanel.SUPPLIES) },
                                            onOpenRefugio = { onOpenPanel(FloatingPanel.REFUGIO) },
                                            onClose = onClosePanel
                                        )
                                        FloatingPanel.NONE -> Unit
                                    }
                                }
                            } else {
                                // Normal single-board day view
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

                                if (isAiDayActive && topUrgentReq?.currentTargetId != myId) {
                                    item(key = "ai_turn_live_banner") {
                                        CrtCard(borderColor = RadioCyan) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = RadioCyan, strokeWidth = 2.dp)
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        "TURNO DE ${currentTurn?.name?.uppercase()} · ${currentTurn?.roleId?.displayName}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = RadioCyan,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        when (run.aiStepStage) {
                                                            0 -> "Sacando carta del día..."
                                                            1 -> "Revisando suministros y salas..."
                                                            else -> "Ejecutando acción principal..."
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
                                    item(key = "player_down_banner") {
                                        CrtCard(borderColor = NeonCoral, backgroundColor = NeonCoralContainer) {
                                            Text(
                                                if (me.lifeStatus == LifeStatus.MUERTO) "HAS CAÍDO DEFINITIVAMENTE" else "ESTÁS SECUESTRADO",
                                                color = NeonCoral,
                                                fontWeight = FontWeight.Bold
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

                                val ev = run.dayEvent
                                if (isMyTurn && me?.lifeStatus == LifeStatus.VIVO && (ev == null || !ev.resolved)) {
                                    item(key = "monopoly_card") {
                                        CrtCard(borderColor = if (ev != null) RadioCyan else PhosphorMint) {
                                            if (ev == null) {
                                                Text("CARTA DEL DÍA · MONOPOLY", style = MaterialTheme.typography.labelSmall, color = PhosphorMint, fontWeight = FontWeight.Bold)
                                                Text(
                                                    "Roba una carta de evento (+2,400 combinaciones): buena o mala, individual o grupal.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MutedAshText
                                                )
                                                Button(
                                                    onClick = onRequestAiEvent,
                                                    enabled = !state.isAiLoading && isMyTurn,
                                                    colors = ButtonDefaults.buttonColors(containerColor = PhosphorMint, contentColor = PureInk),
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("request_daily_event_button")
                                                ) {
                                                    Icon(Icons.Default.Style, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("SACAR CARTA DEL DÍA", fontWeight = FontWeight.Bold, maxLines = 1)
                                                }
                                            } else {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        ev.title,
                                                        color = RadioCyan,
                                                        fontWeight = FontWeight.Bold,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        modifier = Modifier.weight(1f)
                                                    )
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
                                                            softWrap = false,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                                Text(ev.story, color = ParchmentText, style = MaterialTheme.typography.bodySmall)
                                                ev.choices.forEach { c ->
                                                    OutlinedButton(
                                                        onClick = { onResolveEventChoice(c.id) },
                                                        border = BorderStroke(1.dp, NixieAmber),
                                                        shape = RoundedCornerShape(10.dp),
                                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                                    ) {
                                                        Text(c.label, color = NixieAmber, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Floating-menu Launcher Grid (clean & compact!)
                                if (isMyTurn && me?.lifeStatus == LifeStatus.VIVO && eventResolved) {
                                    item(key = "launcher_grid") {
                                        CrtCard(borderColor = CrtBorder) {
                                            Text(
                                                if (run.mainActionTaken) "ACCIÓN COMPLETADA · CIERRA TU TURNO" else "ELIGE UN MENÚ DEL DÍA",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (run.mainActionTaken) PhosphorMint else NixieAmber,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                LauncherTile(
                                                    title = "Explorar",
                                                    subtitle = "Nv.1–3 · 8 zonas",
                                                    icon = Icons.Default.Explore,
                                                    accent = NixieAmber,
                                                    enabled = canTakeMainAction,
                                                    onClick = { onOpenPanel(FloatingPanel.EXPLORE) },
                                                    modifier = Modifier.weight(1f).testTag("open_panel_explore")
                                                )
                                                LauncherTile(
                                                    title = "Suministros",
                                                    subtitle = "Usar o pedir",
                                                    icon = Icons.Default.MedicalServices,
                                                    accent = RadioCyan,
                                                    enabled = true,
                                                    onClick = { onOpenPanel(FloatingPanel.SUPPLIES) },
                                                    modifier = Modifier.weight(1f).testTag("open_panel_supplies")
                                                )
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                LauncherTile(
                                                    title = "Refugio",
                                                    subtitle = "Salas y aliados",
                                                    icon = Icons.Default.Groups,
                                                    accent = PhosphorMint,
                                                    enabled = true,
                                                    onClick = { onOpenPanel(FloatingPanel.REFUGIO) },
                                                    modifier = Modifier.weight(1f).testTag("open_panel_refugio")
                                                )
                                                LauncherTile(
                                                    title = "Acciones",
                                                    subtitle = "Descansar / Guardia",
                                                    icon = Icons.Default.Bolt,
                                                    accent = VhsViolet,
                                                    enabled = true,
                                                    onClick = { onOpenPanel(FloatingPanel.ACTIONS) },
                                                    modifier = Modifier.weight(1f).testTag("open_panel_actions")
                                                )
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                LauncherTile(
                                                    title = "Equipamiento",
                                                    subtitle = "Armas y armaduras",
                                                    icon = Icons.Default.Checkroom,
                                                    accent = RadOchre,
                                                    enabled = true,
                                                    onClick = onOpenEquipment,
                                                    modifier = Modifier.weight(1f).testTag("open_panel_equipment")
                                                )
                                                LauncherTile(
                                                    title = "Mascota",
                                                    subtitle = "Cambiar y fusionar",
                                                    icon = Icons.Default.Pets,
                                                    accent = NeonCoral,
                                                    enabled = true,
                                                    onClick = onOpenPets,
                                                    modifier = Modifier.weight(1f).testTag("open_panel_pets")
                                                )
                                            }

                                            if (run.mainActionTaken) {
                                                val hasOpenMyInvite = run.pendingRequests.any { !it.resolved && it.fromId == myId && it.kind == RequestKind.EXPEDICION_GRUPAL }
                                                Button(
                                                    onClick = onEndTurn,
                                                    enabled = !hasOpenMyInvite,
                                                    colors = ButtonDefaults.buttonColors(containerColor = NixieAmber, contentColor = PureInk),
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("end_turn_button")
                                                ) {
                                                    Icon(Icons.Default.SkipNext, contentDescription = null)
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(if (hasOpenMyInvite) "ESPERANDO INVITACIÓN..." else "TERMINAR TURNO", fontWeight = FontWeight.Bold, maxLines = 1)
                                                }
                                            }
                                            OutlinedButton(
                                                onClick = { showSurrenderConfirm = true },
                                                border = BorderStroke(1.dp, NeonCoral.copy(alpha = 0.65f)),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("surrender_button")
                                            ) {
                                                Text("Rendirse (cerrar campaña)", color = NeonCoral, fontWeight = FontWeight.Bold, fontSize = 12.sp)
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
private fun LauncherTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        color = if (enabled) accent.copy(alpha = 0.14f) else CrtSurfaceHigh,
        border = BorderStroke(1.dp, if (enabled) accent.copy(alpha = 0.65f) else CrtBorder),
        modifier = modifier.heightIn(min = 58.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = title, tint = if (enabled) accent else DimSlateText, modifier = Modifier.size(22.dp))
            Column {
                Text(title, color = if (enabled) ParchmentText else DimSlateText, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                Text(subtitle, color = if (enabled) MutedAshText else DimSlateText, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun HudResourceChip(
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(CrtSurfaceElevated)
            .border(1.dp, tint.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
            .padding(horizontal = 7.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(14.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            color = ParchmentText,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun ConsoleLogLine(
    entry: ConsoleEntry,
    overrideText: String?,
    isTyping: Boolean
) {
    val isGain = entry.tone == "GAIN" || entry.tag == ConsoleTag.GANANCIA
    val isLoss = entry.tone == "LOSS" || entry.tag == ConsoleTag.PERDIDA
    val isTotalPos = entry.tone == "TOTAL_POS"
    val isTotalNeg = entry.tone == "TOTAL_NEG"

    val tagColor = when {
        isGain || isTotalPos -> PhosphorMint
        isLoss || isTotalNeg -> NeonCoral
        else -> Color(entry.tag.hex)
    }
    val bgColor = when {
        isTotalPos -> PhosphorMintContainer.copy(alpha = 0.65f)
        isTotalNeg -> NeonCoralContainer.copy(alpha = 0.65f)
        isGain -> PhosphorMint.copy(alpha = 0.08f)
        isLoss -> NeonCoral.copy(alpha = 0.08f)
        isTyping -> tagColor.copy(alpha = 0.12f)
        else -> CrtSurfaceElevated.copy(alpha = 0.72f)
    }
    val textColor = when {
        isGain || isTotalPos -> PhosphorMint
        isLoss || isTotalNeg || entry.tag == ConsoleTag.MUERTE || entry.tag == ConsoleTag.SECUESTRO -> NeonCoral
        else -> ParchmentText
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .border(
                width = 1.dp,
                color = if (isTotalPos || isTotalNeg || isTyping) tagColor.copy(alpha = 0.6f) else Color.Transparent,
                shape = RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 8.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .heightIn(min = 22.dp)
                .background(tagColor, RoundedCornerShape(2.dp))
        )
        Column(verticalArrangement = Arrangement.spacedBy(1.dp), modifier = Modifier.weight(1f)) {
            if (!isTotalPos && !isTotalNeg) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("[${entry.tag.prefix}]", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = tagColor)
                    Text(entry.author, fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = ParchmentText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("N${entry.nightNumber}", fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = DimSlateText)
                }
            }
            Text(
                text = overrideText ?: entry.text,
                fontFamily = FontFamily.Monospace,
                fontSize = if (isTotalPos || isTotalNeg) 12.sp else 11.5.sp,
                fontWeight = if (isTotalPos || isTotalNeg || isGain || isLoss) FontWeight.Bold else FontWeight.Normal,
                lineHeight = 15.5.sp,
                color = textColor
            )
        }
    }
}
