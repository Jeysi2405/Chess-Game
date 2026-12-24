package com.jeysi.chess.multiplayer

import android.content.Context
import android.net.wifi.WifiManager
import com.jeysi.chess.engine.PieceColor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketTimeoutException

class WifiHotspotTransport(
    private val context: Context,
    private val onStateChanged: (ConnectionState) -> Unit,
    private val onMessageReceived: (WireMessage) -> Unit,
    private val onPeersUpdated: (List<DiscoveredPeer>) -> Unit
) {
    companion object {
        const val GAME_PORT = 47652
        const val BEACON_PORT = 47653
        private const val BEACON_MAGIC = "POCKET_CHESS_HOST_V1"
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var serverSocket: ServerSocket? = null
    private var clientSocket: Socket? = null
    private var writer: BufferedWriter? = null
    private var hostJob: Job? = null
    private var beaconJob: Job? = null
    private var discoveryJob: Job? = null
    private var readerJob: Job? = null
    private var multicastLock: WifiManager.MulticastLock? = null

    private val writeLock = Any()
    @Volatile
    private var intentionalDisconnect = false

    fun getLocalIpAddresses(): List<String> {
        val preferred = mutableListOf<String>()
        val fallback = mutableListOf<String>()
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
            for (ni in interfaces) {
                if (!ni.isUp || ni.isLoopback) continue
                val name = ni.name.lowercase()
                val isWifiOrAp = name.contains("wlan") || name.contains("ap") ||
                    name.contains("swlan") || name.contains("softap") ||
                    name.contains("tether") || name.contains("rndis")
                for (addr in ni.inetAddresses.toList()) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress && !addr.isLinkLocalAddress) {
                        val ip = addr.hostAddress ?: continue
                        if (isWifiOrAp) preferred.add(ip) else fallback.add(ip)
                    }
                }
            }
        } catch (_: Exception) {
        }
        return (preferred + fallback).distinct()
    }

    /**
     * When connected to another phone's Wi-Fi Hotspot, the hotspot host is typically the DHCP gateway.
     */
    @Suppress("DEPRECATION")
    fun guessHotspotHostIp(): String {
        try {
            val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            val gw = wifiManager?.dhcpInfo?.gateway ?: 0
            if (gw != 0) {
                val ip = "${gw and 0xFF}.${(gw shr 8) and 0xFF}.${(gw shr 16) and 0xFF}.${(gw shr 24) and 0xFF}"
                if (ip != "0.0.0.0") return ip
            }
        } catch (_: Exception) {
        }
        return "192.168.43.1"
    }

    fun startHosting(playerName: String, hostColor: PieceColor, timeControlId: String) {
        disconnect()
        intentionalDisconnect = false
        val ips = getLocalIpAddresses()
        val displayIp = ips.firstOrNull() ?: "Enable Wi-Fi or Hotspot"
        onStateChanged(
            ConnectionState.Hosting(
                transport = MultiplayerTransportType.HOTSPOT_WIFI,
                localInfo = "$displayIp:$GAME_PORT",
                hostColor = hostColor,
                timeControlId = timeControlId
            )
        )

        beaconJob = scope.launch {
            broadcastHostBeacon(playerName, hostColor, timeControlId)
        }

        hostJob = scope.launch {
            var ss: ServerSocket? = null
            try {
                ss = ServerSocket().apply {
                    reuseAddress = true
                    bind(InetSocketAddress(GAME_PORT))
                }
                serverSocket = ss
                val accepted = ss.accept()
                runCatching { ss.close() }
                serverSocket = null
                ss = null
                accepted.tcpNoDelay = true
                clientSocket = accepted
                beaconJob?.cancel()

                setupStreamsAndRead(
                    socket = accepted,
                    role = MultiplayerRole.HOST,
                    localPlayerName = playerName,
                    hostColor = hostColor,
                    timeControlId = timeControlId
                )
            } catch (e: Exception) {
                if (isActive && !intentionalDisconnect) {
                    onStateChanged(ConnectionState.Error("Host stopped: ${e.message ?: "Socket error"}"))
                }
            } finally {
                runCatching { ss?.close() }
                if (serverSocket === ss) serverSocket = null
            }
        }
    }

    fun startDiscovery() {
        stopDiscovery()
        discoveryJob = scope.launch {
            val peers = linkedMapOf<String, DiscoveredPeer>()
            var udpSocket: DatagramSocket? = null
            try {
                val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                multicastLock = wifiManager?.createMulticastLock("PocketChessDiscovery")?.apply {
                    setReferenceCounted(false)
                    acquire()
                }
                udpSocket = DatagramSocket(null).apply {
                    reuseAddress = true
                    broadcast = true
                    soTimeout = 1500
                    bind(InetSocketAddress(BEACON_PORT))
                }
                val buf = ByteArray(1024)
                val localIps = getLocalIpAddresses().toSet()

                while (isActive) {
                    try {
                        val packet = DatagramPacket(buf, buf.size)
                        udpSocket.receive(packet)
                        val senderIp = packet.address.hostAddress ?: continue
                        if (senderIp in localIps) continue

                        val payload = String(packet.data, 0, packet.length, Charsets.UTF_8)
                        val json = JSONObject(payload)
                        if (json.optString("magic") != BEACON_MAGIC) continue

                        val peer = DiscoveredPeer(
                            id = senderIp,
                            name = json.optString("name", "Chess Host"),
                            address = senderIp,
                            transport = MultiplayerTransportType.HOTSPOT_WIFI,
                            timeControlId = json.optString("timeControlId", "rapid_10_0"),
                            hostColor = runCatching {
                                PieceColor.valueOf(json.optString("hostColor", "WHITE"))
                            }.getOrDefault(PieceColor.WHITE),
                            lastSeenMs = System.currentTimeMillis()
                        )
                        peers[senderIp] = peer
                    } catch (_: SocketTimeoutException) {
                        // periodic stale cleanup
                    }
                    val now = System.currentTimeMillis()
                    peers.entries.removeAll { now - it.value.lastSeenMs > 7000L }
                    onPeersUpdated(peers.values.toList())
                }
            } catch (_: Exception) {
            } finally {
                runCatching { udpSocket?.close() }
                runCatching {
                    if (multicastLock?.isHeld == true) multicastLock?.release()
                }
                multicastLock = null
            }
        }
    }

    fun stopDiscovery() {
        discoveryJob?.cancel()
        discoveryJob = null
    }

    fun connectToHost(hostIp: String, playerName: String) {
        val cleanIp = hostIp.trim().substringBefore(":")
        if (cleanIp.isBlank()) {
            onStateChanged(ConnectionState.Error("Enter a valid host IP address"))
            return
        }
        disconnect()
        intentionalDisconnect = false
        onStateChanged(ConnectionState.Connecting(cleanIp))

        readerJob = scope.launch {
            try {
                val socket = Socket()
                socket.connect(InetSocketAddress(cleanIp, GAME_PORT), 6000)
                socket.tcpNoDelay = true
                clientSocket = socket

                setupStreamsAndRead(
                    socket = socket,
                    role = MultiplayerRole.GUEST,
                    localPlayerName = playerName,
                    hostColor = PieceColor.WHITE,
                    timeControlId = "rapid_10_0"
                )
            } catch (e: Exception) {
                if (isActive && !intentionalDisconnect) {
                    onStateChanged(
                        ConnectionState.Error(
                            "Could not connect to $cleanIp: ${e.message ?: "Make sure both phones are on the same Wi-Fi or hotspot"}"
                        )
                    )
                }
            }
        }
    }

    private suspend fun setupStreamsAndRead(
        socket: Socket,
        role: MultiplayerRole,
        localPlayerName: String,
        hostColor: PieceColor,
        timeControlId: String
    ) {
        val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
        val bw = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8))
        synchronized(writeLock) {
            writer = bw
        }

        if (role == MultiplayerRole.HOST) {
            send(WireMessage.Hello(localPlayerName, hostColor, timeControlId))
        }

        try {
            while (currentCoroutineContext().isActive && !socket.isClosed) {
                val line = reader.readLine() ?: break
                val msg = WireMessage.fromJsonLine(line) ?: continue
                when (msg) {
                    is WireMessage.Hello -> {
                        if (role == MultiplayerRole.GUEST) {
                            send(WireMessage.HelloAck(localPlayerName))
                            onStateChanged(
                                ConnectionState.Connected(
                                    transport = MultiplayerTransportType.HOTSPOT_WIFI,
                                    role = MultiplayerRole.GUEST,
                                    peerName = msg.playerName,
                                    localColor = msg.hostColor.opposite(),
                                    timeControlId = msg.timeControlId
                                )
                            )
                        }
                    }
                    is WireMessage.HelloAck -> {
                        if (role == MultiplayerRole.HOST) {
                            onStateChanged(
                                ConnectionState.Connected(
                                    transport = MultiplayerTransportType.HOTSPOT_WIFI,
                                    role = MultiplayerRole.HOST,
                                    peerName = msg.playerName,
                                    localColor = hostColor,
                                    timeControlId = timeControlId
                                )
                            )
                        }
                    }
                    else -> onMessageReceived(msg)
                }
            }
        } catch (_: Exception) {
        } finally {
            runCatching { socket.close() }
            if (currentCoroutineContext().isActive && !intentionalDisconnect) {
                onStateChanged(ConnectionState.Error("Opponent disconnected"))
            }
        }
    }

    fun send(message: WireMessage) {
        scope.launch {
            try {
                synchronized(writeLock) {
                    writer?.apply {
                        write(message.toJsonLine())
                        newLine()
                        flush()
                    }
                }
            } catch (_: Exception) {
            }
        }
    }

    private suspend fun broadcastHostBeacon(
        playerName: String,
        hostColor: PieceColor,
        timeControlId: String
    ) {
        val payload = JSONObject().apply {
            put("magic", BEACON_MAGIC)
            put("name", playerName)
            put("hostColor", hostColor.name)
            put("timeControlId", timeControlId)
            put("port", GAME_PORT)
        }.toString().toByteArray(Charsets.UTF_8)

        var socket: DatagramSocket? = null
        try {
            socket = DatagramSocket().apply { broadcast = true }
            while (scope.isActive) {
                val targets = mutableSetOf<InetAddress>()
                runCatching { targets.add(InetAddress.getByName("255.255.255.255")) }
                runCatching {
                    val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
                    for (ni in interfaces) {
                        if (!ni.isUp || ni.isLoopback) continue
                        for (ia in ni.interfaceAddresses) {
                            ia.broadcast?.let { targets.add(it) }
                        }
                    }
                }
                for (target in targets) {
                    runCatching {
                        socket.send(DatagramPacket(payload, payload.size, target, BEACON_PORT))
                    }
                }
                delay(1200L)
            }
        } catch (_: Exception) {
        } finally {
            runCatching { socket?.close() }
        }
    }

    fun disconnect() {
        intentionalDisconnect = true
        beaconJob?.cancel(); beaconJob = null
        hostJob?.cancel(); hostJob = null
        readerJob?.cancel(); readerJob = null
        stopDiscovery()
        synchronized(writeLock) {
            runCatching { writer?.close() }
            writer = null
        }
        runCatching { clientSocket?.close() }; clientSocket = null
        runCatching { serverSocket?.close() }; serverSocket = null
    }

    fun destroy() {
        disconnect()
        scope.cancel()
    }
}
