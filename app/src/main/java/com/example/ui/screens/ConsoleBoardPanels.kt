package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.components.CrtCard
import com.example.ui.components.VitalBar
import com.example.ui.theme.*

@Composable
fun ApocalypsePrologueOverlay(
    roomName: String,
    lockedRole: RoleId,
    isClient: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CrtCard(borderColor = NixieAmber, backgroundColor = CrtSurface) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "TRANSMISIÓN FM-86.0 · DÍA 1",
                    style = MaterialTheme.typography.labelSmall,
                    color = RadioCyan,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(lockedRole.accentHex).copy(alpha = 0.2f)
                ) {
                    Text(
                        "${lockedRole.displayName} (FIJA)",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(lockedRole.accentHex),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                "REFUGIO $roomName · EL DÍA QUE CAYÓ LA RED",
                style = MaterialTheme.typography.titleMedium,
                color = NixieAmber,
                fontWeight = FontWeight.Bold
            )
            GameCatalog.prologueSections.forEach { (heading, body) ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = heading,
                        style = MaterialTheme.typography.labelSmall,
                        color = RadioCyan,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodySmall,
                        color = ParchmentText,
                        lineHeight = 19.sp
                    )
                }
            }
            HorizontalDivider(color = CrtBorder)
            Text(
                "• 4 sobrevivientes encerrados · 12 clases únicas · 16 zonas externas × 5 niveles de riesgo · Heridas progresivas y crónicas nocturnas.",
                style = MaterialTheme.typography.labelSmall,
                color = PhosphorMint
            )
            Button(
                onClick = onDismiss,
                enabled = !isClient,
                colors = ButtonDefaults.buttonColors(containerColor = NixieAmber, contentColor = PureInk),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("dismiss_prologue_button")
            ) {
                Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    if (isClient) "ESPERANDO AL ANFITRIÓN..." else "ENTRAR AL BÚNKER (DÍA 1)",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun LiveSurvivorStatsStrip(
    me: SurvivorState?,
    avgAffinity: Int,
    modifier: Modifier = Modifier
) {
    if (me == null) return
    val medColor = Color(me.medicalStatus.hex)
    val affLabel = ConsoleTurnEngine.affinityLabel(avgAffinity)
    val affColor = when {
        avgAffinity <= ConsoleTurnEngine.CRITICAL_DISCORD_THRESHOLD -> NeonCoral
        avgAffinity < 0 -> NixieAmber
        avgAffinity >= 30 -> PhosphorMint
        else -> RadioCyan
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = CrtSurfaceElevated,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, CrtBorder, RoundedCornerShape(10.dp))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${me.name} (${me.gender.label.take(1)}) [${me.roleId.shortCode}] · ${me.medicalStatus.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = medColor,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Afinidad grupo: $affLabel ($avgAffinity)",
                    style = MaterialTheme.typography.labelSmall,
                    color = affColor,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
            if (me.medicalStatus != MedicalStatus.SANO) {
                val medNeeded = if (me.medicalStatus.needsAntibiotico()) "Antibiótico" else "Botiquín"
                val sevTag = if (me.woundSeverityTurns > 0) " (agravamiento Nv.${me.woundSeverityTurns + 1})" else ""
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = NeonCoralContainer.copy(alpha = 0.72f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, NeonCoral.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                ) {
                    Text(
                        text = "⚠ ${me.medicalStatus.label}$sevTag — Empeora cada turno sin $medNeeded.",
                        color = NeonCoral,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MiniStatPill("HP", "${me.hp}/${me.maxHp}", if (me.hp < me.maxHp * 0.4f) NeonCoral else PhosphorMint, Modifier.weight(1f))
                MiniStatPill("Ham", "${me.hunger}%", if (me.hunger < 35) NeonCoral else NixieAmber, Modifier.weight(1f))
                MiniStatPill("Sed", "${me.thirst}%", if (me.thirst < 35) NeonCoral else RadioCyan, Modifier.weight(1f))
                MiniStatPill("Est", "${me.stress}%", if (me.stress >= 70) NeonCoral else VhsViolet, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MiniStatPill(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(7.dp),
        color = CrtSurface,
        modifier = modifier.border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(7.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, color = MutedAshText, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text(value, color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
fun DayStageStepper(
    current: DayStage,
    eventResolved: Boolean,
    mainActionTaken: Boolean,
    onSelect: (DayStage) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CrtSurface)
            .border(1.dp, CrtBorder, RoundedCornerShape(12.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        DayStage.entries.forEach { stage ->
            val selected = stage == current
            val unlocked = when (stage) {
                DayStage.SITUACION -> true
                DayStage.ACCION -> eventResolved
                DayStage.CIERRE -> eventResolved && mainActionTaken
            }
            val done = when (stage) {
                DayStage.SITUACION -> eventResolved
                DayStage.ACCION -> mainActionTaken
                DayStage.CIERRE -> false
            }
            Surface(
                shape = RoundedCornerShape(9.dp),
                color = if (selected) NixieAmber else Color.Transparent,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .alpha(if (unlocked) 1f else 0.48f)
                    .clickable { onSelect(stage) }
                    .testTag("day_stage_${stage.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!unlocked) {
                        Icon(Icons.Default.Lock, contentDescription = "Bloqueado", tint = MutedAshText, modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(3.dp))
                    } else if (done && !selected) {
                        Icon(Icons.Default.Check, contentDescription = "Completado", tint = PhosphorMint, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(3.dp))
                    }
                    Text(
                        text = "${stage.step}. ${stage.label}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            selected -> PureInk
                            done -> PhosphorMint
                            else -> MutedAshText
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun TierSelectorRow(
    selectedTier: Int,
    onSelectTier: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tierColor = when (selectedTier) {
        1 -> PhosphorMint
        2 -> RadioCyan
        3 -> NixieAmber
        4 -> RadOchre
        else -> NeonCoral
    }
    val tierDesc = when (selectedTier) {
        1 -> "Nv.1 Exploración cauta: botín escaso (0.65×), daño mínimo."
        2 -> "Nv.2 Incursión tensa: botín estándar (0.97×), daño asegurado."
        3 -> "Nv.3 Asalto profundo: buen botín (1.44×), riesgo alto de infección."
        4 -> "Nv.4 Zona roja: botín pesado (2.15×), emboscadas y heridas graves."
        else -> "Nv.5 Infierno total: botín máximo (3.20×), peligro mortal."
    }
    CrtCard(borderColor = tierColor.copy(alpha = 0.65f), modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("DIFICULTAD DE EXPEDICIÓN", style = MaterialTheme.typography.labelSmall, color = tierColor, fontWeight = FontWeight.Bold)
            Text("NIVEL $selectedTier/5", style = MaterialTheme.typography.labelSmall, color = ParchmentText, fontWeight = FontWeight.Bold)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            (1..5).forEach { t ->
                val sel = selectedTier == t
                val c = when (t) {
                    1 -> PhosphorMint
                    2 -> RadioCyan
                    3 -> NixieAmber
                    4 -> RadOchre
                    else -> NeonCoral
                }
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = if (sel) c else CrtSurfaceElevated,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .border(1.dp, if (sel) c else c.copy(alpha = 0.45f), RoundedCornerShape(9.dp))
                        .clickable { onSelectTier(t) }
                        .testTag("explore_tier_$t")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            "Nv.$t",
                            color = if (sel) PureInk else c,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }
        Text(tierDesc, style = MaterialTheme.typography.labelSmall, color = MutedAshText)
    }
}

private data class SupplyTileSpec(
    val item: ResourceItemType,
    val shortName: String,
    val count: Int,
    val icon: ImageVector,
    val tint: Color
)

@Composable
fun CompactSupplyPanel(
    run: RunSnapshot,
    myId: String,
    reqTargetId: String?,
    onSelectTarget: (String?) -> Unit,
    onUseItem: (ResourceItemType) -> Unit,
    onRequestItem: (ResourceItemType, String?) -> Unit
) {
    val teammates = run.survivors.filter { it.id != myId && it.lifeStatus == LifeStatus.VIVO }
    val tiles = listOf(
        SupplyTileSpec(ResourceItemType.COMIDA, "Comida", run.food, Icons.Default.Restaurant, PhosphorMint),
        SupplyTileSpec(ResourceItemType.AGUA, "Agua", run.water, Icons.Default.WaterDrop, RadioCyan),
        SupplyTileSpec(ResourceItemType.BOTIQUIN, "Botiquín", run.medkits, Icons.Default.MedicalServices, PhosphorMint),
        SupplyTileSpec(ResourceItemType.ANTIBIOTICO, "Antibiótico", run.antibiotics, Icons.Default.Medication, NeonCoral),
        SupplyTileSpec(ResourceItemType.CALMANTE, "Casete/Calm", run.calmingItems, Icons.Default.MusicNote, VhsViolet)
    )

    CrtCard(borderColor = CrtBorder) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "SUMINISTROS · USAR O PEDIR (LIBRE)",
                style = MaterialTheme.typography.labelSmall,
                color = NixieAmber,
                fontWeight = FontWeight.Bold
            )
            Text(
                if (reqTargetId == null) "Pide a: Todos" else "Pide a: ${teammates.firstOrNull { it.id == reqTargetId }?.name ?: "?"}",
                style = MaterialTheme.typography.labelSmall,
                color = MutedAshText,
                maxLines = 1
            )
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                FilterChip(
                    selected = reqTargetId == null,
                    onClick = { onSelectTarget(null) },
                    label = { Text("Todos", maxLines = 1, fontSize = 11.sp) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
            items(teammates, key = { it.id }) { m ->
                FilterChip(
                    selected = reqTargetId == m.id,
                    onClick = { onSelectTarget(m.id) },
                    label = { Text(m.name.substringBefore(" "), maxLines = 1, fontSize = 11.sp) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }

        tiles.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { spec ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CrtSurfaceElevated,
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, spec.tint.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(spec.icon, contentDescription = spec.shortName, tint = spec.tint, modifier = Modifier.size(16.dp))
                                    Text(
                                        spec.shortName,
                                        color = ParchmentText,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    "×${spec.count}",
                                    color = if (spec.count > 0) spec.tint else NeonCoral,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Button(
                                    onClick = { onUseItem(spec.item) },
                                    enabled = spec.count > 0,
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = spec.tint,
                                        contentColor = PureInk,
                                        disabledContainerColor = CrtSurfaceHigh,
                                        disabledContentColor = DimSlateText
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("use_item_${spec.item.name.lowercase()}")
                                ) {
                                    Text("Usar", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { onRequestItem(spec.item, reqTargetId) },
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                                    border = BorderStroke(1.dp, NixieAmber.copy(alpha = 0.8f)),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("req_item_${spec.item.name.lowercase()}")
                                ) {
                                    Text("Pedir", fontSize = 11.sp, color = NixieAmber, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                        }
                    }
                }
                if (rowItems.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun InlineRequestCard(
    req: PendingRequest,
    myId: String,
    targetName: String,
    targetIsAi: Boolean,
    canRespond: Boolean,
    onRespond: (String, Boolean) -> Unit
) {
    val accent = if (req.kind == RequestKind.RESCATE_SECUESTRO) NeonCoral else NixieAmber
    val acceptedCount = req.acceptedIds.size
    val rejectedCount = req.rejectedIds.size
    CrtCard(
        borderColor = accent,
        backgroundColor = if (req.kind == RequestKind.RESCATE_SECUESTRO) NeonCoralContainer.copy(alpha = 0.85f) else NixieAmberContainer.copy(alpha = 0.85f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                if (req.kind == RequestKind.EXPEDICION_GRUPAL) "${req.kind.label} · Nv.${req.difficultyTier}" else req.kind.label,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (canRespond) "TU RESPUESTA" else "CONSULTANDO: $targetName",
                style = MaterialTheme.typography.labelSmall,
                color = if (canRespond) PhosphorMint else RadioCyan,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(req.title, color = ParchmentText, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
        Text(req.description, color = ParchmentText.copy(alpha = 0.88f), style = MaterialTheme.typography.bodySmall)
        if (acceptedCount > 0 || rejectedCount > 0) {
            Text(
                text = "Respuestas: $acceptedCount aceptan · $rejectedCount rechazan · ${req.candidateQueue.size} en cola",
                color = MutedAshText,
                style = MaterialTheme.typography.labelSmall
            )
        }
        if (req.riskText.isNotBlank()) {
            Text("Riesgo: ${req.riskText}", color = NeonCoral, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        }
        if (canRespond) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onRespond(req.id, true) },
                    colors = ButtonDefaults.buttonColors(containerColor = PhosphorMint, contentColor = PureInk),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("req_accept_${req.id}")
                ) {
                    Text(if (req.kind == RequestKind.EXPEDICION_GRUPAL) "UNIRSE (+AFIN)" else "ACEPTAR", fontWeight = FontWeight.Bold, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onRespond(req.id, false) },
                    border = BorderStroke(1.dp, NeonCoral),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("req_reject_${req.id}")
                ) {
                    Text("RECHAZAR", color = NeonCoral, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 2.dp)
            ) {
                if (targetIsAi) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        color = RadioCyan,
                        strokeWidth = 2.dp
                    )
                }
                Text(
                    text = if (targetIsAi) "Esperando respuesta de $targetName..." else "Esperando decisión de $targetName...",
                    color = RadioCyan,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun TacticalNightDeck(
    run: RunSnapshot,
    me: SurvivorState?,
    isMyTurn: Boolean,
    onNightAction: (NightAction) -> Unit
) {
    val nc = run.nightCombat
    val cooldown = me?.skillCooldownLeft ?: 0
    val energyCost = ConsoleTurnEngine.SKILL_ENERGY_COST
    val canSkill = isMyTurn && cooldown == 0 && run.energy >= energyCost
    val canShoot = isMyTurn && run.ammo >= 3

    CrtCard(borderColor = NeonCoral) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "RONDA ${nc.roundNumber} · ${nc.hordeSector}",
                color = NeonCoral,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                "${nc.hordeRemaining}/${nc.hordeInitial} infect.",
                color = ParchmentText,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelSmall
            )
        }
        VitalBar(
            label = if (nc.bossActive) "JEFE: ${nc.bossName}" else "HORDA EN BARRICADA",
            current = if (nc.bossActive) nc.bossHp else nc.hordeRemaining,
            max = if (nc.bossActive) nc.bossMaxHp else nc.hordeInitial,
            fillColor = NeonCoral
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MiniStatPill("Corredores", "${nc.runnersRemaining}", NeonCoral, Modifier.weight(1f))
            MiniStatPill("Caminantes", "${nc.shamblersRemaining}", NixieAmber, Modifier.weight(1f))
            MiniStatPill("Ácidos", "${nc.specialistsRemaining}", PhosphorMint, Modifier.weight(1f))
            MiniStatPill("Brecha", "${nc.breachPressure}%", RadioCyan, Modifier.weight(1f))
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NightActionButton(
                title = "DISPARAR",
                subtitle = "-3 mun (${run.ammo})",
                icon = Icons.Default.GppGood,
                enabled = canShoot,
                containerColor = NixieAmber,
                onClick = { onNightAction(NightAction.DISPARAR) },
                modifier = Modifier.weight(1f).testTag("night_action_disparar")
            )
            NightActionButton(
                title = "CUERPO",
                subtitle = "0 mun · mordida",
                icon = Icons.Default.Hardware,
                enabled = isMyTurn,
                containerColor = NeonCoral,
                onClick = { onNightAction(NightAction.CUERPO) },
                modifier = Modifier.weight(1f).testTag("night_action_cuerpo")
            )
        }

        val skillSub = when {
            cooldown > 0 -> "Recarga: $cooldown ronda(s)"
            run.energy < energyCost -> "Falta energía ($energyCost req.)"
            else -> "LISTA · -$energyCost en · CD ${me?.roleId?.skillCooldownTurns ?: 3}r"
        }
        NightActionButton(
            title = me?.roleId?.activeSkillName ?: "HABILIDAD",
            subtitle = skillSub,
            icon = Icons.Default.AutoAwesome,
            enabled = canSkill,
            containerColor = PhosphorMint,
            onClick = { onNightAction(NightAction.HABILIDAD) },
            modifier = Modifier.fillMaxWidth().testTag("night_action_habilidad")
        )

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(
                onClick = { onNightAction(NightAction.CURAR) },
                enabled = isMyTurn && run.medkits > 0,
                contentPadding = PaddingValues(horizontal = 4.dp),
                border = BorderStroke(1.dp, if (run.medkits > 0) PhosphorMint else CrtBorder),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("night_action_curar")
            ) {
                Text("Bot ${run.medkits}", fontSize = 11.sp, color = if (run.medkits > 0) PhosphorMint else DimSlateText, fontWeight = FontWeight.Bold, maxLines = 1)
            }
            OutlinedButton(
                onClick = { onNightAction(NightAction.ANTIBIOTICO) },
                enabled = isMyTurn && run.antibiotics > 0,
                contentPadding = PaddingValues(horizontal = 4.dp),
                border = BorderStroke(1.dp, if (run.antibiotics > 0) NeonCoral else CrtBorder),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("night_action_antibiotico")
            ) {
                Text("Ant ${run.antibiotics}", fontSize = 11.sp, color = if (run.antibiotics > 0) NeonCoral else DimSlateText, fontWeight = FontWeight.Bold, maxLines = 1)
            }
            OutlinedButton(
                onClick = { onNightAction(NightAction.REPARAR) },
                enabled = isMyTurn && run.sharedScrap >= 10,
                contentPadding = PaddingValues(horizontal = 4.dp),
                border = BorderStroke(1.dp, if (run.sharedScrap >= 10) RadOchre else CrtBorder),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("night_action_reparar")
            ) {
                Text("Reparar", fontSize = 11.sp, color = if (run.sharedScrap >= 10) RadOchre else DimSlateText, fontWeight = FontWeight.Bold, maxLines = 1)
            }
            OutlinedButton(
                onClick = { onNightAction(NightAction.CUBRIR) },
                enabled = isMyTurn,
                contentPadding = PaddingValues(horizontal = 4.dp),
                border = BorderStroke(1.dp, RadioCyan.copy(alpha = 0.8f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("night_action_cubrir")
            ) {
                Text("Cubrir", fontSize = 11.sp, color = RadioCyan, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }
}

@Composable
private fun NightActionButton(
    title: String,
    subtitle: String,
    icon: ImageVector,
    enabled: Boolean,
    containerColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = PureInk,
            disabledContainerColor = CrtSurfaceHigh,
            disabledContentColor = MutedAshText
        ),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
        modifier = modifier.heightIn(min = 52.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Column(horizontalAlignment = Alignment.Start) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
