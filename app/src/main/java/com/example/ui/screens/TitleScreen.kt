package com.example.ui.screens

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
import com.example.ui.components.AnimatedSceneBackdrop
import com.example.ui.components.AudioToggleRow
import com.example.ui.theme.*
import com.example.vm.GameUiState

@Composable
fun TitleScreen(
    state: GameUiState,
    onContinueRun: () -> Unit,
    onPlaySolo: () -> Unit,
    onHostWifi: () -> Unit,
    onJoinWifi: () -> Unit,
    onOpenProfile: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleVoice: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prof = state.profile
    val saved = state.savedRunSummary
    val roleColor = Color(prof.roleId.accentHex)

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedSceneBackdrop(
            backdropId = "title",
            crtIntensity = 0.50f,
            modifier = Modifier.fillMaxSize(),
            contentDescription = "Frecuencia Cero 1986"
        )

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
                    color = CrtSurface.copy(alpha = 0.85f),
                    modifier = Modifier.border(1.dp, PhosphorMint, RoundedCornerShape(8.dp))
                ) {
                    Text(
                        text = "CANAL 86.0 FM · 50 NOCHES",
                        style = MaterialTheme.typography.labelSmall,
                        color = PhosphorMint,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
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

            Spacer(Modifier.height(24.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    text = "Supervivencia zombie retropunk · Cooperativo Wi-Fi hasta 4 jugadores",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedAshText
                )
            }

            Spacer(Modifier.height(20.dp))

            // Player profile summary card
            Surface(
                onClick = onOpenProfile,
                shape = RoundedCornerShape(14.dp),
                color = CrtSurface.copy(alpha = 0.90f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, roleColor.copy(alpha = 0.8f), RoundedCornerShape(14.dp))
                    .testTag("title_profile_card")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = roleColor.copy(alpha = 0.18f),
                        modifier = Modifier
                            .size(48.dp)
                            .border(1.dp, roleColor, RoundedCornerShape(10.dp))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = prof.roleId.shortCode,
                                style = MaterialTheme.typography.titleMedium,
                                color = roleColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${prof.alias} · Nv.${prof.level}",
                            style = MaterialTheme.typography.titleSmall,
                            color = ParchmentText,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${prof.roleId.displayName} · ${prof.petId.displayName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedAshText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Récord N.${prof.bestNight}/50 · ${prof.personalScrap} chatarra · ${prof.statPoints} pts",
                            style = MaterialTheme.typography.labelSmall,
                            color = PhosphorMint
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = "Abrir perfil y armería",
                        tint = NixieAmber
                    )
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
                        Text(
                            text = "CONTINUAR NOCHE ${saved.nightNumber}/50",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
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
                    Icon(Icons.Default.Person, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("NUEVA PARTIDA SOLO", fontWeight = FontWeight.Bold)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onHostWifi,
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, PhosphorMint),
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
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, NixieAmber),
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
                    onClick = onOpenProfile,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_profile_button")
                ) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = ParchmentText, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("MI PERFIL, 10 ROLES, MASCOTAS Y ARMERÍA", color = ParchmentText, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
