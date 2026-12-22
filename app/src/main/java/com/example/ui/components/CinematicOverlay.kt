package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.vm.CinematicState

@Composable
fun CinematicOverlay(
    cinematic: CinematicState,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = if (cinematic.isNightfall) NeonCoral else PhosphorMint
    val roleColor = Color(cinematic.speakerRole.accentHex)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CrtVoid)
    ) {
        AnimatedSceneBackdrop(
            backdropId = cinematic.backdropId,
            crtIntensity = 0.55f,
            modifier = Modifier.fillMaxSize(),
            contentDescription = cinematic.title
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to CrtVoid.copy(alpha = 0.55f),
                        0.45f to CrtVoid.copy(alpha = 0.35f),
                        1f to CrtVoid.copy(alpha = 0.96f)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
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
                    modifier = Modifier.border(1.dp, accent, RoundedCornerShape(8.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Radio,
                            contentDescription = "Transmisión",
                            tint = accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (cinematic.isNightfall) "ASEDIO NOCTURNO" else "REGISTRO FM-86",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        )
                    }
                }

                TextButton(
                    onClick = onContinue,
                    modifier = Modifier.testTag("cinematic_skip_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Saltar cinemática",
                        tint = ParchmentText,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("SALTAR", color = ParchmentText, fontWeight = FontWeight.Bold)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = cinematic.subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = NixieAmber,
                    letterSpacing = 1.1.sp
                )
                Text(
                    text = cinematic.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = ParchmentText,
                    fontWeight = FontWeight.Bold
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CrtSurface.copy(alpha = 0.90f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, roleColor.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = roleColor.copy(alpha = 0.18f),
                                modifier = Modifier.border(1.dp, roleColor, RoundedCornerShape(6.dp))
                            ) {
                                Text(
                                    text = cinematic.speakerRole.shortCode,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = roleColor,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = "${cinematic.speakerName} · ${cinematic.speakerRole.displayName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = ParchmentText,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        TypewriterText(
                            text = cinematic.text,
                            color = ParchmentText,
                            stepDelayMs = 12L
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))

                Button(
                    onClick = onContinue,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = PureInk
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("cinematic_continue_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (cinematic.isNightfall) "¡DEFENDER LA BARRICADA!" else "CONTINUAR",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
