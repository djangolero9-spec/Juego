package com.example.net

import com.example.data.LanJoinPayload
import com.example.data.LanPacket
import com.example.data.RunSnapshot
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.net.Inet4Address
import java.net.NetworkInterface

object LanProtocol {
    const val SERVICE_TYPE = "_freccero._tcp."
    const val DEFAULT_PORT = 47890
    const val DISCOVERY_UDP_PORT = 47891
    const val BEACON_PREFIX = "FC86_BEACON|"
    const val PROBE_PREFIX = "FC86_PROBE"
    const val MAX_PLAYERS = 4

    const val PKT_JOIN = "JOIN"
    const val PKT_PING = "PING"
    const val PKT_PONG = "PONG"
    const val PKT_RUN_SNAPSHOT = "RUN_SNAPSHOT"
    const val PKT_STATUS_TEXT = "STATUS"
    const val PKT_UPGRADE_ROOM = "UPGRADE_ROOM"
    const val PKT_REPAIR = "REPAIR"
    const val PKT_USE_ITEM = "USE_ITEM"
    const val PKT_EXPLORE_SOLO = "EXPLORE_SOLO"
    const val PKT_EXPLORE_GROUP = "EXPLORE_GROUP"
    const val PKT_CREATE_REQ = "CREATE_REQ"
    const val PKT_RESPOND_REQ = "RESPOND_REQ"
    const val PKT_DAY_EVENT_CHOICE = "DAY_CHOICE"
    const val PKT_REST = "REST"
    const val PKT_GUARD = "GUARD"
    const val PKT_DISMISS_PROLOGUE = "DISMISS_PROLOGUE"
    const val PKT_END_TURN = "END_TURN"
    const val PKT_NIGHT_ACTION = "NIGHT_ACTION"
    const val PKT_REQUEST_DAY_EVENT = "REQ_DAY_EVENT"
    const val PKT_EXPEDITION_RETREAT = "EXP_RETREAT"
    const val PKT_SURRENDER = "SURRENDER"

    private val moshi: Moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val packetAdapter = moshi.adapter(LanPacket::class.java)
    private val runAdapter = moshi.adapter(RunSnapshot::class.java)
    private val joinAdapter = moshi.adapter(LanJoinPayload::class.java)

    fun encodePacket(p: LanPacket): String = packetAdapter.toJson(p)
    fun decodePacket(line: String): LanPacket? = runCatching { packetAdapter.fromJson(line) }.getOrNull()

    fun encodeRun(r: RunSnapshot): String = runAdapter.toJson(r)
    fun decodeRun(json: String): RunSnapshot? = runCatching { runAdapter.fromJson(json) }.getOrNull()

    fun encodeJoin(j: LanJoinPayload): String = joinAdapter.toJson(j)
    fun decodeJoin(json: String): LanJoinPayload? = runCatching { joinAdapter.fromJson(json) }.getOrNull()

    fun encodeBeacon(roomName: String, ip: String, port: Int): String =
        "${BEACON_PREFIX}${roomName.replace("|", " ").take(24)}|$ip|$port"

    fun decodeBeacon(raw: String): Triple<String, String, Int>? {
        if (!raw.startsWith(BEACON_PREFIX)) return null
        val parts = raw.removePrefix(BEACON_PREFIX).split("|")
        if (parts.size < 3) return null
        val port = parts[2].toIntOrNull() ?: return null
        return Triple(parts[0], parts[1], port)
    }

    fun getLocalIpv4Address(): String = runCatching {
        val interfaces = NetworkInterface.getNetworkInterfaces()
        while (interfaces.hasMoreElements()) {
            val iface = interfaces.nextElement()
            if (!iface.isUp || iface.isLoopback) continue
            val addrs = iface.inetAddresses
            while (addrs.hasMoreElements()) {
                val addr = addrs.nextElement()
                if (addr is Inet4Address && !addr.isLoopbackAddress) {
                    val ip = addr.hostAddress.orEmpty()
                    if (ip.startsWith("192.168.") || ip.startsWith("10.") || ip.startsWith("172.")) return ip
                }
            }
        }
        "127.0.0.1"
    }.getOrDefault("127.0.0.1")

    fun getBroadcastAddresses(): List<Inet4Address> = runCatching {
        val list = mutableListOf<Inet4Address>()
        val interfaces = NetworkInterface.getNetworkInterfaces()
        while (interfaces.hasMoreElements()) {
            val iface = interfaces.nextElement()
            if (!iface.isUp || iface.isLoopback) continue
            iface.interfaceAddresses.forEach { ia ->
                val bcast = ia.broadcast
                if (bcast is Inet4Address) list.add(bcast)
            }
        }
        runCatching { list.add(Inet4Address.getByName("255.255.255.255") as Inet4Address) }
        list.distinct()
    }.getOrDefault(emptyList())
}
