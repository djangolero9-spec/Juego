package com.example.net

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.util.Log
import com.example.data.LanPacket
import com.example.data.RunSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "LanHostServer"

class LanHostServer(
    private val context: Context,
    private val onPacket: (playerId: String, packet: LanPacket) -> Unit,
    private val onCountChanged: (Int) -> Unit,
    private val onError: (String) -> Unit
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null
    private val clients = ConcurrentHashMap<String, ClientConn>()
    private var nsdManager: NsdManager? = null
    private var regListener: NsdManager.RegistrationListener? = null

    @Volatile var isRunning = false
        private set
    var localIp = "127.0.0.1"
        private set
    var boundPort = LanProtocol.DEFAULT_PORT
        private set

    private data class ClientConn(val socket: Socket, val writer: BufferedWriter)

    fun start(roomName: String) {
        if (isRunning) return
        acceptJob = scope.launch {
            try {
                val sock = runCatching { ServerSocket(LanProtocol.DEFAULT_PORT) }.getOrElse { ServerSocket(0) }
                serverSocket = sock
                boundPort = sock.localPort
                localIp = LanProtocol.getLocalIpv4Address()
                isRunning = true
                registerNsd(roomName, boundPort)
                while (isRunning && !sock.isClosed) {
                    val client = try { sock.accept() } catch (_: Exception) { break }
                    handleClient(client)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Host failed", e)
                isRunning = false
                onError("Error abriendo sala Wi-Fi: ${e.localizedMessage ?: "red"}")
            }
        }
    }

    private fun handleClient(socket: Socket) {
        scope.launch {
            var playerId: String? = null
            try {
                socket.tcpNoDelay = true
                val r = BufferedReader(InputStreamReader(socket.getInputStream()))
                val w = BufferedWriter(OutputStreamWriter(socket.getOutputStream()))
                while (isRunning && !socket.isClosed) {
                    val line = r.readLine() ?: break
                    val pkt = LanProtocol.decodePacket(line) ?: continue
                    if (pkt.type == LanProtocol.PKT_JOIN) {
                        val join = LanProtocol.decodeJoin(pkt.payloadJson) ?: continue
                        if (clients.size >= LanProtocol.MAX_PLAYERS - 1 && !clients.containsKey(join.playerId)) break
                        playerId = join.playerId
                        clients[join.playerId] = ClientConn(socket, w)
                        onCountChanged(clients.size + 1)
                    }
                    val id = playerId ?: pkt.senderId
                    if (id.isNotBlank()) onPacket(id, pkt)
                }
            } catch (_: Exception) {
            } finally {
                playerId?.let { clients.remove(it); onCountChanged(clients.size + 1) }
                runCatching { socket.close() }
            }
        }
    }

    fun broadcastRun(run: RunSnapshot) {
        if (clients.isEmpty()) return
        val json = LanProtocol.encodeRun(run)
        val pkt = LanPacket(type = LanProtocol.PKT_RUN_SNAPSHOT, payloadJson = json)
        broadcast(pkt)
    }

    fun broadcastStatus(text: String) {
        if (clients.isEmpty()) return
        broadcast(LanPacket(type = LanProtocol.PKT_STATUS_TEXT, payloadJson = text))
    }

    private fun broadcast(pkt: LanPacket) {
        val raw = LanProtocol.encodePacket(pkt)
        scope.launch {
            clients.values.forEach { c ->
                runCatching {
                    synchronized(c.writer) {
                        c.writer.write(raw)
                        c.writer.newLine()
                        c.writer.flush()
                    }
                }
            }
        }
    }

    private fun registerNsd(roomName: String, port: Int) {
        runCatching {
            val mgr = context.getSystemService(Context.NSD_SERVICE) as NsdManager
            nsdManager = mgr
            val info = NsdServiceInfo().apply {
                serviceName = "FrecuenciaCero-$roomName".take(28)
                serviceType = LanProtocol.SERVICE_TYPE
                setPort(port)
            }
            val l = object : NsdManager.RegistrationListener {
                override fun onServiceRegistered(info: NsdServiceInfo) {}
                override fun onRegistrationFailed(info: NsdServiceInfo, errorCode: Int) {}
                override fun onServiceUnregistered(info: NsdServiceInfo) {}
                override fun onUnregistrationFailed(info: NsdServiceInfo, errorCode: Int) {}
            }
            regListener = l
            mgr.registerService(info, NsdManager.PROTOCOL_DNS_SD, l)
        }
    }

    fun stop() {
        isRunning = false
        acceptJob?.cancel()
        clients.values.forEach { runCatching { it.socket.close() } }
        clients.clear()
        runCatching { serverSocket?.close() }
        serverSocket = null
        regListener?.let { runCatching { nsdManager?.unregisterService(it) } }
        regListener = null
    }
}
