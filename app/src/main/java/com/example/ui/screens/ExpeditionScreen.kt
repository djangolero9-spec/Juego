package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.TacticalExpeditionEngine.TacticalAction
import com.example.ui.components.CrtCard
import com.example.ui.components.ResourceChip
import com.example.ui.components.VitalBar
import com.example.ui.theme.*
import com.example.vm.GameUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpeditionScreen(
    state: GameUiState,
    onAction: (TacticalAction) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val run = state.run ?: return
    val ex = run.expedition
    val me = run.fighters.firstOrNull { it.id == state.profile.playerId } ?: run.fighters.firstOrNull()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = CrtVoid,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CrtSurface),
                title = {
                    Column {
                        Text(ex.zoneName.ifBlank { "EXPEDICIÓN" }, style = MaterialTheme.typography.titleMedium, color = NixieAmber, fontWeight = FontWeight.Bold)
                        Text(
                            if (ex.soloMode) "Lobo solitario · Botín ×2" else "Expedición de escuadrón",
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
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ResourceChip(Icons.Default.GppGood, "Munición", "MUN ${ex.ammoLeft}", NixieAmber, Modifier.weight(1f))
                ResourceChip(
                    Icons.Default.VolumeUp,
                    "Ruido",
                    "RUIDO ${ex.noise}%",
                    if (ex.noise >= 70) NeonCoral else PhosphorMint,
                    Modifier.weight(1f)
                )
            }

            if (ex.noise >= 70 && !ex.finished) {
                Text(
                    "⚠ ¡RUIDO ALTO! Si llega a 75% aparecerán refuerzos corredores.",
                    color = NeonCoral,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            me?.let {
                VitalBar(
                    label = "${it.name}${if (ex.playerInCover) " · EN COBERTURA" else ""}",
                    current = it.hp,
                    max = it.maxHp,
                    fillColor = if (it.hp < it.maxHp * 0.35f) NeonCoral else PhosphorMint
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (ex.finished) {
                    item {
                        CrtCard(borderColor = if (ex.won) PhosphorMint else NeonCoral) {
                            Text(
                                text = if (ex.won) "¡EXPEDICIÓN COMPLETADA!" else "RETIRADA DE EMERGENCIA",
                                color = if (ex.won) PhosphorMint else NeonCoral,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Botín: +${ex.lootScrap} chatarra · +${ex.lootFood} com · +${ex.lootWater} agua · +${ex.lootAmmo} mun · +${ex.lootXp} XP",
                                color = NixieAmber,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                            Button(
                                onClick = onClose,
                                colors = ButtonDefaults.buttonColors(containerColor = PhosphorMint, contentColor = PureInk),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("exp_return_shelter_button")
                            ) {
                                Text("VOLVER AL REFUGIO", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    items(ex.enemies) { e ->
                        CrtCard(borderColor = if (e.inCover) RadOchre else NeonCoral.copy(alpha = 0.65f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "${e.kind.label}${if (e.inCover) " [CUBIERTO]" else ""}",
                                    color = ParchmentText,
                                    fontWeight = FontWeight.Bold
                                )
                                Text("Daño ${e.dmg}", color = NeonCoral, style = MaterialTheme.typography.labelSmall)
                            }
                            VitalBar("HP", e.hp, e.maxHp, NeonCoral)
                        }
                    }
                }

                item {
                    CrtCard {
                        Text("REGISTRO TÁCTICO", style = MaterialTheme.typography.labelSmall, color = MutedAshText, fontWeight = FontWeight.Bold)
                        ex.battleLog.take(6).forEach { line ->
                            Text("• $line", color = ParchmentText, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            if (!ex.finished) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onAction(TacticalAction.SHOOT) },
                            enabled = ex.ammoLeft > 0,
                            colors = ButtonDefaults.buttonColors(containerColor = NixieAmber, contentColor = PureInk),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("exp_shoot_button")
                        ) {
                            Text("DISPARAR", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        Button(
                            onClick = { onAction(TacticalAction.SILENT_STRIKE) },
                            colors = ButtonDefaults.buttonColors(containerColor = PhosphorMint, contentColor = PureInk),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("exp_silent_button")
                        ) {
                            Text("SIGILO", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onAction(TacticalAction.COVER) },
                            border = BorderStroke(1.dp, PhosphorMint),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("exp_cover_button")
                        ) {
                            Text("CUBRIR", color = PhosphorMint, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onAction(TacticalAction.SKILL) },
                            border = BorderStroke(1.dp, RadOchre),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("exp_skill_button")
                        ) {
                            Text("HABILIDAD", color = RadOchre, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onAction(TacticalAction.EXTRACT) },
                            border = BorderStroke(1.dp, NeonCoral),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("exp_extract_button")
                        ) {
                            Text("EXTRAER", color = NeonCoral, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }
        }
    }
}
