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
    const val MAX_PLAYERS = 4

    const val PKT_JOIN = "JOIN"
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
}
