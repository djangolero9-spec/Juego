package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import com.example.R
import com.example.ui.components.CrtCard
import com.example.ui.components.ErrorBanner
import com.example.ui.components.SceneHeaderBanner
import com.example.ui.theme.*
import com.example.vm.GameUiState
import com.example.vm.NetMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanLobbyScreen(
    state: GameUiState,
    onBack: () -> Unit,
    onLobbyRoomNameChange: (String) -> Unit,
    onRefreshScan: () -> Unit,
    onConnectToHost: (ip: String, port: Int) -> Unit,
    onReconnectLast: () -> Unit,
    onLaunchHost: () -> Unit,
    onEnterClient: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isWifiHost = state.netMode == NetMode.HOST
    var manualIp by remember { mutableStateOf(state.lastLanIp) }
    var manualPort by remember { mutableStateOf(state.lastLanPort.toString()) }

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
                        text = if (isWifiHost) "SALA WI-FI (ANFITRIÓN)" else "UNIRSE POR WI-FI LOCAL",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isWifiHost) PhosphorMint else NixieAmber,
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    if (!isWifiHost) {
                        IconButton(onClick = onRefreshScan, modifier = Modifier.testTag("lobby_rescan_button")) {
                            Icon(Icons.Default.Refresh, contentDescription = "Escanear Wi-Fi", tint = RadioCyan)
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().widthIn(max = 600.dp).padding(horizontal = 16.dp),
                contentPadding = PaddingValues(vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    SceneHeaderBanner(
                        imageResId = R.drawable.img_scene_expedition_1797991826654,
                        badge = "RED LOCAL WI-FI · SIN INTERNET",
                        title = if (isWifiHost) "ESPERANDO JUGADORES" else "BUSCANDO ANFITRIÓN",
                        subtitle = "Usa tu perfil activo (${state.profile.alias} · ${state.profile.roleId.displayName})",
                        accentColor = PhosphorMint,
                        height = 84.dp
                    )
                }

                state.errorBanner?.let { err ->
                    item { ErrorBanner(message = err, onDismiss = onDismissError) }
                }

                if (isWifiHost) {
                    item {
                        CrtCard(borderColor = PhosphorMint) {
                            Text("DIRECCIÓN DEL ANFITRIÓN", style = MaterialTheme.typography.labelSmall, color = PhosphorMint, fontWeight = FontWeight.Bold)
                            Text("${state.hostIp}:${state.hostPort}", style = MaterialTheme.typography.titleLarge, color = ParchmentText, fontWeight = FontWeight.Bold)
                            Text("Tus amigos pueden tocar UNIRSE (auto-descubrimiento UDP) o escribir esta IP.", style = MaterialTheme.typography.bodySmall, color = MutedAshText)
                            OutlinedTextField(
                                value = state.lobbyRoomName,
                                onValueChange = onLobbyRoomNameChange,
                                label = { Text("Nombre del refugio") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("lobby_room_name_input")
                            )
                        }
                    }

                    item {
                        CrtCard {
                            Text("SOBREVIVIENTES (${state.run?.survivors?.size ?: 0}/4 · ${state.connectedCount} teléfono(s))", style = MaterialTheme.typography.labelSmall, color = NixieAmber, fontWeight = FontWeight.Bold)
                            (state.run?.survivors.orEmpty()).forEach { s ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (s.isHuman) Icons.Default.Person else Icons.Default.Groups,
                                        contentDescription = null,
                                        tint = Color(s.roleId.accentHex),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "${s.name} · ${s.roleId.displayName} (Nv.${s.level})",
                                        color = ParchmentText,
                                        style = MaterialTheme.typography.bodySmall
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
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("lobby_launch_host_button")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("INICIAR PARTIDA WI-FI", fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    if (state.hasLastLanSession && !state.clientConnected) {
                        item {
                            OutlinedButton(
                                onClick = onReconnectLast,
                                border = BorderStroke(1.dp, RadioCyan),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("lobby_reconnect_last_button")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, tint = RadioCyan, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("RECONECTAR A ${state.lastLanIp}:${state.lastLanPort}", color = RadioCyan, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    item {
                        CrtCard(borderColor = NixieAmber) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("SALAS DETECTADAS", style = MaterialTheme.typography.labelSmall, color = NixieAmber, fontWeight = FontWeight.Bold)
                                TextButton(onClick = onRefreshScan, modifier = Modifier.height(48.dp)) {
                                    Text("ESCANEAR", color = RadioCyan, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (state.discoveredRooms.isEmpty()) {
                                Text("Buscando salas en tu Wi-Fi o zona Wi-Fi… También puedes conectar abajo con la IP.", color = MutedAshText, style = MaterialTheme.typography.bodySmall)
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
                                    Text("ENTRAR", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    item {
                        CrtCard {
                            Text("CONEXIÓN DIRECTA POR IP", style = MaterialTheme.typography.labelSmall, color = MutedAshText, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = manualIp,
                                    onValueChange = { manualIp = it },
                                    label = { Text("IP del anfitrión") },
                                    placeholder = { Text("192.168.1.42") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1.7f).testTag("lobby_manual_ip_input")
                                )
                                OutlinedTextField(
                                    value = manualPort,
                                    onValueChange = { manualPort = it.filter { c -> c.isDigit() }.take(5) },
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
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("lobby_manual_connect_button")
                            ) {
                                Text(if (state.clientConnecting) "CONECTANDO..." else "CONECTAR", color = NixieAmber, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (state.clientConnected) {
                        item {
                            Button(
                                onClick = onEnterClient,
                                colors = ButtonDefaults.buttonColors(containerColor = PhosphorMint, contentColor = PureInk),
                                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("lobby_enter_client_button")
                            ) {
                                Text("¡CONECTADO! ABRIR TABLERO", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
