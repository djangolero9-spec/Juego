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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
                    "FM-86 · 1986",
                    style = MaterialTheme.typography.labelSmall,
                    color = RadioCyan,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(lockedRole.accentHex).copy(alpha = 0.2f)
                ) {
                    Text(
                        lockedRole.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(lockedRole.accentHex),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Text(
                "REFUGIO $roomName · DESTELLO NUCLEAR",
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
                "4 sobrevivientes · 8 zonas × 3 niveles · Combate táctico desde 120m",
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
    val affText = shortAffinityWord(avgAffinity)
    val affColor = affinityColor(avgAffinity)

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
                    text = "${me.name} · ${me.roleId.displayName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = medColor,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = affColor.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "$affText ($avgAffinity)",
                        style = MaterialTheme.typography.labelSmall,
                        color = affColor,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            if (me.medicalStatus != MedicalStatus.SANO) {
                val medNeeded = if (me.medicalStatus.needsAntibiotico()) "Antibiótico" else "Botiquín"
                val sevTag = if (me.woundSeverityTurns > 0) " (Nv.${me.woundSeverityTurns + 1})" else ""
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = NeonCoralContainer.copy(alpha = 0.72f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, NeonCoral.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                ) {
                    Text(
                        text = "${me.medicalStatus.label}$sevTag — Empeora cada turno sin $medNeeded.",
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
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                MiniStatPill("HP", "${me.hp}/${me.maxHp}", if (me.hp < me.maxHp * 0.4f) NeonCoral else PhosphorMint, Modifier.weight(1.15f))
                MiniStatPill("RES", "${me.defense}", RadioCyan, Modifier.weight(0.75f))
                MiniStatPill("Ham", "${me.hunger}%", if (me.hunger < 35) NeonCoral else NixieAmber, Modifier.weight(0.85f))
                MiniStatPill("Sed", "${me.thirst}%", if (me.thirst < 35) NeonCoral else RadioCyan, Modifier.weight(0.85f))
                MiniStatPill("Rad", "${me.radiationSv}Sv", if (me.radiationSv >= 60) NeonCoral else PhosphorMint, Modifier.weight(0.95f))
            }
        }
    }
}

@Composable
fun MiniStatPill(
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
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, color = MutedAshText, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            Spacer(Modifier.width(2.dp))
            Text(value, color = color, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
        }
    }
}

fun shortAffinityWord(score: Int): String = when {
    score >= 45 -> "Leal"
    score >= 15 -> "Cordial"
    score > ConsoleTurnEngine.CRITICAL_DISCORD_THRESHOLD -> if (score >= 0) "Neutral" else "Tenso"
    score > -65 -> "Hostil"
    else -> "Saboteador"
}

fun affinityColor(score: Int): Color = when {
    score <= ConsoleTurnEngine.CRITICAL_DISCORD_THRESHOLD -> NeonCoral
    score < 0 -> NixieAmber
    score >= 30 -> PhosphorMint
    else -> RadioCyan
}

@Composable
fun FloatingPanelHeader(
    title: String,
    accent: Color,
    onClose: () -> Unit,
    extraActionLabel: String? = null,
    onExtraAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        OutlinedButton(
            onClick = onClose,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.7f)),
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("floating_panel_back")
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Atrás", tint = accent, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Atrás", color = accent, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, softWrap = false)
        }
        Text(
            text = title,
            color = ParchmentText,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (extraActionLabel != null && onExtraAction != null) {
            TextButton(
                onClick = onExtraAction,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(extraActionLabel, color = RadioCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }
        }
    }
}

private fun zoneIcon(zone: ExpeditionZoneState): ImageVector = when (zone.id) {
    "residencial" -> Icons.Default.Home
    "tienda_ropa" -> Icons.Default.Checkroom
    "supermercado" -> Icons.Default.ShoppingCart
    "clinica_dental", "farmacia", "ambulancias", "hospital" -> Icons.Default.LocalHospital
    "tienda_mascotas" -> Icons.Default.Pets
    "potabilizadora" -> Icons.Default.WaterDrop
    "ferreteria", "subestacion" -> Icons.Default.Build
    "musica_cine", "torre_radio" -> Icons.Default.Radio
    "metro" -> Icons.Default.Train
    "tienda_militar", "base_militar" -> Icons.Default.MilitaryTech
    "bomberos" -> Icons.Default.LocalFireDepartment
    "armeria", "comisaria" -> Icons.Default.Security
    else -> Icons.Default.Explore
}

private fun tierColor(tier: Int): Color = when (tier) {
    1 -> PhosphorMint
    2 -> NixieAmber
    else -> NeonCoral
}

private fun tierSubtitle(tier: Int): String = when (tier) {
    1 -> "Fácil · Enemigos lentos · Ideal para abastecerse"
    2 -> "Difícil · Más botín y munición · Riesgo de heridas"
    else -> "Extremo · Enemigos rápidos · Máximo botín y rareza"
}

@Composable
fun FloatingExplorePanel(
    selectedTier: Int,
    tierPicked: Boolean,
    canExplore: Boolean,
    onSelectTier: (Int) -> Unit,
    onResetTier: () -> Unit,
    onExploreSolo: (String, Int) -> Unit,
    onInviteGroup: (String, Int) -> Unit,
    onClose: () -> Unit
) {
    val activeColor = tierColor(selectedTier)
    CrtCard(borderColor = activeColor.copy(alpha = 0.7f)) {
        FloatingPanelHeader(
            title = if (!tierPicked) "ELIGE NIVEL DE RIESGO" else "ZONAS · NIVEL $selectedTier",
            accent = activeColor,
            onClose = onClose,
            extraActionLabel = if (tierPicked) "Cambiar Nv." else null,
            onExtraAction = if (tierPicked) onResetTier else null
        )

        if (!tierPicked) {
            Text(
                "Primero elige la dificultad. A mayor nivel, mejores armas, ropa y botín, pero más enemigos.",
                color = MutedAshText,
                style = MaterialTheme.typography.bodySmall
            )
            (1..3).forEach { tier ->
                val c = tierColor(tier)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = c.copy(alpha = 0.14f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 58.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.5.dp, c.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                        .clickable { onSelectTier(tier) }
                        .testTag("explore_tier_$tier")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = c
                        ) {
                            Text(
                                "Nv.$tier",
                                color = PureInk,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when (tier) {
                                    1 -> "Fácil"
                                    2 -> "Difícil"
                                    else -> "Extremo"
                                },
                                color = c,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(tierSubtitle(tier), color = ParchmentText, style = MaterialTheme.typography.labelSmall)
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = c)
                    }
                }
            }
        } else {
            GameCatalog.expeditionZones.forEach { zone ->
                val zc = tierColor(zone.danger.coerceIn(1, 3))
                val primaryLootBadge = when (zone.id) {
                    "supermercado" -> "SOLO COMIDA Y AGUA"
                    "hospital" -> "SOLO BOTIQUINES"
                    "farmacia" -> "SOLO YODO Y ANTIBIÓTICOS"
                    "tienda_mascotas" -> "ALIM. MASCOTA + RESCATE"
                    "armeria" -> "SOLO MUNICIÓN Y ARMAS"
                    "tienda_ropa" -> "SOLO ROPA Y CHATARRA"
                    "residencial" -> "MIXTA CIVIL"
                    else -> "MIXTA MILITAR"
                }
                val lootBadges = listOf(primaryLootBadge)

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CrtSurfaceElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, zc.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = zc.copy(alpha = 0.18f),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(zoneIcon(zone), contentDescription = zone.name, tint = zc, modifier = Modifier.size(20.dp))
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    zone.name,
                                    color = ParchmentText,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${zone.lootTheme.label} · Base ${"★".repeat(zone.danger)}",
                                    color = zc,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Text(zone.desc, color = MutedAshText, style = MaterialTheme.typography.bodySmall)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            items(lootBadges) { tag ->
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = RadioCyan.copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        tag,
                                        color = RadioCyan,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onExploreSolo(zone.id, selectedTier) },
                                enabled = canExplore,
                                colors = ButtonDefaults.buttonColors(containerColor = NixieAmber, contentColor = PureInk),
                                shape = RoundedCornerShape(9.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("explore_solo_${zone.id}")
                            ) {
                                Text("SOLO", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, softWrap = false)
                            }
                            OutlinedButton(
                                onClick = { onInviteGroup(zone.id, selectedTier) },
                                enabled = canExplore,
                                border = BorderStroke(1.dp, if (canExplore) PhosphorMint else CrtBorder),
                                shape = RoundedCornerShape(9.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("explore_group_${zone.id}")
                            ) {
                                Text("GRUPAL", color = if (canExplore) PhosphorMint else DimSlateText, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class SupplyTileSpec(
    val item: ResourceItemType,
    val shortName: String,
    val count: Int,
    val icon: ImageVector,
    val tint: Color,
    val canUseDirectly: Boolean = true
)

@Composable
fun FloatingSuppliesPanel(
    run: RunSnapshot,
    myId: String,
    reqTargetId: String?,
    onSelectTarget: (String?) -> Unit,
    onUseItem: (ResourceItemType) -> Unit,
    onRequestItem: (ResourceItemType, String?) -> Unit,
    onClose: () -> Unit
) {
    val teammates = run.survivors.filter { it.id != myId && it.lifeStatus == LifeStatus.VIVO }
    val me = run.survivors.firstOrNull { it.id == myId }
    // Every single supply has a DISTINCT icon & color!
    val tiles = listOf(
        SupplyTileSpec(ResourceItemType.COMIDA, "Comida", run.food, Icons.Default.Restaurant, PhosphorMint),
        SupplyTileSpec(ResourceItemType.AGUA, "Agua", run.water, Icons.Default.WaterDrop, RadioCyan),
        SupplyTileSpec(ResourceItemType.BOTIQUIN, "Botiquín", run.medkits, Icons.Default.MedicalServices, PhosphorMint),
        SupplyTileSpec(ResourceItemType.ANTIBIOTICO, "Antibiótico", run.antibiotics, Icons.Default.Medication, NeonCoral),
        SupplyTileSpec(ResourceItemType.PASTILLAS_YODO, "Yodo", run.iodineTablets, Icons.Default.Science, NixieAmber),
        SupplyTileSpec(ResourceItemType.ALIMENTO_MASCOTA, "Alim. Masc.", run.petFood, Icons.Default.Pets, VhsViolet),
        SupplyTileSpec(ResourceItemType.MUNICION, "Munición", me?.ammo ?: run.ammo, Icons.Default.GpsFixed, NixieAmber, canUseDirectly = false)
    )

    CrtCard(borderColor = RadioCyan.copy(alpha = 0.7f)) {
        FloatingPanelHeader(
            title = "SUMINISTROS · USAR O PEDIR",
            accent = RadioCyan,
            onClose = onClose
        )

        Text(
            text = if (reqTargetId == null) "Pedir a: Todos los compañeros vivos"
            else "Pedir a: ${teammates.firstOrNull { it.id == reqTargetId }?.name ?: "?"}",
            style = MaterialTheme.typography.labelSmall,
            color = MutedAshText
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                FilterChip(
                    selected = reqTargetId == null,
                    onClick = { onSelectTarget(null) },
                    label = { Text("Todos", maxLines = 1, softWrap = false, fontSize = 11.sp) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
            items(teammates, key = { it.id }) { m ->
                FilterChip(
                    selected = reqTargetId == m.id,
                    onClick = { onSelectTarget(m.id) },
                    label = { Text(m.name.substringBefore(" "), maxLines = 1, softWrap = false, fontSize = 11.sp) },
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
                            .border(1.dp, spec.tint.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(spec.icon, contentDescription = spec.shortName, tint = spec.tint, modifier = Modifier.size(18.dp))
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
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (spec.canUseDirectly) {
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
                                        Text("Usar", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                    }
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
                                    Text(if (spec.canUseDirectly) "Pedir" else "Pedir (+4)", fontSize = 11.sp, color = NixieAmber, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                }
                if (rowItems.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun FloatingRefugioPanel(
    run: RunSnapshot,
    me: SurvivorState?,
    isMyTurn: Boolean,
    canTakeMainAction: Boolean,
    onUpgradeRoom: (String) -> Unit,
    onRepairBarricade: () -> Unit,
    onClose: () -> Unit
) {
    CrtCard(borderColor = PhosphorMint.copy(alpha = 0.7f)) {
        FloatingPanelHeader(
            title = "REFUGIO Y COMPAÑEROS",
            accent = PhosphorMint,
            onClose = onClose
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "SALAS DEL BÚNKER (${run.sharedScrap} CH disponibles)",
                style = MaterialTheme.typography.labelSmall,
                color = NixieAmber,
                fontWeight = FontWeight.Bold
            )
            OutlinedButton(
                onClick = onRepairBarricade,
                enabled = canTakeMainAction && run.sharedScrap >= 8,
                border = BorderStroke(1.dp, if (canTakeMainAction && run.sharedScrap >= 8) RadOchre else CrtBorder),
                contentPadding = PaddingValues(horizontal = 10.dp),
                modifier = Modifier.heightIn(min = 48.dp).testTag("refugio_repair_button")
            ) {
                Text("Reparar (-8 CH)", color = if (canTakeMainAction && run.sharedScrap >= 8) RadOchre else DimSlateText, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }
        }

        run.rooms.forEach { room ->
            val cost = ConsoleTurnEngine.roomUpgradeCost(room, me)
            val canUpgrade = isMyTurn && canTakeMainAction && room.level < room.maxLevel && run.sharedScrap >= cost
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CrtSurfaceElevated,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, CrtBorder, RoundedCornerShape(10.dp))
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "${room.name} · Nv.${room.level}/${room.maxLevel}",
                            color = ParchmentText,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(room.desc, color = MutedAshText, style = MaterialTheme.typography.labelSmall)
                    }
                    Button(
                        onClick = { onUpgradeRoom(room.id) },
                        enabled = canUpgrade,
                        colors = ButtonDefaults.buttonColors(containerColor = PhosphorMint, contentColor = PureInk),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("upgrade_room_${room.id}")
                    ) {
                        Text(if (room.level >= room.maxLevel) "MAX" else "$cost CH", fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1, softWrap = false)
                    }
                }
            }
        }

        HorizontalDivider(color = CrtBorder)
        Text(
            "SOBREVIVIENTES (${run.livingSurvivors().size}/${GameCatalog.TOTAL_SURVIVORS} vivos)",
            style = MaterialTheme.typography.labelSmall,
            color = PhosphorMint,
            fontWeight = FontWeight.Bold
        )
        run.survivors.forEach { s ->
            val pairAff = if (me != null && s.id != me.id) ConsoleTurnEngine.getAffinity(run, me.id, s.id) else null
            val relColor = pairAff?.let { affinityColor(it) } ?: RadioCyan
            val relWord = pairAff?.let { shortAffinityWord(it) }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CrtSurfaceElevated,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, if (s.lifeStatus == LifeStatus.VIVO) Color(s.roleId.accentHex).copy(alpha = 0.45f) else NeonCoral.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${s.name} · ${s.roleId.displayName}",
                            color = Color(s.roleId.accentHex),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(6.dp))
                        if (relWord != null && pairAff != null) {
                            Surface(shape = RoundedCornerShape(6.dp), color = relColor.copy(alpha = 0.18f)) {
                                Text(
                                    "$relWord ($pairAff)",
                                    color = relColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        } else {
                            Text(
                                if (s.id == me?.id) "TÚ" else s.lifeStatus.label,
                                color = if (s.lifeStatus == LifeStatus.VIVO) PhosphorMint else NeonCoral,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        "Nv.${s.level} · HP ${s.hp}/${s.maxHp} · Mun ${s.ammo} · RES ${s.defense} · Rad ${s.radiationSv}Sv · ${s.medicalStatus.label}",
                        color = ParchmentText,
                        style = MaterialTheme.typography.labelSmall
                    )
                    Text(
                        "Principal: ${s.weaponName} · Sec: ${s.secondaryWeaponName}",
                        color = MutedAshText,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun FloatingActionsPanel(
    canTakeMainAction: Boolean,
    scrap: Int,
    onRest: () -> Unit,
    onGuard: () -> Unit,
    onRepair: () -> Unit,
    onOpenExplore: () -> Unit,
    onOpenSupplies: () -> Unit,
    onOpenRefugio: () -> Unit,
    onClose: () -> Unit
) {
    CrtCard(borderColor = NixieAmber.copy(alpha = 0.7f)) {
        FloatingPanelHeader(
            title = "ACCIONES DEL DÍA",
            accent = NixieAmber,
            onClose = onClose
        )
        Text(
            if (canTakeMainAction) "Elige 1 acción principal para completar tu turno."
            else "Ya usaste tu acción principal. Puedes usar suministros o terminar el turno.",
            color = MutedAshText,
            style = MaterialTheme.typography.bodySmall
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onRest,
                enabled = canTakeMainAction,
                colors = ButtonDefaults.buttonColors(containerColor = PhosphorMint, contentColor = PureInk),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).heightIn(min = 52.dp).testTag("action_rest_button")
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Descansar", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                    Text("+HP · -Rad", fontSize = 10.sp, maxLines = 1)
                }
            }
            Button(
                onClick = onGuard,
                enabled = canTakeMainAction,
                colors = ButtonDefaults.buttonColors(containerColor = RadioCyan, contentColor = PureInk),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).heightIn(min = 52.dp).testTag("action_guard_button")
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Guardia", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                    Text("+Barricada", fontSize = 10.sp, maxLines = 1)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onRepair,
                enabled = canTakeMainAction && scrap >= 8,
                border = BorderStroke(1.dp, if (canTakeMainAction && scrap >= 8) RadOchre else CrtBorder),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).heightIn(min = 50.dp).testTag("action_repair_button")
            ) {
                Text("Reforzar (-8 CH)", color = if (canTakeMainAction && scrap >= 8) RadOchre else DimSlateText, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
            }
            OutlinedButton(
                onClick = onOpenExplore,
                enabled = canTakeMainAction,
                border = BorderStroke(1.dp, if (canTakeMainAction) NixieAmber else CrtBorder),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).heightIn(min = 50.dp)
            ) {
                Text("Ir a Explorar", color = if (canTakeMainAction) NixieAmber else DimSlateText, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onOpenSupplies,
                border = BorderStroke(1.dp, RadioCyan.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) {
                Text("Suministros", color = RadioCyan, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
            }
            OutlinedButton(
                onClick = onOpenRefugio,
                border = BorderStroke(1.dp, PhosphorMint.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) {
                Text("Refugio", color = PhosphorMint, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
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
                    Text(if (req.kind == RequestKind.EXPEDICION_GRUPAL) "UNIRSE" else "ACEPTAR", fontWeight = FontWeight.Bold, maxLines = 1)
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
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), color = RadioCyan, strokeWidth = 2.dp)
                }
                Text(
                    text = "Esperando decisión de $targetName...",
                    color = RadioCyan,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun UnifiedCombatDeck(
    run: RunSnapshot,
    me: SurvivorState?,
    isExpedition: Boolean,
    isMyTurn: Boolean,
    onCombatAction: (NightAction) -> Unit,
    onRetreatExpedition: () -> Unit = {}
) {
    val ec = run.expeditionCombat
    val nc = run.nightCombat
    val closestDist = if (isExpedition) ec.closestEnemyDistance() else nc.closestEnemyDistance()
    val roundNum = if (isExpedition) ec.roundNumber else nc.roundNumber
    val remaining = if (isExpedition) ec.enemiesRemaining else nc.hordeRemaining
    val initial = if (isExpedition) ec.enemiesInitial else nc.hordeInitial
    val runners = if (isExpedition) ec.runnersRemaining else nc.runnersRemaining
    val shamblers = if (isExpedition) ec.shamblersRemaining else nc.shamblersRemaining
    val specialists = if (isExpedition) ec.specialistsRemaining else nc.specialistsRemaining
    val runDist = if (isExpedition) ec.runnersDistance else nc.runnersDistance
    val shambDist = if (isExpedition) ec.shamblersDistance else nc.shamblersDistance
    val specDist = if (isExpedition) ec.specialistsDistance else nc.specialistsDistance
    val specLabel = if (isExpedition) ec.specialistLabel.take(6) else "Ácidos"
    val title = if (isExpedition) "EXPEDICIÓN · ${ec.zoneName.uppercase()} (Nv.${ec.difficultyTier})" else "ASEDIO NOCTURNO · ${nc.hordeSector.uppercase()}"
    val distLabel = if (closestDist == 0) (if (isExpedition) "CONTACTO" else "PORTÓN") else "${closestDist}m"
    val myAmmo = me?.ammo ?: run.ammo
    val canMelee = isMyTurn && closestDist <= 30

    val cooldown = me?.skillCooldownLeft ?: 0
    val canSkill = isMyTurn && cooldown == 0 && myAmmo >= 3
    val canShoot = isMyTurn && myAmmo >= 1
    val primaryName = me?.weaponName ?: "Arma Principal"
    val secondaryName = me?.secondaryWeaponName ?: "Arma Secundaria"

    CrtCard(borderColor = if (isExpedition) NixieAmber else NeonCoral) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "RONDA $roundNum · $title",
                color = if (isExpedition) NixieAmber else NeonCoral,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(6.dp))
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = if (closestDist == 0) NeonCoralContainer else RadioCyan.copy(alpha = 0.2f)
            ) {
                Text(
                    distLabel,
                    color = if (closestDist == 0) NeonCoral else RadioCyan,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        VitalBar(
            label = if (!isExpedition && nc.bossActive) "JEFE: ${nc.bossName}" else "HOSTILES RESTANTES",
            current = if (!isExpedition && nc.bossActive) nc.bossHp else remaining,
            max = if (!isExpedition && nc.bossActive) nc.bossMaxHp else initial.coerceAtLeast(1),
            fillColor = if (isExpedition) NixieAmber else NeonCoral
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            MiniStatPill(
                "Cor",
                if (runners > 0) "$runners·${if (runDist == 0) "0m" else "${runDist}m"}" else "0",
                NeonCoral,
                Modifier.weight(1f)
            )
            MiniStatPill(
                "Cam",
                if (shamblers > 0) "$shamblers·${if (shambDist == 0) "0m" else "${shambDist}m"}" else "0",
                NixieAmber,
                Modifier.weight(1f)
            )
            MiniStatPill(
                specLabel,
                if (specialists > 0) "$specialists·${if (specDist == 0) "0m" else "${specDist}m"}" else "0",
                PhosphorMint,
                Modifier.weight(1f)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CombatActionButton(
                title = "DISPARAR",
                subtitle = if (myAmmo < 1) "Sin Munición (0)" else "$primaryName · -1 Munición ($myAmmo)",
                icon = Icons.Default.GpsFixed,
                enabled = canShoot,
                containerColor = NixieAmber,
                onClick = { onCombatAction(NightAction.DISPARAR) },
                modifier = Modifier.weight(1f).testTag("combat_action_disparar")
            )
            CombatActionButton(
                title = "GOLPEAR",
                subtitle = if (closestDist > 30) "Lejos (${closestDist}m · ≤30m)" else "$secondaryName · 0 Munición",
                icon = Icons.Default.Hardware,
                enabled = canMelee,
                containerColor = NeonCoral,
                onClick = { onCombatAction(NightAction.CUERPO) },
                modifier = Modifier.weight(1f).testTag("combat_action_golpear")
            )
        }

        val skillSub = when {
            cooldown > 0 -> "Recarga: $cooldown ronda(s)"
            myAmmo < 3 -> "Requiere 3 Munición (tienes $myAmmo)"
            else -> "-3 Munición · CD ${me?.roleId?.skillCooldownTurns ?: 2}t"
        }
        CombatActionButton(
            title = me?.roleId?.activeSkillName ?: "HABILIDAD",
            subtitle = skillSub,
            icon = Icons.Default.AutoAwesome,
            enabled = canSkill,
            containerColor = PhosphorMint,
            onClick = { onCombatAction(NightAction.HABILIDAD) },
            modifier = Modifier.fillMaxWidth().testTag("combat_action_habilidad")
        )

        if (isExpedition) {
            Text(
                "Curarse en expedición es GRATIS (no consume tu turno de ataque).",
                color = PhosphorMint,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            OutlinedButton(
                onClick = { onCombatAction(NightAction.CURAR) },
                enabled = isMyTurn && run.medkits > 0,
                contentPadding = PaddingValues(horizontal = 3.dp),
                border = BorderStroke(1.dp, if (run.medkits > 0) PhosphorMint else CrtBorder),
                shape = RoundedCornerShape(9.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("combat_action_curar")
            ) {
                Text("Bot ${run.medkits}", fontSize = 10.sp, color = if (run.medkits > 0) PhosphorMint else DimSlateText, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }
            OutlinedButton(
                onClick = { onCombatAction(NightAction.ANTIBIOTICO) },
                enabled = isMyTurn && run.antibiotics > 0,
                contentPadding = PaddingValues(horizontal = 3.dp),
                border = BorderStroke(1.dp, if (run.antibiotics > 0) NeonCoral else CrtBorder),
                shape = RoundedCornerShape(9.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("combat_action_antibiotico")
            ) {
                Text("Ant ${run.antibiotics}", fontSize = 10.sp, color = if (run.antibiotics > 0) NeonCoral else DimSlateText, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }
            OutlinedButton(
                onClick = { onCombatAction(NightAction.PASTILLAS_YODO) },
                enabled = isMyTurn && run.iodineTablets > 0,
                contentPadding = PaddingValues(horizontal = 3.dp),
                border = BorderStroke(1.dp, if (run.iodineTablets > 0) NixieAmber else CrtBorder),
                shape = RoundedCornerShape(9.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("combat_action_yodo")
            ) {
                Text("Yod ${run.iodineTablets}", fontSize = 10.sp, color = if (run.iodineTablets > 0) NixieAmber else DimSlateText, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }
            if (!isExpedition) {
                OutlinedButton(
                    onClick = { onCombatAction(NightAction.REPARAR) },
                    enabled = isMyTurn && run.sharedScrap >= 10,
                    contentPadding = PaddingValues(horizontal = 3.dp),
                    border = BorderStroke(1.dp, if (run.sharedScrap >= 10) RadOchre else CrtBorder),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("combat_action_reparar")
                ) {
                    Text("Reparar", fontSize = 10.sp, color = if (run.sharedScrap >= 10) RadOchre else DimSlateText, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                }
            }
            OutlinedButton(
                onClick = { onCombatAction(NightAction.CUBRIR) },
                enabled = isMyTurn,
                contentPadding = PaddingValues(horizontal = 3.dp),
                border = BorderStroke(1.dp, RadioCyan.copy(alpha = 0.8f)),
                shape = RoundedCornerShape(9.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("combat_action_cubrir")
            ) {
                Text("Cubrir", fontSize = 10.sp, color = RadioCyan, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }
        }

        if (isExpedition) {
            OutlinedButton(
                onClick = onRetreatExpedition,
                enabled = isMyTurn,
                border = BorderStroke(1.dp, NeonCoral.copy(alpha = 0.85f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("combat_action_retreat")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = NeonCoral, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("RETIRARSE (SALVAR LA VIDA · 0 BOTÍN)", color = NeonCoral, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
private fun CombatActionButton(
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
        modifier = modifier.heightIn(min = 54.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Column(horizontalAlignment = Alignment.Start) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
