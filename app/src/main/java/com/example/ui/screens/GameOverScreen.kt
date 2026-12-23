package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.CrtCard
import com.example.ui.components.StaticBunkerBackdrop
import com.example.ui.theme.*
import com.example.vm.GameUiState

@Composable
fun GameOverScreen(
    state: GameUiState,
    onOpenEquipment: () -> Unit,
    onRestartNight1: () -> Unit,
    onReturnTitle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val run = state.run
    val prof = state.profile
    val night = run?.nightNumber ?: prof.bestNight
    val isVictory = run?.runVictory50 == true

    Box(modifier = modifier.fillMaxSize()) {
        StaticBunkerBackdrop(useBunkerArt = !isVictory, modifier = Modifier.fillMaxSize())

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
                text = if (isVictory) "¡CAMPAÑA SUPERADA!" else "FIN DE CAMPAÑA",
                style = MaterialTheme.typography.labelLarge,
                color = if (isVictory) PhosphorMint else NeonCoral,
                letterSpacing = 2.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = run?.endTitle?.ifBlank { "NOCHE $night / 50" } ?: "NOCHE $night / 50",
                style = MaterialTheme.typography.headlineMedium,
                color = ParchmentText,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = run?.endSummary.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = MutedAshText
            )

            CrtCard(borderColor = if (isVictory) PhosphorMint else NixieAmber) {
                Text("PROGRESO PERMANENTE CONSERVADO", style = MaterialTheme.typography.labelMedium, color = PhosphorMint, fontWeight = FontWeight.Bold)
                Text("Nivel: Nv.${prof.level} · Puntos libres: ${prof.statPoints}", color = ParchmentText, style = MaterialTheme.typography.bodySmall)
                Text("Noche alcanzada: $night/50 (Récord N.${prof.bestNight})", color = NixieAmber, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                Text("Armas halladas: ${prof.ownedWeapons.size} · Armaduras: ${prof.ownedArmors.size}", color = ParchmentText, style = MaterialTheme.typography.bodySmall)
                Text("Mascota: ${prof.ownedPet?.let { "${it.customName} (Nv.${it.level} ${it.rarity.label})" } ?: "Aún sin mascota"}", color = PhosphorMint, style = MaterialTheme.typography.bodySmall)
                Text("Bajas campaña: ${run?.totalRunKills ?: 0} · Rescates: ${run?.totalRescues ?: 0} · Muertes: ${run?.totalDeaths ?: 0}", color = MutedAshText, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = onRestartNight1,
                colors = ButtonDefaults.buttonColors(containerColor = NixieAmber, contentColor = PureInk),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("gameover_restart_button")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("REINICIAR NOCHE 1 CON MI EQUIPO", fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = onOpenEquipment,
                border = BorderStroke(1.dp, PhosphorMint),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("gameover_equipment_button")
            ) {
                Icon(Icons.Default.Checkroom, contentDescription = null, tint = PhosphorMint)
                Spacer(Modifier.width(8.dp))
                Text("REVISAR EQUIPAMIENTO Y FUSIONES", color = PhosphorMint, fontWeight = FontWeight.Bold)
            }

            TextButton(
                onClick = onReturnTitle,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("gameover_title_button")
            ) {
                Icon(Icons.Default.Home, contentDescription = null, tint = ParchmentText)
                Spacer(Modifier.width(8.dp))
                Text("VOLVER A PORTADA", color = ParchmentText, fontWeight = FontWeight.Bold)
            }
        }
    }
}
