package com.example.net

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.util.Log
import com.example.data.DiscoveredRoom
import com.example.data.LanJoinPayload
import com.example.data.LanPacket
import com.example.data.RunSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetSocketAddress
import java.net.Socket

private const val TAG = "LanClient"

class LanClient(
    private val context: Context,
    private val onRunReceived: (RunSnapshot) -> Unit,
    private val onStatusText: (String) -> Unit,
    private val onConnectionChanged: (Boolean, String?) -> Unit
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var socket: Socket? = null
    private var writer: BufferedWriter? = null
    private var readerJob: Job? = null
    private var udpListenJob: Job? = null
    private var udpProbeJob: Job? = null
    private var subnetScanJob: Job? = null
    private var keepaliveJob: Job? = null
    private var nsdManager: NsdManager? = null
    private var discListener: NsdManager.DiscoveryListener? = null
    private var multicastLock: WifiManager.MulticastLock? = null
    private var lastEndpoint: Pair<String, Int>? = null
    private var lastJoin: LanJoinPayload? = null

    private val _rooms = MutableStateFlow<List<DiscoveredRoom>>(emptyList())
    val discoveredRooms: StateFlow<List<DiscoveredRoom>> = _rooms.asStateFlow()

    @Volatile var isConnected = false
        private set

    fun startDiscovery() {
        stopDiscovery()
        _rooms.value = emptyList()
        runCatching {
            val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            multicastLock = wifi.createMulticastLock("fc_mdns").apply {
                setReferenceCounted(false)
                acquire()
            }
        }
        // Primary discovery: UDP broadcast beacons (works across hotspots & all Android devices!)
        udpListenJob = scope.launch {
            var udp: DatagramSocket? = null
            runCatching {
                udp = DatagramSocket(null).apply {
                    reuseAddress = true
                    broadcast = true
                    bind(InetSocketAddress(LanProtocol.DISCOVERY_UDP_PORT))
                    soTimeout = 2000
                }
                val buf = ByteArray(512)
                while (isActive) {
                    val pkt = DatagramPacket(buf, buf.size)
                    val got = runCatching { udp?.receive(pkt); true }.getOrDefault(false)
                    if (got && pkt.length > 0) {
                        val msg = String(pkt.data, 0, pkt.length, Charsets.UTF_8)
                        val decoded = LanProtocol.decodeBeacon(msg)
                        if (decoded != null) {
                            val (name, ip, port) = decoded
                            val finalIp = ip.takeIf { it != "127.0.0.1" && it.isNotBlank() }
                                ?: pkt.address?.hostAddress.orEmpty()
                            if (finalIp.isNotBlank()) {
                                val room = DiscoveredRoom(name, finalIp, port)
                                addRoom(room)
                            }
                        }
                    }
                }
            }
            runCatching { udp?.close() }
        }
        // Active UDP probe: asks any host on Wi-Fi/hotspot to reply via unicast!
        udpProbeJob = scope.launch {
            var sender: DatagramSocket? = null
            runCatching {
                sender = DatagramSocket().apply { broadcast = true }
                val probeBytes = LanProtocol.PROBE_PREFIX.toByteArray(Charsets.UTF_8)
                while (isActive) {
                    LanProtocol.getBroadcastAddresses().forEach { addr ->
                        runCatching {
                            sender?.send(DatagramPacket(probeBytes, probeBytes.size, addr, LanProtocol.DISCOVERY_UDP_PORT))
                        }
                    }
                    delay(2000L)
                }
            }
            runCatching { sender?.close() }
        }
        // Quiet /24 subnet TCP port fallback (handles AP isolation / blocked UDP broadcast)
        subnetScanJob = scope.launch {
            val myIp = LanProtocol.getLocalIpv4Address()
            val prefix = myIp.substringBeforeLast(".", missingDelimiterValue = "")
            if (prefix.isBlank() || myIp == "127.0.0.1") return@launch
            val candidates = (1..254).map { "$prefix.$it" }.filter { it != myIp }
            candidates.chunked(24).forEach { batch ->
                if (!isActive) return@launch
                val jobs = batch.map { ip ->
                    launch {
                        val reachable = runCatching {
                            Socket().use { s ->
                                s.connect(InetSocketAddress(ip, LanProtocol.DEFAULT_PORT), 220)
                                true
                            }
                        }.getOrDefault(false)
                        if (reachable) {
                            addRoom(DiscoveredRoom("Refugio LAN ($ip)", ip, LanProtocol.DEFAULT_PORT))
                        }
                    }
                }
                jobs.forEach { it.join() }
            }
        }
        // Secondary discovery: mDNS NsdManager fallback
        runCatching {
            val mgr = context.getSystemService(Context.NSD_SERVICE) as NsdManager
            nsdManager = mgr
            val listener = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(regType: String) {}
                override fun onServiceFound(service: NsdServiceInfo) {
                    if (!service.serviceType.contains("freccero")) return
                    @Suppress("DEPRECATION")
                    mgr.resolveService(service, object : NsdManager.ResolveListener {
                        override fun onResolveFailed(info: NsdServiceInfo, code: Int) {}
                        override fun onServiceResolved(info: NsdServiceInfo) {
                            val ip = info.host?.hostAddress ?: return
                            val name = info.serviceName.removePrefix("FrecuenciaCero-")
                            addRoom(DiscoveredRoom(name, ip, info.port))
                        }
                    })
                }
                override fun onServiceLost(service: NsdServiceInfo) {
                    val name = service.serviceName.removePrefix("FrecuenciaCero-")
                    _rooms.value = _rooms.value.filterNot { it.roomName == name }
                }
                override fun onDiscoveryStopped(serviceType: String) {}
                override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {}
                override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
            }
            discListener = listener
            mgr.discoverServices(LanProtocol.SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        }
    }

    private fun addRoom(room: DiscoveredRoom) {
        val current = _rooms.value
        if (current.none { it.hostIp == room.hostIp && it.port == room.port }) {
            _rooms.value = current + room
        }
    }

    fun stopDiscovery() {
        udpListenJob?.cancel()
        udpListenJob = null
        udpProbeJob?.cancel()
        udpProbeJob = null
        subnetScanJob?.cancel()
        subnetScanJob = null
        discListener?.let { runCatching { nsdManager?.stopServiceDiscovery(it) } }
        discListener = null
        runCatching { multicastLock?.release() }
        multicastLock = null
    }

    fun connect(hostIp: String, port: Int, join: LanJoinPayload) {
        lastEndpoint = hostIp.trim() to port
        lastJoin = join
        disconnect(clearReconnect = false)
        readerJob = scope.launch {
            try {
                val sock = Socket()
                sock.tcpNoDelay = true
                sock.keepAlive = true
                sock.connect(InetSocketAddress(hostIp.trim(), port), 6000)
                socket = sock
                val w = BufferedWriter(OutputStreamWriter(sock.getOutputStream()))
                val r = BufferedReader(InputStreamReader(sock.getInputStream()))
                writer = w
                isConnected = true
                onConnectionChanged(true, null)

                send(LanPacket(LanProtocol.PKT_JOIN, join.playerId, LanProtocol.encodeJoin(join)))
                startKeepalive()

                while (isConnected && !sock.isClosed) {
                    val line = r.readLine() ?: break
                    val pkt = LanProtocol.decodePacket(line) ?: continue
                    when (pkt.type) {
                        LanProtocol.PKT_PING -> send(LanPacket(type = LanProtocol.PKT_PONG, senderId = join.playerId))
                        LanProtocol.PKT_PONG -> {}
                        LanProtocol.PKT_RUN_SNAPSHOT -> LanProtocol.decodeRun(pkt.payloadJson)?.let(onRunReceived)
                        LanProtocol.PKT_STATUS_TEXT -> onStatusText(pkt.payloadJson)
                    }
                }
                if (isConnected) {
                    isConnected = false
                    onConnectionChanged(false, "Conexión Wi-Fi interrumpida. Puedes reconectar.")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Connect failed", e)
                isConnected = false
                onConnectionChanged(false, "No se pudo conectar a $hostIp:$port.")
            } finally {
                keepaliveJob?.cancel()
            }
        }
    }

    fun reconnectLast(): Boolean {
        val ep = lastEndpoint ?: return false
        val j = lastJoin ?: return false
        connect(ep.first, ep.second, j)
        return true
    }

    private fun startKeepalive() {
        keepaliveJob?.cancel()
        keepaliveJob = scope.launch {
            while (isActive && isConnected) {
                delay(5000L)
                if (isConnected) {
                    send(LanPacket(type = LanProtocol.PKT_PING, senderId = lastJoin?.playerId.orEmpty()))
                }
            }
        }
    }

    fun send(packet: LanPacket) {
        val w = writer ?: return
        val raw = LanProtocol.encodePacket(packet)
        scope.launch {
            runCatching {
                synchronized(w) {
                    w.write(raw)
                    w.newLine()
                    w.flush()
                }
            }.onFailure {
                isConnected = false
                onConnectionChanged(false, "Se perdió la conexión con el anfitrión.")
            }
        }
    }

    fun disconnect(clearReconnect: Boolean = true) {
        isConnected = false
        keepaliveJob?.cancel()
        readerJob?.cancel()
        runCatching { socket?.close() }
        socket = null
        writer = null
        if (clearReconnect) {
            lastEndpoint = null
            lastJoin = null
        }
    }
}
