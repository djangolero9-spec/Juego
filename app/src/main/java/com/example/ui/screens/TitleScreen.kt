package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
        StaticBunkerBackdrop(useBunkerArt = true, modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .widthIn(max = 600.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = CrtSurface,
                    modifier = Modifier.border(1.dp, PhosphorMint, RoundedCornerShape(8.dp))
                ) {
                    Text(
                        text = "BÚNKER FIJO · 8 SOBREVIVIENTES · 50 NOCHES",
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

            Spacer(Modifier.height(22.dp))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "FRECUENCIA",
                    style = MaterialTheme.typography.displayMedium,
                    color = NixieAmber,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.sp
                )
                Text(
                    text = "CERO",
                    style = MaterialTheme.typography.displayLarge,
                    color = ParchmentText,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 8.sp
                )
                Text(
                    text = "Consola táctica por turnos · Sin animaciones · Peticiones, rescates y combate por consola (Wi-Fi local gratis)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedAshText
                )
            }

            Spacer(Modifier.height(20.dp))

            Surface(
                onClick = onOpenEquipment,
                shape = RoundedCornerShape(14.dp),
                color = CrtSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, roleColor, RoundedCornerShape(14.dp))
                    .testTag("title_equipment_card")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = roleColor.copy(alpha = 0.16f),
                        modifier = Modifier
                            .size(48.dp)
                            .border(1.dp, roleColor, RoundedCornerShape(10.dp))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(prof.roleId.shortCode, color = roleColor, fontWeight = FontWeight.Bold)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${prof.alias} · Nv.${prof.level}", color = ParchmentText, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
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

            Spacer(Modifier.height(16.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (saved != null) {
                    Button(
                        onClick = onContinueRun,
                        colors = ButtonDefaults.buttonColors(containerColor = PhosphorMint, contentColor = PureInk),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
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
                    Text("NUEVA PARTIDA (1 + 7 IA)", fontWeight = FontWeight.Bold)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onHostWifi,
                        border = BorderStroke(1.dp, PhosphorMint),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("host_wifi_button")
                    ) {
                        Icon(Icons.Default.Wifi, contentDescription = null, tint = PhosphorMint, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("CREAR WI-FI", color = PhosphorMint, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onJoinWifi,
                        border = BorderStroke(1.dp, NixieAmber),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("join_wifi_button")
                    ) {
                        Icon(Icons.Default.Sensors, contentDescription = null, tint = NixieAmber, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("UNIRSE", color = NixieAmber, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }

                TextButton(
                    onClick = onOpenEquipment,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_equipment_button")
                ) {
                    Icon(Icons.Default.Checkroom, contentDescription = null, tint = ParchmentText, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("EQUIPAMIENTO (6 RANURAS), STATS Y MASCOTA", color = ParchmentText, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
