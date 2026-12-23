package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GameCatalog
import com.example.data.RoleId
import com.example.data.SurvivorGender
import com.example.ui.components.AudioToggleRow
import com.example.ui.components.StaticBunkerBackdrop
import com.example.ui.theme.*
import com.example.vm.GameUiState

@Composable
fun TitleScreen(
    state: GameUiState,
    onContinueSlot: (String) -> Unit,
    onDeleteSlot: (String) -> Unit,
    onStartNewCampaign: (playerAlias: String, playerGender: SurvivorGender, roomName: String, role: RoleId, betrayalEnabled: Boolean) -> Unit,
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
    val roleColor = Color(prof.roleId.accentHex)
    val eqW = prof.ownedWeapons.firstOrNull { it.weaponId == prof.equippedWeaponId } ?: prof.ownedWeapons.firstOrNull()
    val wName = eqW?.let { GameCatalog.weaponById(it.weaponId).name } ?: "Sin arma"

    var showNewCampaignModal by remember { mutableStateOf(false) }
    var setupStep by remember { mutableStateOf(1) }
    var newPlayerAlias by remember(prof.alias) {
        mutableStateOf(if (prof.alias == "Superviviente") "" else prof.alias)
    }
    var selectedGender by remember(prof.gender) { mutableStateOf(prof.gender) }
    var newRoomName by remember(prof.alias) { mutableStateOf("${prof.alias.takeIf { it != "Superviviente" } ?: "Búnker"}-86") }
    var selectedNewRole by remember(prof.roleId) { mutableStateOf(prof.roleId) }
    var newBetrayalEnabled by remember { mutableStateOf(true) }

    if (showNewCampaignModal) {
        val previewName = newPlayerAlias.trim().ifBlank {
            if (selectedGender == SurvivorGender.MUJER) "Elena" else "Marco"
        }
        val previewBunker = newRoomName.trim().ifBlank { "$previewName-86" }
        AlertDialog(
            onDismissRequest = {
                showNewCampaignModal = false
                setupStep = 1
            },
            containerColor = CrtSurface,
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (setupStep == 1) "PASO 1/2 · IDENTIDAD Y BÚNKER" else "PASO 2/2 · ELIGE TU CLASE (1 DE 12)",
                        color = NixieAmber,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (setupStep == 1) "Define quién eres antes de entrar al refugio." else "$previewName (${selectedGender.label}) · $previewBunker",
                        color = RadioCyan,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 430.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (setupStep == 1) {
                        Text(
                            "El narrador, tus compañeros y los eventos del refugio usarán tu nombre y sexo en cada turno.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedAshText
                        )
                        OutlinedTextField(
                            value = newPlayerAlias,
                            onValueChange = { newPlayerAlias = it.take(18) },
                            label = { Text("Tu nombre de superviviente") },
                            placeholder = { Text(if (selectedGender == SurvivorGender.MUJER) "Ej. Elena / Valeria" else "Ej. Marco / Mateo") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("new_campaign_player_name_input")
                        )
                        Text(
                            "SEXO DEL PERSONAJE",
                            style = MaterialTheme.typography.labelSmall,
                            color = PhosphorMint,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SurvivorGender.entries.forEach { g ->
                                val active = selectedGender == g
                                val gColor = if (g == SurvivorGender.HOMBRE) RadioCyan else NeonCoral
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (active) gColor.copy(alpha = 0.2f) else CrtSurfaceElevated,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(
                                            width = if (active) 2.dp else 1.dp,
                                            color = if (active) gColor else CrtBorder,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable { selectedGender = g }
                                        .testTag("pick_gender_${g.name.lowercase()}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.Person,
                                            contentDescription = g.label,
                                            tint = if (active) gColor else MutedAshText,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            g.label.uppercase(),
                                            color = if (active) gColor else ParchmentText,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            }
                        }
                        OutlinedTextField(
                            value = newRoomName,
                            onValueChange = { newRoomName = it.take(20) },
                            label = { Text("Nombre del búnker") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("new_campaign_name_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Permitir robos/sabotaje por discordia",
                                style = MaterialTheme.typography.bodySmall,
                                color = ParchmentText,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = newBetrayalEnabled,
                                onCheckedChange = { newBetrayalEnabled = it }
                            )
                        }
                    } else {
                        Text(
                            "Tu clase quedará bloqueada en esta campaña. Tus 3 compañeros recibirán nombres, sexos y profesiones al azar.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedAshText
                        )
                        RoleId.entries.forEach { role ->
                            val active = selectedNewRole == role
                            val rColor = Color(role.accentHex)
                            val starterW = GameCatalog.weaponById(role.starterWeaponId).name
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) rColor.copy(alpha = 0.16f) else CrtSurfaceElevated,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(
                                        width = if (active) 2.dp else 1.dp,
                                        color = if (active) rColor else CrtBorder,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { selectedNewRole = role }
                                    .testTag("pick_campaign_role_${role.name.lowercase()}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "${role.displayName} [${role.shortCode}]",
                                            color = rColor,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        if (active) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = "Seleccionado", tint = rColor, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    Text(
                                        "Arma inicial: $starterW · VID ${role.baseVid} ATQ ${role.baseAtq} DEF ${role.baseDef}",
                                        color = RadioCyan,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text("${role.activeSkillName}: ${role.activeSkillDesc}", color = ParchmentText, style = MaterialTheme.typography.labelSmall)
                                    Text(role.passiveDesc, color = MutedAshText, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (setupStep == 1) {
                    Button(
                        onClick = { setupStep = 2 },
                        colors = ButtonDefaults.buttonColors(containerColor = PhosphorMint, contentColor = PureInk),
                        modifier = Modifier.height(48.dp).testTag("campaign_step_next_button")
                    ) {
                        Text("ELEGIR CLASE →", fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = {
                            showNewCampaignModal = false
                            setupStep = 1
                            onStartNewCampaign(previewName, selectedGender, previewBunker, selectedNewRole, newBetrayalEnabled)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NixieAmber, contentColor = PureInk),
                        modifier = Modifier.height(48.dp).testTag("confirm_new_campaign_button")
                    ) {
                        Text("INICIAR DÍA 1", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        if (setupStep == 2) setupStep = 1 else showNewCampaignModal = false
                    },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(if (setupStep == 2) "← VOLVER" else "CANCELAR", color = MutedAshText)
                }
            }
        )
    }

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

            Spacer(Modifier.height(14.dp))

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
                    text = "4 sobrevivientes encerrados en un búnker de 1986. 12 clases, dilemas crudos, 16 zonas por niveles y asedio nocturno por turnos.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ParchmentText.copy(alpha = 0.86f)
                )
            }

            Spacer(Modifier.height(14.dp))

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
                            "${prof.alias} (${prof.gender.label}) · Nv.${prof.level}",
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
                // Multi-Slot Saved Campaigns
                if (state.savedCampaigns.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CrtSurface.copy(alpha = 0.90f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, PhosphorMint.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "CAMPAÑAS GUARDADAS (${state.savedCampaigns.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = PhosphorMint,
                                fontWeight = FontWeight.Bold
                            )
                            state.savedCampaigns.take(5).forEach { slot ->
                                val slotRoleColor = Color(slot.lockedRoleId.accentHex)
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = CrtSurfaceElevated,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, slotRoleColor.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    slot.roomName,
                                                    color = ParchmentText,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                Surface(
                                                    shape = RoundedCornerShape(5.dp),
                                                    color = slotRoleColor.copy(alpha = 0.2f)
                                                ) {
                                                    Text(
                                                        slot.lockedRoleId.shortCode,
                                                        color = slotRoleColor,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                "Noche ${slot.nightNumber}/50 · ${slot.livingCount}/4 vivos · ${slot.lockedRoleId.displayName}",
                                                color = MutedAshText,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Button(
                                            onClick = { onContinueSlot(slot.id) },
                                            colors = ButtonDefaults.buttonColors(containerColor = PhosphorMint, contentColor = PureInk),
                                            contentPadding = PaddingValues(horizontal = 12.dp),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.height(48.dp).testTag("continue_slot_${slot.id}")
                                        ) {
                                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (slot.runEnded) "VER" else "SEGUIR", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        }
                                        IconButton(
                                            onClick = { onDeleteSlot(slot.id) },
                                            modifier = Modifier.testTag("delete_slot_${slot.id}")
                                        ) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "Borrar campaña", tint = NeonCoral)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        setupStep = 1
                        showNewCampaignModal = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NixieAmber, contentColor = PureInk),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("play_solo_button")
                ) {
                    Icon(Icons.Default.Terminal, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("NUEVA CAMPAÑA (4 SOBREVIVIENTES)", fontWeight = FontWeight.Bold)
                }

                // Online Cloud Rooms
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
                                "SALAS POR INTERNET (HASTA 4 HUMANOS)",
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

                // Local Wi-Fi LAN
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
