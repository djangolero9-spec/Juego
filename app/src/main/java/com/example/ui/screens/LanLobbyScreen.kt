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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.net.GoogleAuthHelper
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
    onLobbyOptionsChange: (roomName: String?, betrayal: Boolean?) -> Unit,
    onConnectToHost: (ip: String, port: Int) -> Unit,
    onLaunchHost: () -> Unit,
    onEnterClient: () -> Unit,
    onCreateOnlineRoom: () -> Unit,
    onJoinOnlineRoom: (String) -> Unit,
    onLaunchOnlineHost: () -> Unit,
    onOnlineAuthChanged: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isOnlineHost = state.netMode == NetMode.ONLINE_HOST
    val isOnlineClient = state.netMode == NetMode.ONLINE_CLIENT
    val isOnline = isOnlineHost || isOnlineClient
    val isWifiHost = state.netMode == NetMode.HOST

    var manualIp by remember { mutableStateOf("") }
    var manualPort by remember { mutableStateOf("47890") }
    var roomCodeInput by remember { mutableStateOf("") }
    var signingIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(isOnline) {
        if (isOnline && !state.onlineSignedIn) {
            GoogleAuthHelper.attemptAutoSignIn(
                context = context,
                scope = scope,
                onAuthSuccess = {
                    authError = null
                    onOnlineAuthChanged()
                },
                onUnauthenticated = {}
            )
        }
    }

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
                        text = when (state.netMode) {
                            NetMode.ONLINE_HOST -> "SALA ONLINE (ANFITRIÓN)"
                            NetMode.ONLINE_CLIENT -> "UNIRSE ONLINE"
                            NetMode.HOST -> "BÚNKER WI-FI (ANFITRIÓN)"
                            else -> "UNIRSE POR WI-FI"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isOnline) RadioCyan else if (isWifiHost) PhosphorMint else NixieAmber,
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
                item {
                    SceneHeaderBanner(
                        imageResId = R.drawable.img_scene_expedition_1797991826654,
                        badge = if (isOnline) "NUBE GRATUITA · HASTA 4 JUGADORES" else "RED LOCAL SIN INTERNET",
                        title = if (isOnline) "SALA COMPARTIDA POR CÓDIGO" else "CONEXIÓN DIRECTA WI-FI",
                        subtitle = "Completa automáticamente hasta 4 sobrevivientes en el refugio fijo",
                        accentColor = if (isOnline) RadioCyan else PhosphorMint,
                        height = 82.dp
                    )
                }

                (authError ?: state.errorBanner)?.let { err ->
                    item {
                        ErrorBanner(
                            message = err,
                            onDismiss = {
                                authError = null
                                onDismissError()
                            }
                        )
                    }
                }

                if (isOnline && !state.onlineSignedIn) {
                    item {
                        CrtCard(borderColor = RadioCyan) {
                            Text("CUENTA GOOGLE REQUERIDA SOLO PARA SALAS ONLINE", style = MaterialTheme.typography.labelSmall, color = RadioCyan, fontWeight = FontWeight.Bold)
                            Text(
                                "Inicia sesión para crear o unirte a salas seguras desde cualquier lugar. Los modos Solo y Wi-Fi local no piden cuenta.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedAshText
                            )
                            Button(
                                onClick = {
                                    signingIn = true
                                    authError = null
                                    GoogleAuthHelper.signInWithGoogle(
                                        context = context,
                                        scope = scope,
                                        onAuthSuccess = {
                                            signingIn = false
                                            authError = null
                                            onOnlineAuthChanged()
                                        },
                                        onAuthError = { msg ->
                                            signingIn = false
                                            authError = msg
                                        },
                                        onAuthCancelled = { signingIn = false }
                                    )
                                },
                                enabled = !signingIn,
                                colors = ButtonDefaults.buttonColors(containerColor = RadioCyan, contentColor = PureInk),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("online_google_signin_button")
                            ) {
                                if (signingIn) {
                                    CircularProgressIndicator(Modifier.size(20.dp), PureInk, strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Default.AccountCircle, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("INICIAR SESIÓN CON GOOGLE", fontWeight = FontWeight.Bold)
                                }
                            }
                            if (authError != null) {
                                val appSha1 = remember { GoogleAuthHelper.getSigningSha1(context) }
                                var shaCopied by remember { mutableStateOf(false) }
                                if (!appSha1.isNullOrBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            val cm = context.getSystemService(android.content.ClipboardManager::class.java)
                                            cm?.setPrimaryClip(android.content.ClipData.newPlainText("SHA-1", appSha1))
                                            shaCopied = true
                                        },
                                        border = BorderStroke(1.dp, if (shaCopied) PhosphorMint else NixieAmber),
                                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("copy_sha1_button")
                                    ) {
                                        Icon(
                                            imageVector = if (shaCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                                            contentDescription = "Copiar SHA-1",
                                            tint = if (shaCopied) PhosphorMint else NixieAmber,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (shaCopied) "SHA-1 COPIADO" else "COPIAR SHA-1 PARA FIREBASE",
                                            color = if (shaCopied) PhosphorMint else NixieAmber,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else if (isOnlineHost) {
                    item {
                        CrtCard(borderColor = RadioCyan) {
                            Text("CONFIGURA TU SALA ONLINE", style = MaterialTheme.typography.labelSmall, color = RadioCyan, fontWeight = FontWeight.Bold)
                            OutlinedTextField(
                                value = state.lobbyRoomName,
                                onValueChange = { onLobbyOptionsChange(it, null) },
                                label = { Text("Nombre del refugio") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("lobby_room_name_input")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Permitir traición / rechazar ayuda", color = ParchmentText, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Switch(checked = state.lobbyBetrayalEnabled, onCheckedChange = { onLobbyOptionsChange(null, it) })
                            }
                            if (state.onlineRoomCode.isBlank()) {
                                Button(
                                    onClick = onCreateOnlineRoom,
                                    enabled = !state.onlineBusy,
                                    colors = ButtonDefaults.buttonColors(containerColor = RadioCyan, contentColor = PureInk),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("online_create_room_button")
                                ) {
                                    Text(if (state.onlineBusy) "CREANDO SALA..." else "GENERAR CÓDIGO DE SALA", fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = RadioCyanContainer,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, RadioCyan, RoundedCornerShape(12.dp))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text("COMPARTE ESTE CÓDIGO", style = MaterialTheme.typography.labelSmall, color = RadioCyan, fontWeight = FontWeight.Bold)
                                        Text(state.onlineRoomCode, fontSize = 30.sp, letterSpacing = 5.sp, color = ParchmentText, fontWeight = FontWeight.Bold)
                                        Text("${state.connectedCount}/4 humanos conectados", style = MaterialTheme.typography.labelSmall, color = PhosphorMint)
                                    }
                                }
                            }
                        }
                    }

                    state.onlineRoom?.let { room ->
                        item {
                            CrtCard {
                                Text("JUGADORES EN LA SALA", style = MaterialTheme.typography.labelSmall, color = NixieAmber, fontWeight = FontWeight.Bold)
                                room.memberNames.forEachIndexed { idx, name ->
                                    Text(
                                        "• $name ${if (idx == 0) "(Anfitrión)" else "(Invitado)"}",
                                        color = ParchmentText,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }

                    if (state.onlineRoomCode.isNotBlank()) {
                        item {
                            Button(
                                onClick = onLaunchOnlineHost,
                                colors = ButtonDefaults.buttonColors(containerColor = PhosphorMint, contentColor = PureInk),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("online_launch_host_button")
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("INICIAR PARTIDA ONLINE", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else if (isOnlineClient) {
                    item {
                        CrtCard(borderColor = RadioCyan) {
                            Text("INGRESA EL CÓDIGO DE 6 CARACTERES", style = MaterialTheme.typography.labelSmall, color = RadioCyan, fontWeight = FontWeight.Bold)
                            OutlinedTextField(
                                value = roomCodeInput,
                                onValueChange = { roomCodeInput = it.uppercase().filter { c -> c.isLetterOrDigit() }.take(8) },
                                label = { Text("Código de sala") },
                                placeholder = { Text("Ej: FC86A4") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("online_room_code_input")
                            )
                            Button(
                                onClick = { onJoinOnlineRoom(roomCodeInput) },
                                enabled = !state.onlineBusy && roomCodeInput.length >= 4,
                                colors = ButtonDefaults.buttonColors(containerColor = RadioCyan, contentColor = PureInk),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("online_join_room_button")
                            ) {
                                Text(if (state.onlineBusy) "ENTRANDO..." else "UNIRSE A LA SALA", fontWeight = FontWeight.Bold)
                            }
                            if (state.onlineRoomCode.isNotBlank()) {
                                Text(
                                    "✓ Dentro de sala ${state.onlineRoomCode}. Esperando a que el anfitrión inicie la partida...",
                                    color = PhosphorMint,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                } else if (isWifiHost) {
                    item {
                        CrtCard(borderColor = PhosphorMint) {
                            Text("RED LOCAL WI-FI / HOTSPOT", style = MaterialTheme.typography.labelSmall, color = PhosphorMint, fontWeight = FontWeight.Bold)
                            Text("IP: ${state.hostIp}:${state.hostPort}", style = MaterialTheme.typography.titleLarge, color = ParchmentText, fontWeight = FontWeight.Bold)
                            OutlinedTextField(
                                value = state.lobbyRoomName,
                                onValueChange = { onLobbyOptionsChange(it, null) },
                                label = { Text("Nombre del búnker") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("lobby_room_name_input")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Permitir traición / rechazar ayuda", color = ParchmentText, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Switch(checked = state.lobbyBetrayalEnabled, onCheckedChange = { onLobbyOptionsChange(null, it) })
                            }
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
                                        text = "${s.name} · ${s.roleId.shortCode} (Nv.${s.level})",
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
                    item {
                        CrtCard(borderColor = NixieAmber) {
                            Text("SALAS EN TU WI-FI", style = MaterialTheme.typography.labelSmall, color = NixieAmber, fontWeight = FontWeight.Bold)
                            if (state.discoveredRooms.isEmpty()) {
                                Text("Escaneando red local... o conecta con la IP del anfitrión abajo.", color = MutedAshText, style = MaterialTheme.typography.bodySmall)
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
                            Text("CONEXIÓN MANUAL (IP)", style = MaterialTheme.typography.labelSmall, color = MutedAshText, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = manualIp,
                                    onValueChange = { manualIp = it },
                                    label = { Text("IP") },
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
                                Text(if (state.clientConnecting) "CONECTANDO..." else "CONECTAR POR IP", color = NixieAmber, fontWeight = FontWeight.Bold)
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
