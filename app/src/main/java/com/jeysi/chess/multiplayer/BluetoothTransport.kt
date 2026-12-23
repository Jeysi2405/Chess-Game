package com.jeysi.chess.multiplayer

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.jeysi.chess.engine.PieceColor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.UUID

class BluetoothTransport(
    private val context: Context,
    private val onStateChanged: (ConnectionState) -> Unit,
    private val onMessageReceived: (WireMessage) -> Unit,
    private val onPeersUpdated: (List<DiscoveredPeer>) -> Unit,
    private val onScanningChanged: (Boolean) -> Unit
) {
    companion object {
        val APP_UUID: UUID = UUID.fromString("8c5a2d10-4b3e-4e9a-9f12-7c8d9e0f1a2b")
        private const val SERVICE_NAME = "PocketChessBT"

        fun requiredPermissions(): Array<String> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_ADVERTISE
            )
        } else {
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        }

        fun hasPermissions(context: Context): Boolean = requiredPermissions().all { perm ->
            ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val adapter: BluetoothAdapter?
        get() = (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter

    private var serverSocket: BluetoothServerSocket? = null
    private var clientSocket: BluetoothSocket? = null
    private var writer: BufferedWriter? = null
    private var connectionJob: Job? = null
    private val writeLock = Any()

    private val discoveredMap = linkedMapOf<String, DiscoveredPeer>()
    private var receiverRegistered = false

    private val discoveryReceiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                BluetoothDevice.ACTION_FOUND -> {
                    val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                    if (device != null && hasPermissions(context)) {
                        val addr = device.address ?: return
                        val name = device.name?.takeIf { it.isNotBlank() } ?: "Bluetooth Device"
                        discoveredMap[addr] = DiscoveredPeer(
                            id = addr,
                            name = name,
                            address = addr,
                            transport = MultiplayerTransportType.BLUETOOTH,
                            isPaired = device.bondState == BluetoothDevice.BOND_BONDED
                        )
                        emitPeers()
                    }
                }
                BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
                    onScanningChanged(false)
                }
            }
        }
    }

    fun isBluetoothAvailable(): Boolean = adapter != null
    fun isBluetoothEnabled(): Boolean = adapter?.isEnabled == true

    @SuppressLint("MissingPermission")
    fun refreshPairedDevices() {
        if (!hasPermissions(context)) return
        val bt = adapter ?: return
        discoveredMap.clear()
        bt.bondedDevices?.forEach { device ->
            val addr = device.address ?: return@forEach
            val name = device.name?.takeIf { it.isNotBlank() } ?: addr
            discoveredMap[addr] = DiscoveredPeer(
                id = addr,
                name = name,
                address = addr,
                transport = MultiplayerTransportType.BLUETOOTH,
                isPaired = true
            )
        }
        emitPeers()
    }

    @SuppressLint("MissingPermission")
    fun startDiscovery() {
        if (!hasPermissions(context)) {
            onStateChanged(ConnectionState.Error("Bluetooth permissions are required"))
            return
        }
        val bt = adapter
        if (bt == null || !bt.isEnabled) {
            onStateChanged(ConnectionState.Error("Turn on Bluetooth first"))
            return
        }
        refreshPairedDevices()
        registerReceiverIfNeeded()
        if (bt.isDiscovering) bt.cancelDiscovery()
        val started = bt.startDiscovery()
        onScanningChanged(started)
    }

    @SuppressLint("MissingPermission")
    fun stopDiscovery() {
        if (hasPermissions(context)) {
            runCatching {
                if (adapter?.isDiscovering == true) adapter?.cancelDiscovery()
            }
        }
        onScanningChanged(false)
        unregisterReceiverIfNeeded()
    }

    @SuppressLint("MissingPermission")
    fun startHosting(playerName: String, hostColor: PieceColor, timeControlId: String) {
        if (!hasPermissions(context)) {
            onStateChanged(ConnectionState.Error("Bluetooth permissions are required"))
            return
        }
        val bt = adapter
        if (bt == null || !bt.isEnabled) {
            onStateChanged(ConnectionState.Error("Turn on Bluetooth to host a match"))
            return
        }
        disconnect()
        val deviceName = runCatching { bt.name }.getOrNull()?.takeIf { it.isNotBlank() } ?: "This Phone"
        onStateChanged(
            ConnectionState.Hosting(
                transport = MultiplayerTransportType.BLUETOOTH,
                localInfo = "Bluetooth: $deviceName",
                hostColor = hostColor,
                timeControlId = timeControlId
            )
        )

        connectionJob = scope.launch {
            try {
                val ss = bt.listenUsingRfcommWithServiceRecord(SERVICE_NAME, APP_UUID)
                serverSocket = ss
                val socket = ss.accept()
                runCatching { ss.close() }
                serverSocket = null
                clientSocket = socket

                setupStreamsAndRead(
                    socket = socket,
                    role = MultiplayerRole.HOST,
                    localPlayerName = playerName,
                    hostColor = hostColor,
                    timeControlId = timeControlId
                )
            } catch (e: Exception) {
                if (isActive) {
                    onStateChanged(
                        ConnectionState.Error("Bluetooth host stopped: ${e.message ?: "Connection cancelled"}")
                    )
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun connectToDevice(address: String, displayName: String, playerName: String) {
        if (!hasPermissions(context)) {
            onStateChanged(ConnectionState.Error("Bluetooth permissions are required"))
            return
        }
        val bt = adapter
        if (bt == null || !bt.isEnabled) {
            onStateChanged(ConnectionState.Error("Turn on Bluetooth to connect"))
            return
        }
        disconnect()
        onStateChanged(ConnectionState.Connecting(displayName))

        connectionJob = scope.launch {
            try {
                if (bt.isDiscovering) bt.cancelDiscovery()
                val device = bt.getRemoteDevice(address)
                val socket = device.createRfcommSocketToServiceRecord(APP_UUID)
                clientSocket = socket
                socket.connect()

                setupStreamsAndRead(
                    socket = socket,
                    role = MultiplayerRole.GUEST,
                    localPlayerName = playerName,
                    hostColor = PieceColor.WHITE,
                    timeControlId = "rapid_10_0"
                )
            } catch (e: Exception) {
                if (isActive) {
                    onStateChanged(
                        ConnectionState.Error(
                            "Could not connect to $displayName. Make sure the other phone is hosting a Bluetooth match."
                        )
                    )
                }
            }
        }
    }

    private suspend fun setupStreamsAndRead(
        socket: BluetoothSocket,
        role: MultiplayerRole,
        localPlayerName: String,
        hostColor: PieceColor,
        timeControlId: String
    ) {
        val reader = BufferedReader(InputStreamReader(socket.inputStream, Charsets.UTF_8))
        val bw = BufferedWriter(OutputStreamWriter(socket.outputStream, Charsets.UTF_8))
        synchronized(writeLock) {
            writer = bw
        }

        if (role == MultiplayerRole.HOST) {
            send(WireMessage.Hello(localPlayerName, hostColor, timeControlId))
        }

        try {
            while (scope.isActive && socket.isConnected) {
                val line = reader.readLine() ?: break
                val msg = WireMessage.fromJsonLine(line) ?: continue
                when (msg) {
                    is WireMessage.Hello -> {
                        if (role == MultiplayerRole.GUEST) {
                            send(WireMessage.HelloAck(localPlayerName))
                            onStateChanged(
                                ConnectionState.Connected(
                                    transport = MultiplayerTransportType.BLUETOOTH,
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
                                    transport = MultiplayerTransportType.BLUETOOTH,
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
            if (scope.isActive) {
                onStateChanged(ConnectionState.Error("Bluetooth opponent disconnected"))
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

    fun disconnect() {
        stopDiscovery()
        connectionJob?.cancel(); connectionJob = null
        synchronized(writeLock) {
            runCatching { writer?.close() }
            writer = null
        }
        runCatching { clientSocket?.close() }; clientSocket = null
        runCatching { serverSocket?.close() }; serverSocket = null
    }

    private fun emitPeers() {
        val sorted = discoveredMap.values.sortedWith(
            compareByDescending<DiscoveredPeer> { it.isPaired }.thenBy { it.name.lowercase() }
        )
        onPeersUpdated(sorted)
    }

    private fun registerReceiverIfNeeded() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_FOUND)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(discoveryReceiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            context.registerReceiver(discoveryReceiver, filter)
        }
        receiverRegistered = true
    }

    private fun unregisterReceiverIfNeeded() {
        if (!receiverRegistered) return
        runCatching { context.unregisterReceiver(discoveryReceiver) }
        receiverRegistered = false
    }
}
