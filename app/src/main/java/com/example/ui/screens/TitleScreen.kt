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
import com.example.data.*
import com.example.ui.components.StaticBunkerBackdrop
import com.example.ui.theme.*
import com.example.vm.GameUiState

@Composable
fun TitleScreen(
    state: GameUiState,
    onContinueSlot: (String) -> Unit,
    onDeleteSlot: (String) -> Unit,
    onStartNewCampaign: (roomName: String) -> Unit,
    onHostWifi: () -> Unit,
    onJoinWifi: () -> Unit,
    onReconnectWifi: () -> Unit,
    onOpenEquipment: () -> Unit,
    onOpenOptions: () -> Unit,
    onCloseOptions: () -> Unit,
    onOpenCreateProfile: (Int) -> Unit,
    onCloseCreateProfile: () -> Unit,
    onCreateProfile: (slot: Int, alias: String, gender: SurvivorGender, roleId: RoleId) -> Unit,
    onSwitchProfile: (Int) -> Unit,
    onDeleteProfile: (Int) -> Unit,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
    onToggleVoice: () -> Unit,
    onSetGraphicsQuality: (GraphicsQuality) -> Unit,
    modifier: Modifier = Modifier
) {
    val prof = state.profile
    val roleColor = Color(prof.roleId.accentHex)
    val eqW = prof.ownedWeapons.firstOrNull { it.weaponId == prof.equippedWeaponId } ?: prof.ownedWeapons.firstOrNull()
    val wName = eqW?.let { GameCatalog.weaponById(it.weaponId).name } ?: "Sin arma"

    var showNewBunkerDialog by remember { mutableStateOf(false) }
    var newRoomName by remember(prof.alias) {
        mutableStateOf("${prof.alias.takeIf { it.isNotBlank() && it != "Superviviente" } ?: "Búnker"}-86")
    }

    // Create Profile Dialog (first launch OR creating slots 1..3 inside Options)
    state.showCreateProfileSlot?.let { targetSlot ->
        CreateProfileDialog(
            slotNumber = targetSlot,
            mandatory = state.needsFirstProfileSetup,
            onDismiss = onCloseCreateProfile,
            onConfirm = { alias, gender, role -> onCreateProfile(targetSlot, alias, gender, role) }
        )
    }

    // Options Dialog: 3 persistent profiles, audio/music/voice toggles & graphics quality
    if (state.showOptionsDialog) {
        OptionsDialog(
            state = state,
            onDismiss = onCloseOptions,
            onSwitchProfile = onSwitchProfile,
            onCreateProfileInSlot = onOpenCreateProfile,
            onDeleteProfile = onDeleteProfile,
            onToggleSound = onToggleSound,
            onToggleMusic = onToggleMusic,
            onToggleVoice = onToggleVoice,
            onSetGraphicsQuality = onSetGraphicsQuality
        )
    }

    // Simple New Campaign Dialog (uses active profile automatically — no re-asking name/sex/class!)
    if (showNewBunkerDialog) {
        AlertDialog(
            onDismissRequest = { showNewBunkerDialog = false },
            containerColor = CrtSurface,
            title = {
                Text("NUEVA CAMPAÑA · 50 NOCHES", color = NixieAmber, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CrtSurfaceElevated,
                        modifier = Modifier.fillMaxWidth().border(1.dp, roleColor.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Perfil activo (ranura ${state.activeProfileSlot})", style = MaterialTheme.typography.labelSmall, color = PhosphorMint, fontWeight = FontWeight.Bold)
                            Text("${prof.alias} · ${prof.gender.label} · ${prof.roleId.displayName} (Nv.${prof.level})", color = ParchmentText, fontWeight = FontWeight.Bold)
                            Text("Las IA se nivelarán automáticamente a tu poder y equipo.", style = MaterialTheme.typography.labelSmall, color = MutedAshText)
                        }
                    }
                    OutlinedTextField(
                        value = newRoomName,
                        onValueChange = { newRoomName = it.take(20) },
                        label = { Text("Nombre del refugio") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("new_campaign_name_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showNewBunkerDialog = false
                        onStartNewCampaign(newRoomName.trim().ifBlank { "Búnker-86" })
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NixieAmber, contentColor = PureInk),
                    modifier = Modifier.height(48.dp).testTag("confirm_new_campaign_button")
                ) {
                    Text("ENTRAR AL BÚNKER", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewBunkerDialog = false }, modifier = Modifier.height(48.dp)) {
                    Text("CANCELAR", color = MutedAshText)
                }
            }
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        StaticBunkerBackdrop(
            customResId = R.drawable.img_scene_title,
            artAlpha = when (state.graphicsQuality) {
                GraphicsQuality.BAJA -> 0.25f
                GraphicsQuality.MEDIA -> 0.42f
                GraphicsQuality.ALTA -> 0.56f
            },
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
                OutlinedButton(
                    onClick = onOpenOptions,
                    border = BorderStroke(1.dp, NixieAmber.copy(alpha = 0.8f)),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(48.dp).testTag("title_options_button")
                ) {
                    Icon(Icons.Default.Settings, contentDescription = "Opciones", tint = NixieAmber, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("OPCIONES", color = NixieAmber, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }

            Spacer(Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("CANAL FM-86.0", style = MaterialTheme.typography.labelSmall, color = RadioCyan, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text("FRECUENCIA", style = MaterialTheme.typography.displayMedium, color = NixieAmber, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text("CERO", style = MaterialTheme.typography.displayLarge, color = ParchmentText, fontWeight = FontWeight.Bold, letterSpacing = 8.sp)
                Text(
                    text = "Sobrevive 50 noches tras el bombardeo nuclear de 1986. Combate táctico por turnos, 19 zonas y multijugador Wi-Fi local.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ParchmentText.copy(alpha = 0.86f)
                )
            }

            Spacer(Modifier.height(14.dp))

            // Active Survivor Dossier Card (opens EquipmentScreen)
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
                        .background(Brush.horizontalGradient(0f to roleColor.copy(alpha = 0.14f), 0.6f to Color.Transparent))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = roleColor.copy(alpha = 0.2f),
                        modifier = Modifier.size(50.dp).border(1.dp, roleColor, RoundedCornerShape(12.dp))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("P${state.activeProfileSlot}", color = roleColor, fontWeight = FontWeight.Bold)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "${prof.alias} · ${prof.gender.label} · Nv.${prof.level}",
                            color = ParchmentText,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${prof.roleId.displayName} · $wName",
                            color = MutedAshText,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "Récord N.${prof.bestNight}/50 · ${prof.personalScrap} CH · ${prof.statPoints} pts",
                            color = PhosphorMint,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    Icon(Icons.Default.Checkroom, contentDescription = "Abrir Ficha y Equipo", tint = NixieAmber)
                }
            }

            Spacer(Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (state.savedCampaigns.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CrtSurface.copy(alpha = 0.90f),
                        modifier = Modifier.fillMaxWidth().border(1.dp, PhosphorMint.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("CAMPAÑAS GUARDADAS (${state.savedCampaigns.size})", style = MaterialTheme.typography.labelSmall, color = PhosphorMint, fontWeight = FontWeight.Bold)
                            state.savedCampaigns.take(4).forEach { slot ->
                                val slotColor = Color(slot.lockedRoleId.accentHex)
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = CrtSurfaceElevated,
                                    modifier = Modifier.fillMaxWidth().border(1.dp, slotColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(slot.roomName, color = ParchmentText, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                                        IconButton(onClick = { onDeleteSlot(slot.id) }, modifier = Modifier.testTag("delete_slot_${slot.id}")) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "Borrar campaña", tint = NeonCoral)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = { showNewBunkerDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = NixieAmber, contentColor = PureInk),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("play_solo_button")
                ) {
                    Icon(Icons.Default.Terminal, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("NUEVA CAMPAÑA", fontWeight = FontWeight.Bold)
                }

                // Pure Local Wi-Fi Multiplayer Card (Online mode removed!)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CrtSurface.copy(alpha = 0.88f),
                    modifier = Modifier.fillMaxWidth().border(1.dp, PhosphorMint.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Wifi, contentDescription = null, tint = PhosphorMint, modifier = Modifier.size(16.dp))
                            Text("MULTIJUGADOR WI-FI LOCAL (HASTA 4)", color = PhosphorMint, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onHostWifi,
                                border = BorderStroke(1.dp, PhosphorMint.copy(alpha = 0.8f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("host_wifi_button")
                            ) {
                                Icon(Icons.Default.Wifi, contentDescription = null, tint = PhosphorMint, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("CREAR SALA", color = PhosphorMint, fontWeight = FontWeight.Bold, maxLines = 1, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = onJoinWifi,
                                border = BorderStroke(1.dp, NixieAmber.copy(alpha = 0.8f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("join_wifi_button")
                            ) {
                                Icon(Icons.Default.Sensors, contentDescription = null, tint = NixieAmber, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("UNIRSE", color = NixieAmber, fontWeight = FontWeight.Bold, maxLines = 1, fontSize = 12.sp)
                            }
                        }
                        if (state.hasLastLanSession) {
                            OutlinedButton(
                                onClick = onReconnectWifi,
                                border = BorderStroke(1.dp, RadioCyan.copy(alpha = 0.8f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("reconnect_wifi_button")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, tint = RadioCyan, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("RECONECTAR A ${state.lastLanIp}:${state.lastLanPort}", color = RadioCyan, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateProfileDialog(
    slotNumber: Int,
    mandatory: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (alias: String, gender: SurvivorGender, roleId: RoleId) -> Unit
) {
    var alias by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf(SurvivorGender.HOMBRE) }
    var roleId by remember { mutableStateOf(RoleId.MEDICO) }

    AlertDialog(
        onDismissRequest = { if (!mandatory) onDismiss() },
        containerColor = CrtSurface,
        title = {
            Column {
                Text("CREAR PERFIL $slotNumber", color = NixieAmber, fontWeight = FontWeight.Bold)
                Text("Elige nombre, sexo (con bonos reales) y clase.", style = MaterialTheme.typography.labelSmall, color = MutedAshText)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = alias,
                    onValueChange = { alias = it.take(18) },
                    label = { Text("Nombre") },
                    placeholder = { Text(if (gender == SurvivorGender.MUJER) "Ej. Carmen" else "Ej. Mateo") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("create_profile_name_input")
                )
                Text("SEXO Y BONIFICACIÓN", style = MaterialTheme.typography.labelSmall, color = PhosphorMint, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    SurvivorGender.entries.forEach { g ->
                        val active = gender == g
                        val gCol = if (g == SurvivorGender.HOMBRE) RadioCyan else NeonCoral
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) gCol.copy(alpha = 0.2f) else CrtSurfaceElevated,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .border(if (active) 2.dp else 1.dp, if (active) gCol else CrtBorder, RoundedCornerShape(10.dp))
                                .clickable { gender = g }
                                .testTag("create_profile_gender_${g.name.lowercase()}")
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(g.label.uppercase(), color = if (active) gCol else ParchmentText, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                Text(g.bonusDesc, color = MutedAshText, style = MaterialTheme.typography.labelSmall, lineHeight = 14.sp)
                            }
                        }
                    }
                }
                Text("CLASE (1 DE 12)", style = MaterialTheme.typography.labelSmall, color = NixieAmber, fontWeight = FontWeight.Bold)
                RoleId.entries.forEach { r ->
                    val active = roleId == r
                    val rCol = Color(r.accentHex)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) rCol.copy(alpha = 0.16f) else CrtSurfaceElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .border(if (active) 2.dp else 1.dp, if (active) rCol else CrtBorder, RoundedCornerShape(10.dp))
                            .clickable { roleId = r }
                            .testTag("create_profile_role_${r.name.lowercase()}")
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(r.displayName, color = rCol, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                if (active) Icon(Icons.Default.CheckCircle, contentDescription = null, tint = rCol, modifier = Modifier.size(16.dp))
                            }
                            Text(r.activeSkillDesc, color = ParchmentText, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(alias, gender, roleId) },
                colors = ButtonDefaults.buttonColors(containerColor = PhosphorMint, contentColor = PureInk),
                modifier = Modifier.height(48.dp).testTag("confirm_create_profile_button")
            ) {
                Text("GUARDAR PERFIL", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            if (!mandatory) {
                TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                    Text("CANCELAR", color = MutedAshText)
                }
            }
        }
    )
}

@Composable
private fun OptionsDialog(
    state: GameUiState,
    onDismiss: () -> Unit,
    onSwitchProfile: (Int) -> Unit,
    onCreateProfileInSlot: (Int) -> Unit,
    onDeleteProfile: (Int) -> Unit,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
    onToggleVoice: () -> Unit,
    onSetGraphicsQuality: (GraphicsQuality) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CrtSurface,
        title = {
            Text("OPCIONES Y PERFILES", color = NixieAmber, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 430.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("MIS 3 PERFILES PERSISTENTES", style = MaterialTheme.typography.labelSmall, color = PhosphorMint, fontWeight = FontWeight.Bold)
                (1..3).forEach { slot ->
                    val existing = state.profileSlots.firstOrNull { it.slot == slot }
                    val isActive = state.activeProfileSlot == slot && existing != null
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isActive) PhosphorMint.copy(alpha = 0.14f) else CrtSurfaceElevated,
                        modifier = Modifier.fillMaxWidth().border(1.dp, if (isActive) PhosphorMint else CrtBorder, RoundedCornerShape(10.dp))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (existing != null) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "P$slot · ${existing.profile.alias} (${existing.profile.gender.label})",
                                        color = ParchmentText,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${existing.profile.roleId.displayName} · Nv.${existing.profile.level}",
                                        color = MutedAshText,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                if (!isActive) {
                                    TextButton(onClick = { onSwitchProfile(slot) }, modifier = Modifier.height(48.dp)) {
                                        Text("USAR", color = PhosphorMint, fontWeight = FontWeight.Bold)
                                    }
                                }
                                if (state.profileSlots.size > 1) {
                                    IconButton(onClick = { onDeleteProfile(slot) }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Borrar perfil", tint = NeonCoral)
                                    }
                                }
                            } else {
                                Text("Ranura $slot vacía", color = MutedAshText, modifier = Modifier.weight(1f))
                                OutlinedButton(
                                    onClick = { onCreateProfileInSlot(slot) },
                                    border = BorderStroke(1.dp, NixieAmber),
                                    modifier = Modifier.height(48.dp).testTag("create_slot_${slot}_button")
                                ) {
                                    Text("CREAR", color = NixieAmber, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = CrtBorder)
                Text("AUDIO RETRO", style = MaterialTheme.typography.labelSmall, color = RadioCyan, fontWeight = FontWeight.Bold)
                OptionSwitchRow("Efectos de combate y acciones", state.soundEnabled, onToggleSound)
                OptionSwitchRow("Ambiente de búnker", state.musicEnabled, onToggleMusic)
                OptionSwitchRow("Voz hablada automática", state.voiceEnabled, onToggleVoice)

                HorizontalDivider(color = CrtBorder)
                Text("CALIDAD GRÁFICA", style = MaterialTheme.typography.labelSmall, color = NixieAmber, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    GraphicsQuality.entries.forEach { q ->
                        val active = state.graphicsQuality == q
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) NixieAmber.copy(alpha = 0.22f) else CrtSurfaceElevated,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, if (active) NixieAmber else CrtBorder, RoundedCornerShape(8.dp))
                                .clickable { onSetGraphicsQuality(q) }
                                .testTag("graphics_${q.name.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                                Text(q.label.uppercase(), color = if (active) NixieAmber else ParchmentText, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = PhosphorMint, contentColor = PureInk),
                modifier = Modifier.height(48.dp)
            ) {
                Text("LISTO", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun OptionSwitchRow(label: String, checked: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = ParchmentText, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = { onToggle() })
    }
}
