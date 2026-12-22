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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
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
    private var nsdManager: NsdManager? = null
    private var discListener: NsdManager.DiscoveryListener? = null
    private var multicastLock: WifiManager.MulticastLock? = null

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
                            val room = DiscoveredRoom(name, ip, info.port)
                            if (_rooms.value.none { it.hostIp == ip && it.port == info.port }) {
                                _rooms.value = _rooms.value + room
                            }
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

    fun stopDiscovery() {
        discListener?.let { runCatching { nsdManager?.stopServiceDiscovery(it) } }
        discListener = null
        runCatching { multicastLock?.release() }
        multicastLock = null
    }

    fun connect(hostIp: String, port: Int, join: LanJoinPayload) {
        disconnect()
        readerJob = scope.launch {
            try {
                val sock = Socket()
                sock.connect(InetSocketAddress(hostIp.trim(), port), 6000)
                sock.tcpNoDelay = true
                socket = sock
                val w = BufferedWriter(OutputStreamWriter(sock.getOutputStream()))
                val r = BufferedReader(InputStreamReader(sock.getInputStream()))
                writer = w
                isConnected = true
                onConnectionChanged(true, null)

                send(LanPacket(LanProtocol.PKT_JOIN, join.playerId, LanProtocol.encodeJoin(join)))

                while (isConnected && !sock.isClosed) {
                    val line = r.readLine() ?: break
                    val pkt = LanProtocol.decodePacket(line) ?: continue
                    when (pkt.type) {
                        LanProtocol.PKT_RUN_SNAPSHOT -> LanProtocol.decodeRun(pkt.payloadJson)?.let(onRunReceived)
                        LanProtocol.PKT_STATUS_TEXT -> onStatusText(pkt.payloadJson)
                    }
                }
                if (isConnected) {
                    isConnected = false
                    onConnectionChanged(false, "Conexión Wi-Fi cerrada por el anfitrión.")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Connect failed", e)
                isConnected = false
                onConnectionChanged(false, "No se pudo conectar a $hostIp:$port.")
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
            }
        }
    }

    fun disconnect() {
        isConnected = false
        readerJob?.cancel()
        runCatching { socket?.close() }
        socket = null
        writer = null
    }
}
