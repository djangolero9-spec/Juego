package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GameCatalog
import com.example.ui.components.AudioToggleRow
import com.example.ui.components.StaticBunkerBackdrop
import com.example.ui.theme.*
import com.example.vm.GameUiState

@Composable
fun TitleScreen(
    state: GameUiState,
    onContinueRun: () -> Unit,
    onPlaySolo: () -> Unit,
    onHostOnline: () -> Unit,
    onJoinOnline: () -> Unit,
    onHostWifi: () -> Unit,
    onJoinWifi: () -> Unit,
    onOpenEquipment: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleVoice: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prof = state.profile
    val saved = state.savedRunSummary
    val roleColor = Color(prof.roleId.accentHex)
    val eqW = prof.ownedWeapons.firstOrNull { it.weaponId == prof.equippedWeaponId } ?: prof.ownedWeapons.firstOrNull()
    val wName = eqW?.let { GameCatalog.weaponById(it.weaponId).name } ?: "Sin arma"

    Box(modifier = modifier.fillMaxSize()) {
        StaticBunkerBackdrop(
            customResId = R.drawable.img_scene_title,
            artAlpha = 0.52f,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .widthIn(max = 600.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CrtSurface.copy(alpha = 0.85f),
                    modifier = Modifier.border(1.dp, PhosphorMint.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                ) {
                    Text(
                        text = "REFUGIO 1986 · 50 NOCHES",
                        style = MaterialTheme.typography.labelSmall,
                        color = PhosphorMint,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                AudioToggleRow(
                    soundEnabled = state.soundEnabled,
                    voiceEnabled = state.voiceEnabled,
                    onToggleSound = onToggleSound,
                    onToggleVoice = onToggleVoice
                )
            }

            Spacer(Modifier.height(18.dp))

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "CANAL FM-86.0",
                    style = MaterialTheme.typography.labelSmall,
                    color = RadioCyan,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )
                Text(
                    text = "FRECUENCIA",
                    style = MaterialTheme.typography.displayMedium,
                    color = NixieAmber,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )
                Text(
                    text = "CERO",
                    style = MaterialTheme.typography.displayLarge,
                    color = ParchmentText,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 8.sp
                )
                Text(
                    text = "8 sobrevivientes en un búnker fijo. Consola narrativa en vivo, rescates, botín y defensa nocturna por turnos.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ParchmentText.copy(alpha = 0.85f)
                )
            }

            Spacer(Modifier.height(18.dp))

            // Luminous Survivor Dossier Card
            Surface(
                onClick = onOpenEquipment,
                shape = RoundedCornerShape(16.dp),
                color = CrtSurface.copy(alpha = 0.90f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, roleColor.copy(alpha = 0.8f), RoundedCornerShape(16.dp))
                    .testTag("title_equipment_card")
            ) {
                Row(
                    modifier = Modifier
                        .background(
                            Brush.horizontalGradient(
                                0f to roleColor.copy(alpha = 0.14f),
                                0.6f to Color.Transparent
                            )
                        )
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = roleColor.copy(alpha = 0.2f),
                        modifier = Modifier
                            .size(50.dp)
                            .border(1.dp, roleColor, RoundedCornerShape(12.dp))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(prof.roleId.shortCode, color = roleColor, fontWeight = FontWeight.Bold)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "${prof.alias} · Nv.${prof.level}",
                            color = ParchmentText,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "$wName ${eqW?.let { "★".repeat(it.qualityStars) } ?: ""} · ${prof.ownedPet?.customName ?: "Sin mascota"}",
                            color = MutedAshText,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "Récord N.${prof.bestNight}/50 · ${prof.personalScrap} chatarra · ${prof.statPoints} pts",
                            color = PhosphorMint,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    Icon(Icons.Default.Checkroom, contentDescription = "Abrir equipamiento", tint = NixieAmber)
                }
            }

            Spacer(Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (saved != null) {
                    Button(
                        onClick = onContinueRun,
                        colors = ButtonDefaults.buttonColors(containerColor = PhosphorMint, contentColor = PureInk),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("continue_run_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("CONTINUAR NOCHE ${saved.nightNumber}/50", fontWeight = FontWeight.Bold)
                    }
                }

                Button(
                    onClick = onPlaySolo,
                    colors = ButtonDefaults.buttonColors(containerColor = NixieAmber, contentColor = PureInk),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("play_solo_button")
                ) {
                    Icon(Icons.Default.Terminal, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("NUEVA PARTIDA (SOLO + 7)", fontWeight = FontWeight.Bold)
                }

                // Online Cloud Rooms (Free Internet Multiplayer!)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CrtSurface.copy(alpha = 0.88f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, RadioCyan.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Public, contentDescription = null, tint = RadioCyan, modifier = Modifier.size(16.dp))
                            Text(
                                "SALAS POR INTERNET (GRATIS · CÓDIGO)",
                                color = RadioCyan,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onHostOnline,
                                colors = ButtonDefaults.buttonColors(containerColor = RadioCyan, contentColor = PureInk),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("host_online_button")
                            ) {
                                Text("CREAR SALA", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onJoinOnline,
                                border = BorderStroke(1.dp, RadioCyan),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("join_online_button")
                            ) {
                                Text("ENTRAR CÓDIGO", color = RadioCyan, fontWeight = FontWeight.Bold, maxLines = 1, fontSize = 12.sp)
                            }
                        }
                    }
                }

                // Local Wi-Fi LAN option kept for offline play
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onHostWifi,
                        border = BorderStroke(1.dp, PhosphorMint.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("host_wifi_button")
                    ) {
                        Icon(Icons.Default.Wifi, contentDescription = null, tint = PhosphorMint, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("WI-FI CREAR", color = PhosphorMint, fontWeight = FontWeight.Bold, maxLines = 1, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = onJoinWifi,
                        border = BorderStroke(1.dp, NixieAmber.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("join_wifi_button")
                    ) {
                        Icon(Icons.Default.Sensors, contentDescription = null, tint = NixieAmber, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("WI-FI UNIRSE", color = NixieAmber, fontWeight = FontWeight.Bold, maxLines = 1, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
