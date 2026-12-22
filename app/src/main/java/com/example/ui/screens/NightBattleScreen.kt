package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.components.AudioToggleRow
import com.example.ui.components.VitalBar
import com.example.ui.theme.*
import com.example.vm.GameUiState
import kotlin.math.sin

@Composable
fun NightBattleScreen(
    state: GameUiState,
    onActivateSkill: () -> Unit,
    onOrderChange: (SquadOrder) -> Unit,
    onRepair: () -> Unit,
    onRevive: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleVoice: () -> Unit,
    modifier: Modifier = Modifier
) {
    val run = state.run ?: return
    val b = run.battle
    val me = run.fighters.firstOrNull { it.id == state.profile.playerId } ?: run.fighters.firstOrNull()
    val boss = b.enemies.firstOrNull { it.kind.isBoss }
    val aliveCount = b.enemies.size + b.enemiesRemainingToSpawn
    val canRevive = run.fighters.any { it.isDowned } && run.medkits > 0
    val canRepair = run.sharedScrap >= 8 && b.barricadeHp < b.barricadeMaxHp

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CrtVoid)
            .systemBarsPadding()
    ) {
        // Top HUD
        Surface(color = CrtSurface, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "NOCHE ${b.nightNumber}/50 · ${b.weather.label.uppercase()}",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (boss != null) NeonCoral else NixieAmber,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Restantes: $aliveCount · Bajas: ${b.killsThisNight} · Chatarra: ${run.sharedScrap} · Botiquín: ${run.medkits}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedAshText,
                            maxLines = 1
                        )
                    }
                    AudioToggleRow(
                        soundEnabled = state.soundEnabled,
                        voiceEnabled = state.voiceEnabled,
                        onToggleSound = onToggleSound,
                        onToggleVoice = onToggleVoice
                    )
                }

                VitalBar(
                    label = "BARRICADA",
                    current = b.barricadeHp,
                    max = b.barricadeMaxHp,
                    fillColor = if (b.barricadeHp < b.barricadeMaxHp * 0.3f) NeonCoral else PhosphorMint
                )

                if (boss != null) {
                    VitalBar(
                        label = boss.kind.label,
                        current = boss.hp.coerceAtLeast(0),
                        max = boss.maxHp,
                        fillColor = NeonCoral
                    )
                }
            }
        }

        // 2.5D Side-view automatic siege battlefield (Dead Ahead / Dead Age style)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            BattlefieldCanvas(
                fighters = run.fighters,
                battle = b,
                modifier = Modifier.fillMaxSize()
            )

            // Floating status banner
            if (b.statusBanner.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = CrtSurface.copy(alpha = 0.85f),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp)
                        .border(1.dp, NixieAmber.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                ) {
                    Text(
                        text = b.statusBanner,
                        style = MaterialTheme.typography.labelSmall,
                        color = NixieAmber,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Active buffs pills
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (b.turretTimer > 0f) BuffPill("TORRETA ${b.turretTimer.toInt()}s", NixieAmber)
                if (b.smokeTimer > 0f) BuffPill("HUMO ${b.smokeTimer.toInt()}s", PhosphorMint)
                if (b.hasteTimer > 0f) BuffPill("FURIA ${b.hasteTimer.toInt()}s", RadOchre)
                if (b.empTimer > 0f) BuffPill("PEM ${b.empTimer.toInt()}s", Color(0xFF6BC5FF))
            }

            // Live character quote bubble
            val activeQuote = me?.lastQuote.orEmpty()
            if (activeQuote.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CrtVoid.copy(alpha = 0.78f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .widthIn(max = 220.dp)
                        .border(1.dp, Color(me?.roleId?.accentHex ?: 0xFF4EF0A8L).copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                ) {
                    Text(
                        text = "«$activeQuote»",
                        style = MaterialTheme.typography.labelSmall,
                        color = ParchmentText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
            }

            // Compact damage / heal floating badges positioned in Compose for crisp typography
            b.floatingTexts.takeLast(6).forEach { ft ->
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val xOff = (maxWidth * ft.xPos.coerceIn(0.05f, 0.92f))
                    val yOff = (maxHeight * ft.yLane.coerceIn(0.10f, 0.85f))
                    Text(
                        text = ft.text,
                        color = when {
                            ft.isHeal -> PhosphorMint
                            ft.isCrit -> RadOchre
                            else -> NeonCoral
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = if (ft.isCrit) 16.sp else 12.sp,
                        modifier = Modifier.offset(x = xOff, y = yOff)
                    )
                }
            }
        }

        // Bottom Tactical Command Dock (NO manual movement!)
        Surface(color = CrtSurface, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Role Active Skill + Repair + Revive
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val cd = me?.skillCooldownLeft ?: 0f
                    val cdMax = (me?.skillCooldownMax ?: 12f).coerceAtLeast(1f)
                    val ready = cd <= 0f && me?.isDead == false && me.isDowned == false
                    Button(
                        onClick = onActivateSkill,
                        enabled = ready,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (ready) PhosphorMint else CrtSurfaceElevated,
                            contentColor = if (ready) PureInk else MutedAshText
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1.7f)
                            .height(50.dp)
                            .testTag("battle_skill_button")
                    ) {
                        Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (ready) (me?.roleId?.activeSkillName ?: "HABILIDAD") else "${cd.toInt() + 1}s (${((1f - cd / cdMax) * 100).toInt()}%)",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = onRepair,
                        enabled = canRepair,
                        border = BorderStroke(1.dp, if (canRepair) RadOchre else CrtBorder),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(0.95f)
                            .height(50.dp)
                            .testTag("battle_repair_button")
                    ) {
                        Text("REP", color = if (canRepair) RadOchre else DimSlateText, fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = onRevive,
                        enabled = canRevive,
                        border = BorderStroke(1.dp, if (canRevive) NeonCoral else CrtBorder),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(0.95f)
                            .height(50.dp)
                            .testTag("battle_revive_button")
                    ) {
                        Text("REV", color = if (canRevive) NeonCoral else DimSlateText, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }

                // 3 Squad Orders
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SquadOrder.entries.forEach { order ->
                        val selected = b.order == order
                        FilterChip(
                            selected = selected,
                            onClick = { onOrderChange(order) },
                            label = {
                                Text(
                                    text = order.label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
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
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("battle_order_${order.name.lowercase()}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BuffPill(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = CrtVoid.copy(alpha = 0.85f),
        modifier = Modifier.border(1.dp, color, RoundedCornerShape(6.dp))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun BattlefieldCanvas(
    fighters: List<SquadFighterState>,
    battle: AutoBattleState,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val t = battle.elapsedSec

        // 1. 1980s retropunk night sky gradient
        val skyColorTop = when (battle.weather) {
            WeatherType.TORMENTA_RAD -> Color(0xFF142419)
            WeatherType.APAGON -> Color(0xFF060708)
            else -> Color(0xFF10101D)
        }
        val skyColorHorizon = when (battle.weather) {
            WeatherType.TORMENTA_RAD -> Color(0xFF28462A)
            WeatherType.LLUVIA_ACIDA -> Color(0xFF22362B)
            WeatherType.NIEBLA_DENSA -> Color(0xFF2D393B)
            WeatherType.APAGON -> Color(0xFF121619)
            else -> Color(0xFF331D34)
        }
        drawRect(
            brush = Brush.verticalGradient(0f to skyColorTop, 0.56f to skyColorHorizon, 1f to CrtVoid)
        )

        // Retro city skyline silhouette + neon sign glints
        val buildingHeights = listOf(0.28f, 0.36f, 0.22f, 0.42f, 0.29f, 0.38f, 0.24f, 0.34f, 0.27f)
        val bw = w / buildingHeights.size
        buildingHeights.forEachIndexed { i, bh ->
            val bx = i * bw
            val topY = h * (0.56f - bh)
            drawRect(Color(0xFF0C0F14), Offset(bx, topY), Size(bw + 2f, h * bh))
            if (i % 2 == 0) {
                drawRect(
                    color = (if (i % 4 == 0) NeonCoral else PhosphorMint).copy(alpha = 0.28f),
                    topLeft = Offset(bx + bw * 0.25f, topY + 14f),
                    size = Size(bw * 0.5f, 4f)
                )
            }
        }

        // Asphalt street lanes
        val roadTop = h * 0.52f
        drawRect(
            brush = Brush.verticalGradient(0f to Color(0xFF1A1E22), 1f to Color(0xFF0C0F11)),
            topLeft = Offset(0f, roadTop),
            size = Size(w, h - roadTop)
        )
        // Dashed road markings
        var dx = 0f
        while (dx < w) {
            drawRect(RadOchre.copy(alpha = 0.35f), Offset(dx, h * 0.72f), Size(32f, 4f))
            dx += 58f
        }

        // Shelter wall on the left
        drawRect(Color(0xFF1E2629), Offset(0f, h * 0.28f), Size(w * 0.13f, h * 0.72f))
        // Glowing shelter window
        drawRect(NixieAmber.copy(alpha = 0.32f), Offset(w * 0.02f, h * 0.36f), Size(w * 0.07f, h * 0.09f))

        // Barricade at x = 0.23
        val barX = w * 0.21f
        val barRatio = if (battle.barricadeMaxHp > 0) battle.barricadeHp.toFloat() / battle.barricadeMaxHp else 0f
        val barColor = when {
            barRatio <= 0f -> DimSlateText.copy(alpha = 0.25f)
            barRatio < 0.35f -> NeonCoral
            else -> NixieAmberDim
        }
        drawRoundRect(barColor, Offset(barX, h * 0.34f), Size(w * 0.032f, h * 0.60f), CornerRadius(6f, 6f))
        // Hazard stripes on barricade
        if (barRatio > 0f) {
            var sy = h * 0.38f
            while (sy < h * 0.88f) {
                drawRect(CrtVoid.copy(alpha = 0.55f), Offset(barX + 2f, sy), Size(w * 0.024f, 8f))
                sy += 24f
            }
        }

        // Automated Turret when active
        if (battle.turretTimer > 0f) {
            val tx = barX + w * 0.015f
            val ty = h * 0.32f
            drawCircle(NixieAmber, radius = 10f, center = Offset(tx, ty))
            drawLine(PhosphorMint, Offset(tx, ty), Offset(tx + 24f, ty), strokeWidth = 5f)
        }

        // 2. Squad Fighters + Pets on the left defending the barricade
        fighters.forEachIndexed { idx, f ->
            val fx = w * (0.09f + (idx % 2) * 0.065f)
            val lane = 0.42f + idx * 0.13f
            val fy = h * lane
            val roleColor = if (f.isDead) DimSlateText else if (f.isDowned) NeonCoral else Color(f.roleId.accentHex)

            // Fighter body silhouette
            drawRoundRect(
                color = roleColor,
                topLeft = Offset(fx - 10f, fy - 18f),
                size = Size(20f, 34f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            // Head
            drawCircle(ParchmentText.copy(alpha = if (f.isDead) 0.3f else 0.9f), radius = 8f, center = Offset(fx, fy - 24f))
            // Muzzle flash on attack
            if (f.attackAnim > 0.4f && !f.isDead && !f.isDowned) {
                val endX = fx + (if (f.isShotgun) 55f else 90f)
                drawLine(NixieAmber.copy(alpha = f.attackAnim), Offset(fx + 14f, fy - 4f), Offset(endX, fy - 4f), strokeWidth = if (f.isShotgun) 6f else 3f)
                drawCircle(RadOchre.copy(alpha = 0.85f), radius = 7f, center = Offset(fx + 16f, fy - 4f))
            }
            // Mini HP bar above fighter
            val hpPct = if (f.maxHp > 0) (f.hp.toFloat() / f.maxHp).coerceIn(0f, 1f) else 0f
            drawRect(CrtVoid, Offset(fx - 14f, fy - 38f), Size(28f, 4f))
            drawRect(roleColor, Offset(fx - 14f, fy - 38f), Size(28f * hpPct, 4f))

            // Pet companion bouncing nearby
            val petY = fy + 10f + sin(t * 5f + idx) * 3f
            drawCircle(Color(f.petId.accentHex), radius = 6f, center = Offset(fx + 18f, petY))
        }

        // 3. Approaching Enemies (zombies, runners, brutes, acid spitters, raiders, bosses!)
        battle.enemies.forEach { e ->
            val ex = w * e.xPos.coerceIn(0.20f, 1.04f)
            val ey = h * (0.40f + e.yLane * 0.50f)
            val scale = when {
                e.kind.isBoss -> 2.0f
                e.kind == EnemyKind.BRUTO -> 1.45f
                e.kind == EnemyKind.CORREDOR -> 0.88f
                else -> 1.0f
            }
            val bodyColor = when {
                e.hitFlash > 0f -> ParchmentText
                e.kind.isBoss -> NeonCoral
                e.kind == EnemyKind.ACIDO -> PhosphorMint
                e.kind == EnemyKind.ASALTANTE -> RadOchre
                e.kind == EnemyKind.BRUTO -> Color(0xFF9C55FF)
                e.kind == EnemyKind.CORREDOR -> Color(0xFFFF884D)
                else -> Color(0xFF6B8E78)
            }
            val bwEnemy = 20f * scale
            val bhEnemy = 34f * scale
            val wobble = if (e.stunTimer > 0f) 0f else sin(t * 8f + ex * 0.05f).toFloat() * 2.5f

            drawRoundRect(
                color = bodyColor,
                topLeft = Offset(ex - bwEnemy / 2f, ey - bhEnemy / 2f + wobble),
                size = Size(bwEnemy, bhEnemy),
                cornerRadius = CornerRadius(6f * scale, 6f * scale)
            )
            drawCircle(
                color = bodyColor.copy(alpha = 0.9f),
                radius = 7.5f * scale,
                center = Offset(ex, ey - bhEnemy / 2f - 5f * scale + wobble)
            )
            // Glowing eyes
            drawCircle(
                color = if (e.kind.isBoss) RadOchre else NeonCoral,
                radius = 2f * scale,
                center = Offset(ex - 2.5f * scale, ey - bhEnemy / 2f - 6f * scale + wobble)
            )
            // Enemy HP bar
            val ePct = if (e.maxHp > 0) (e.hp.toFloat() / e.maxHp).coerceIn(0f, 1f) else 0f
            val barW = 28f * scale
            drawRect(CrtVoid, Offset(ex - barW / 2f, ey - bhEnemy / 2f - 18f * scale), Size(barW, 4f))
            drawRect(NeonCoral, Offset(ex - barW / 2f, ey - bhEnemy / 2f - 18f * scale), Size(barW * ePct, 4f))
        }

        // 4. Active skill atmospheric effects (smoke / EMP)
        if (battle.smokeTimer > 0f) {
            drawRect(PhosphorMint.copy(alpha = 0.14f), Offset(0f, 0f), Size(w * 0.36f, h))
        }
        if (battle.empTimer > 0f) {
            drawRect(Color(0xFF6BC5FF).copy(alpha = 0.10f), Offset(0f, 0f), Size(w, h))
        }

        // 5. Dynamic Weather Overlays
        when (battle.weather) {
            WeatherType.LLUVIA_ACIDA -> {
                for (i in 0..28) {
                    val rx = ((i * 73f + t * 240f) % w)
                    val ry = ((i * 53f + t * 420f) % h)
                    drawLine(PhosphorMint.copy(alpha = 0.32f), Offset(rx, ry), Offset(rx - 8f, ry + 18f), strokeWidth = 2f)
                }
            }
            WeatherType.NIEBLA_DENSA -> {
                drawRect(Color(0xFF9EB0AC).copy(alpha = 0.22f), Offset(0f, 0f), Size(w, h))
            }
            WeatherType.APAGON -> {
                drawRect(Color.Black.copy(alpha = 0.42f), Offset(0f, 0f), Size(w, h))
                val cone = Path().apply {
                    moveTo(barX, h * 0.36f)
                    lineTo(w * 0.78f, h * 0.22f)
                    lineTo(w * 0.78f, h * 0.90f)
                    lineTo(barX, h * 0.56f)
                    close()
                }
                drawPath(cone, color = NixieAmber.copy(alpha = 0.13f))
            }
            WeatherType.TORMENTA_RAD -> {
                if ((t * 4f).toInt() % 13 == 0) {
                    drawRect(PhosphorMint.copy(alpha = 0.18f), Offset(0f, 0f), Size(w, h))
                }
            }
            WeatherType.DESPEJADO -> Unit
        }
    }
}
