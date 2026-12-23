package com.example.net

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.util.Log
import com.example.data.LanPacket
import com.example.data.RunSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetSocketAddress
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
    private var beaconJob: Job? = null
    private var probeListenJob: Job? = null
    private var keepaliveJob: Job? = null
    private var multicastLock: WifiManager.MulticastLock? = null
    private val clients = ConcurrentHashMap<String, ClientConn>()
    private var nsdManager: NsdManager? = null
    private var regListener: NsdManager.RegistrationListener? = null
    private var lastRunSnapshot: RunSnapshot? = null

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
                acquireMulticastLock()
                val sock = ServerSocket().apply {
                    reuseAddress = true
                    runCatching { bind(InetSocketAddress(LanProtocol.DEFAULT_PORT)) }
                        .onFailure { bind(InetSocketAddress(0)) }
                }
                serverSocket = sock
                boundPort = sock.localPort
                localIp = LanProtocol.getLocalIpv4Address()
                isRunning = true
                registerNsd(roomName, boundPort)
                startUdpBeacon(roomName, boundPort)
                startUdpProbeResponder(roomName, boundPort)
                startKeepalive()
                while (isRunning && !sock.isClosed) {
                    val client = try { sock.accept() } catch (_: Exception) { break }
                    handleClient(client)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Host failed", e)
                isRunning = false
                releaseMulticastLock()
                onError("Error abriendo sala Wi-Fi: ${e.localizedMessage ?: "red"}")
            }
        }
    }

    private fun acquireMulticastLock() {
        runCatching {
            val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            multicastLock = wifi.createMulticastLock("fc_host_mdns").apply {
                setReferenceCounted(false)
                acquire()
            }
        }
    }

    private fun releaseMulticastLock() {
        runCatching { multicastLock?.release() }
        multicastLock = null
    }

    private fun startUdpBeacon(roomName: String, port: Int) {
        beaconJob?.cancel()
        beaconJob = scope.launch {
            var udp: DatagramSocket? = null
            runCatching {
                udp = DatagramSocket().apply { broadcast = true }
                while (isActive && isRunning) {
                    val ip = LanProtocol.getLocalIpv4Address().also { localIp = it }
                    val payload = LanProtocol.encodeBeacon(roomName, ip, port).toByteArray(Charsets.UTF_8)
                    LanProtocol.getBroadcastAddresses().forEach { addr ->
                        runCatching {
                            udp?.send(DatagramPacket(payload, payload.size, addr, LanProtocol.DISCOVERY_UDP_PORT))
                        }
                    }
                    delay(1600L)
                }
            }
            runCatching { udp?.close() }
        }
    }

    private fun startUdpProbeResponder(roomName: String, port: Int) {
        probeListenJob?.cancel()
        probeListenJob = scope.launch {
            var udp: DatagramSocket? = null
            runCatching {
                udp = DatagramSocket(null).apply {
                    reuseAddress = true
                    broadcast = true
                    bind(InetSocketAddress(LanProtocol.DISCOVERY_UDP_PORT))
                    soTimeout = 2000
                }
                val buf = ByteArray(256)
                while (isActive && isRunning) {
                    val pkt = DatagramPacket(buf, buf.size)
                    val got = runCatching { udp?.receive(pkt); true }.getOrDefault(false)
                    if (got && pkt.length > 0) {
                        val msg = String(pkt.data, 0, pkt.length, Charsets.UTF_8)
                        if (msg.startsWith(LanProtocol.PROBE_PREFIX)) {
                            val ip = LanProtocol.getLocalIpv4Address().also { localIp = it }
                            val reply = LanProtocol.encodeBeacon(roomName, ip, port).toByteArray(Charsets.UTF_8)
                            runCatching {
                                udp?.send(DatagramPacket(reply, reply.size, pkt.address, pkt.port))
                            }
                            runCatching {
                                udp?.send(DatagramPacket(reply, reply.size, pkt.address, LanProtocol.DISCOVERY_UDP_PORT))
                            }
                        }
                    }
                }
            }
            runCatching { udp?.close() }
        }
    }

    private fun startKeepalive() {
        keepaliveJob?.cancel()
        keepaliveJob = scope.launch {
            while (isActive && isRunning) {
                delay(5000L)
                if (clients.isNotEmpty()) {
                    broadcast(LanPacket(type = LanProtocol.PKT_PING))
                }
            }
        }
    }

    private fun handleClient(socket: Socket) {
        scope.launch {
            var playerId: String? = null
            try {
                socket.tcpNoDelay = true
                socket.keepAlive = true
                val r = BufferedReader(InputStreamReader(socket.getInputStream()))
                val w = BufferedWriter(OutputStreamWriter(socket.getOutputStream()))
                while (isRunning && !socket.isClosed) {
                    val line = r.readLine() ?: break
                    val pkt = LanProtocol.decodePacket(line) ?: continue
                    if (pkt.type == LanProtocol.PKT_PING) {
                        sendDirect(w, LanPacket(type = LanProtocol.PKT_PONG))
                        continue
                    }
                    if (pkt.type == LanProtocol.PKT_PONG) continue
                    if (pkt.type == LanProtocol.PKT_JOIN) {
                        val join = LanProtocol.decodeJoin(pkt.payloadJson) ?: continue
                        if (clients.size >= LanProtocol.MAX_PLAYERS - 1 && !clients.containsKey(join.playerId)) break
                        playerId = join.playerId
                        // Replace stale socket if player reconnects after minimizing/reopening!
                        clients.put(join.playerId, ClientConn(socket, w))?.let { old ->
                            if (old.socket !== socket) runCatching { old.socket.close() }
                        }
                        onCountChanged(clients.size + 1)
                        lastRunSnapshot?.let { snap ->
                            sendDirect(w, LanPacket(type = LanProtocol.PKT_RUN_SNAPSHOT, payloadJson = LanProtocol.encodeRun(snap)))
                        }
                    }
                    val id = playerId ?: pkt.senderId
                    if (id.isNotBlank()) onPacket(id, pkt)
                }
            } catch (_: Exception) {
            } finally {
                playerId?.let { id ->
                    // Only remove if this exact socket is still registered
                    if (clients[id]?.socket === socket) {
                        clients.remove(id)
                        onCountChanged(clients.size + 1)
                    }
                }
                runCatching { socket.close() }
            }
        }
    }

    fun broadcastRun(run: RunSnapshot) {
        lastRunSnapshot = run
        if (clients.isEmpty()) return
        val json = LanProtocol.encodeRun(run)
        val pkt = LanPacket(type = LanProtocol.PKT_RUN_SNAPSHOT, payloadJson = json)
        broadcast(pkt)
    }

    fun broadcastStatus(text: String) {
        if (clients.isEmpty()) return
        broadcast(LanPacket(type = LanProtocol.PKT_STATUS_TEXT, payloadJson = text))
    }

    private fun sendDirect(writer: BufferedWriter, pkt: LanPacket) {
        val raw = LanProtocol.encodePacket(pkt)
        runCatching {
            synchronized(writer) {
                writer.write(raw)
                writer.newLine()
                writer.flush()
            }
        }
    }

    private fun broadcast(pkt: LanPacket) {
        val raw = LanProtocol.encodePacket(pkt)
        scope.launch {
            clients.entries.toList().forEach { (id, c) ->
                val ok = runCatching {
                    synchronized(c.writer) {
                        c.writer.write(raw)
                        c.writer.newLine()
                        c.writer.flush()
                    }
                }.isSuccess
                if (!ok) {
                    clients.remove(id)
                    runCatching { c.socket.close() }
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
        beaconJob?.cancel()
        probeListenJob?.cancel()
        keepaliveJob?.cancel()
        acceptJob?.cancel()
        clients.values.forEach { runCatching { it.socket.close() } }
        clients.clear()
        runCatching { serverSocket?.close() }
        serverSocket = null
        regListener?.let { runCatching { nsdManager?.unregisterService(it) } }
        regListener = null
        releaseMulticastLock()
    }
}
