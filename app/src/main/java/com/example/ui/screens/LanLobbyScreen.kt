package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.CrtCard
import com.example.ui.components.ErrorBanner
import com.example.ui.theme.*
import com.example.vm.GameUiState
import com.example.vm.NetMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanLobbyScreen(
    state: GameUiState,
    onBack: () -> Unit,
    onLobbyOptionsChange: (roomName: String?, betrayal: Boolean?) -> Unit,
    onConnectToHost: (ip: String, port: Int) -> Unit,
    onLaunchHost: () -> Unit,
    onEnterClient: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isHost = state.netMode == NetMode.HOST
    var manualIp by remember { mutableStateOf("") }
    var manualPort by remember { mutableStateOf("47890") }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = CrtVoid,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CrtSurface),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("lobby_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = ParchmentText)
                    }
                },
                title = {
                    Text(
                        text = if (isHost) "SALA WI-FI (ANFITRIÓN)" else "BUSCAR SALA WI-FI",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isHost) PhosphorMint else NixieAmber,
                        fontWeight = FontWeight.Bold
                    )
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            state.errorBanner?.let { err ->
                item { ErrorBanner(message = err, onDismiss = onDismissError) }
            }

            if (isHost) {
                item {
                    CrtCard(borderColor = PhosphorMint) {
                        Text("TU RED LOCAL (GRATIS, SIN SERVIDORES)", style = MaterialTheme.typography.labelSmall, color = PhosphorMint, fontWeight = FontWeight.Bold)
                        Text("IP local: ${state.hostIp}:${state.hostPort}", style = MaterialTheme.typography.titleLarge, color = ParchmentText, fontWeight = FontWeight.Bold)
                        Text(
                            "Conecta hasta 4 teléfonos al mismo Wi-Fi o zona portátil (hotspot) y que elijan UNIRSE.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedAshText
                        )
                        OutlinedTextField(
                            value = state.lobbyRoomName,
                            onValueChange = { onLobbyOptionsChange(it, null) },
                            label = { Text("Nombre de la sala") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("lobby_room_name_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Permitir traición / Lobo Solitario", color = ParchmentText, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                Text("Permite sisar chatarra o salir solo por botín ×2.", color = MutedAshText, style = MaterialTheme.typography.bodySmall)
                            }
                            Switch(
                                checked = state.lobbyBetrayalEnabled,
                                onCheckedChange = { onLobbyOptionsChange(null, it) },
                                modifier = Modifier.testTag("lobby_betrayal_switch")
                            )
                        }
                    }
                }

                item {
                    CrtCard {
                        Text(
                            "ESCUADRÓN CONECTADO (${state.connectedCount}/4 dispositivos)",
                            style = MaterialTheme.typography.labelSmall,
                            color = NixieAmber,
                            fontWeight = FontWeight.Bold
                        )
                        (state.run?.fighters.orEmpty()).forEach { f ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (f.isHuman) Icons.Default.Person else Icons.Default.SmartToy,
                                    contentDescription = null,
                                    tint = Color(f.roleId.accentHex),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "${f.name} · ${f.roleId.displayName} (Nv.${f.level}) · ${f.petId.displayName}",
                                    color = ParchmentText,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                item {
                    Button(
                        onClick = onLaunchHost,
                        colors = ButtonDefaults.buttonColors(containerColor = PhosphorMint, contentColor = PureInk),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("lobby_launch_host_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("¡INICIAR CAMPAÑA DE 50 NOCHES!", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                item {
                    CrtCard(borderColor = NixieAmber) {
                        Text("SALAS DETECTADAS EN TU WI-FI", style = MaterialTheme.typography.labelSmall, color = NixieAmber, fontWeight = FontWeight.Bold)
                        if (state.discoveredRooms.isEmpty()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(vertical = 8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = NixieAmber)
                                Text("Escaneando red local... o introduce la IP abajo.", color = MutedAshText, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                items(state.discoveredRooms) { room ->
                    CrtCard(borderColor = PhosphorMint) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(room.roomName, color = ParchmentText, fontWeight = FontWeight.Bold)
                                Text("${room.hostIp}:${room.port}", color = MutedAshText, style = MaterialTheme.typography.bodySmall)
                            }
                            Button(
                                onClick = { onConnectToHost(room.hostIp, room.port) },
                                enabled = !state.clientConnecting,
                                colors = ButtonDefaults.buttonColors(containerColor = PhosphorMint, contentColor = PureInk),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("UNIRSE", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                item {
                    CrtCard {
                        Text("CONEXIÓN MANUAL (IP / HOTSPOT)", style = MaterialTheme.typography.labelSmall, color = MutedAshText, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = manualIp,
                                onValueChange = { manualIp = it },
                                label = { Text("IP anfitrión") },
                                placeholder = { Text("192.168.1.42") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1.7f)
                                    .testTag("lobby_manual_ip_input")
                            )
                            OutlinedTextField(
                                value = manualPort,
                                onValueChange = { manualPort = it.filter { ch -> ch.isDigit() }.take(5) },
                                label = { Text("Puerto") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                val ip = manualIp.trim()
                                val port = manualPort.toIntOrNull() ?: 47890
                                if (ip.isNotEmpty()) onConnectToHost(ip, port)
                            },
                            enabled = !state.clientConnecting && manualIp.isNotBlank(),
                            border = BorderStroke(1.dp, NixieAmber),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("lobby_manual_connect_button")
                        ) {
                            Text(if (state.clientConnecting) "CONECTANDO..." else "CONECTAR POR IP", color = NixieAmber, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (state.clientConnected) {
                    item {
                        Button(
                            onClick = onEnterClient,
                            colors = ButtonDefaults.buttonColors(containerColor = PhosphorMint, contentColor = PureInk),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("lobby_enter_client_button")
                        ) {
                            Text("¡CONECTADO! ENTRAR AL REFUGIO", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        }
    }
}
