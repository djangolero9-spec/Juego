package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.AnimatedSceneBackdrop
import com.example.ui.components.CrtCard
import com.example.ui.theme.*
import com.example.vm.GameUiState

@Composable
fun GameOverScreen(
    state: GameUiState,
    onOpenProfile: () -> Unit,
    onRestartNight1: () -> Unit,
    onReturnTitle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val run = state.run
    val prof = state.profile
    val nightReached = run?.nightNumber ?: prof.bestNight
    val isVictory = run?.runVictory50 == true

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedSceneBackdrop(
            backdropId = if (isVictory) "title" else "wasteland",
            crtIntensity = 0.65f,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .widthIn(max = 580.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (isVictory) "¡SEÑAL LIBERADA!" else "REFUGIO CAÍDO",
                style = MaterialTheme.typography.labelLarge,
                color = if (isVictory) PhosphorMint else NeonCoral,
                letterSpacing = 2.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = run?.gameOverTitle?.ifBlank { "NOCHE $nightReached / 50" } ?: "NOCHE $nightReached / 50",
                style = MaterialTheme.typography.headlineMedium,
                color = ParchmentText,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = run?.gameOverSummary?.ifBlank {
                    "La partida vuelve a la Noche 1, pero CONSERVAS todo tu progreso personal para volver más fuerte."
                } ?: "",
                style = MaterialTheme.typography.bodyMedium,
                color = MutedAshText
            )

            CrtCard(borderColor = if (isVictory) PhosphorMint else NixieAmber) {
                Text(
                    text = "PROGRESO PERMANENTE CONSERVADO",
                    style = MaterialTheme.typography.labelMedium,
                    color = PhosphorMint,
                    fontWeight = FontWeight.Bold
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Nivel actual", color = MutedAshText)
                    Text("Nv.${prof.level} (${prof.statPoints} pts libres)", color = ParchmentText, fontWeight = FontWeight.Bold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Noche alcanzada", color = MutedAshText)
                    Text("N.$nightReached / 50 (Récord N.${prof.bestNight})", color = NixieAmber, fontWeight = FontWeight.Bold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Bajas esta partida / total", color = MutedAshText)
                    Text("${run?.totalRunKills ?: 0} / ${prof.totalKills}", color = ParchmentText, fontWeight = FontWeight.Bold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Chatarra personal", color = MutedAshText)
                    Text("${prof.personalScrap}", color = RadOchre, fontWeight = FontWeight.Bold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Armas / Equipo / Cintas", color = MutedAshText)
                    Text("${prof.unlockedWeapons.size} / ${prof.unlockedGear.size} / ${prof.unlockedTapes.size}", color = PhosphorMint, fontWeight = FontWeight.Bold)
                }
            }

            Button(
                onClick = onRestartNight1,
                colors = ButtonDefaults.buttonColors(containerColor = NixieAmber, contentColor = PureInk),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("gameover_restart_button")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("REINICIAR NOCHE 1 CON MI PERFIL", fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = onOpenProfile,
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, PhosphorMint),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("gameover_profile_button")
            ) {
                Icon(Icons.Default.Shield, contentDescription = null, tint = PhosphorMint)
                Spacer(Modifier.width(8.dp))
                Text("MEJORAR STATS, ARMAS Y MASCOTA", color = PhosphorMint, fontWeight = FontWeight.Bold)
            }

            TextButton(
                onClick = onReturnTitle,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("gameover_title_button")
            ) {
                Icon(Icons.Default.Home, contentDescription = null, tint = ParchmentText)
                Spacer(Modifier.width(8.dp))
                Text("VOLVER A PORTADA", color = ParchmentText, fontWeight = FontWeight.Bold)
            }
        }
    }
}
