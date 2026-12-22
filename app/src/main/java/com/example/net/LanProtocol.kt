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
    const val PKT_DAY_VOTE = "DAY_VOTE"
    const val PKT_BATTLE_SKILL = "BATTLE_SKILL"
    const val PKT_BATTLE_ORDER = "BATTLE_ORDER"
    const val PKT_REPAIR = "REPAIR"
    const val PKT_REVIVE = "REVIVE"
    const val PKT_TOGGLE_LONE_WOLF = "LONE_WOLF"
    const val PKT_BETRAY_SKIM = "BETRAY_SKIM"
    const val PKT_STATUS_TEXT = "STATUS"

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
