package com.jeysi.chess.multiplayer

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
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
import android.os.ParcelUuid
import android.os.Parcelable
import androidx.core.content.ContextCompat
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
    private var scanProbeJob: Job? = null
    private val writeLock = Any()
    private val peersLock = Any()
    @Volatile
    private var intentionalDisconnect = false

    // Verified Chess hosts & eligible paired Android phones/tablets only (no earbuds, TVs, speakers, watches)
    private val eligiblePeersMap = linkedMapOf<String, DiscoveredPeer>()
    private val candidateDevices = linkedMapOf<String, BluetoothDevice>()
    private var receiverRegistered = false

    @SuppressLint("MissingPermission")
    private fun isPhoneOrTablet(device: BluetoothDevice): Boolean {
        val major = device.bluetoothClass?.majorDeviceClass ?: return false
        return major == BluetoothClass.Device.Major.PHONE ||
            major == BluetoothClass.Device.Major.COMPUTER
    }

    @SuppressLint("MissingPermission")
    private fun isCandidateForChessProbe(device: BluetoothDevice): Boolean {
        val name = device.name?.trim()
        if (name.isNullOrBlank()) return false
        val major = device.bluetoothClass?.majorDeviceClass
        return major == BluetoothClass.Device.Major.PHONE ||
            major == BluetoothClass.Device.Major.COMPUTER ||
            major == BluetoothClass.Device.Major.UNCATEGORIZED
    }

    @SuppressLint("MissingPermission")
    private fun hasChessUuid(uuids: Array<ParcelUuid>?): Boolean {
        if (uuids == null) return false
        return uuids.any { it.uuid == APP_UUID }
    }

    private val discoveryReceiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (!hasPermissions(context)) return
            when (intent?.action) {
                BluetoothDevice.ACTION_FOUND -> {
                    val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                    if (device != null && isCandidateForChessProbe(device)) {
                        val addr = device.address ?: return
                        synchronized(peersLock) {
                            candidateDevices[addr] = device
                        }
                        if (hasChessUuid(device.uuids)) {
                            addVerifiedChessHost(device)
                        }
                    }
                }

                BluetoothDevice.ACTION_UUID -> {
                    val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                    val parsed: Array<ParcelUuid>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableArrayExtra(BluetoothDevice.EXTRA_UUID, ParcelUuid::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableArrayExtra(BluetoothDevice.EXTRA_UUID)
                            ?.mapNotNull { it as? ParcelUuid }
                            ?.toTypedArray()
                    }
                    if (device != null && hasChessUuid(parsed)) {
                        addVerifiedChessHost(device)
                    }
                }

                BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
                    probeCandidatesForChessService()
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun addVerifiedChessHost(device: BluetoothDevice) {
        val addr = device.address ?: return
        val name = device.name?.takeIf { it.isNotBlank() } ?: addr
        synchronized(peersLock) {
            eligiblePeersMap[addr] = DiscoveredPeer(
                id = addr,
                name = name,
                address = addr,
                transport = MultiplayerTransportType.BLUETOOTH,
                isPaired = device.bondState == BluetoothDevice.BOND_BONDED,
                isChessHost = true
            )
        }
        emitPeers()
    }

    @SuppressLint("MissingPermission")
    private fun probeCandidatesForChessService() {
        scanProbeJob?.cancel()
        val toProbe = synchronized(peersLock) { candidateDevices.values.toList() }
        if (toProbe.isEmpty()) {
            onScanningChanged(false)
            return
        }
        scanProbeJob = scope.launch {
            for (device in toProbe) {
                if (!isActive) break
                runCatching { device.fetchUuidsWithSdp() }
                delay(220L)
            }
            delay(1800L)
            onScanningChanged(false)
        }
    }

    fun isBluetoothAvailable(): Boolean = adapter != null
    fun isBluetoothEnabled(): Boolean = adapter?.isEnabled == true

    @SuppressLint("MissingPermission")
    fun refreshPairedDevices() {
        if (!hasPermissions(context)) return
        val bt = adapter ?: return
        registerReceiverIfNeeded()

        // Keep already-verified hosts; refresh paired phones/tablets only (filter out headphones/speakers/watches/TVs)
        val bonded = bt.bondedDevices.orEmpty()
        synchronized(peersLock) {
            val existingHosts = eligiblePeersMap.values.filter { it.isChessHost }.associateBy { it.address }
            eligiblePeersMap.clear()
            eligiblePeersMap.putAll(existingHosts)
            candidateDevices.clear()

            bonded.forEach { device ->
                val addr = device.address ?: return@forEach
                val isVerified = hasChessUuid(device.uuids)
                if (isVerified || isPhoneOrTablet(device)) {
                    val name = device.name?.takeIf { it.isNotBlank() } ?: addr
                    eligiblePeersMap[addr] = DiscoveredPeer(
                        id = addr,
                        name = name,
                        address = addr,
                        transport = MultiplayerTransportType.BLUETOOTH,
                        isPaired = true,
                        isChessHost = isVerified || existingHosts.containsKey(addr)
                    )
                    candidateDevices[addr] = device
                    runCatching { device.fetchUuidsWithSdp() }
                }
            }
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
        scanProbeJob?.cancel()
        refreshPairedDevices()
        registerReceiverIfNeeded()
        if (bt.isDiscovering) bt.cancelDiscovery()
        val started = bt.startDiscovery()
        onScanningChanged(started)

        // Cap inquiry scan at 6 seconds then immediately SDP-probe candidates for active Chess hosts
        if (started) {
            scanProbeJob = scope.launch {
                delay(6_000L)
                runCatching {
                    if (bt.isDiscovering) bt.cancelDiscovery()
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun stopDiscovery() {
        scanProbeJob?.cancel()
        scanProbeJob = null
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
        intentionalDisconnect = false
        val deviceName = runCatching { bt.name }.getOrNull()?.takeIf { it.isNotBlank() } ?: "This Phone"
        onStateChanged(
            ConnectionState.Hosting(
                transport = MultiplayerTransportType.BLUETOOTH,
                localInfo = "Bluetooth × $deviceName",
                hostColor = hostColor,
                timeControlId = timeControlId
            )
        )

        connectionJob = scope.launch {
            var ss: BluetoothServerSocket? = null
            try {
                ss = bt.listenUsingRfcommWithServiceRecord(SERVICE_NAME, APP_UUID)
                serverSocket = ss
                val socket = ss.accept()
                runCatching { ss.close() }
                serverSocket = null
                ss = null
                clientSocket = socket

                setupStreamsAndRead(
                    socket = socket,
                    role = MultiplayerRole.HOST,
                    localPlayerName = playerName,
                    hostColor = hostColor,
                    timeControlId = timeControlId
                )
            } catch (e: Exception) {
                if (isActive && !intentionalDisconnect) {
                    onStateChanged(
                        ConnectionState.Error("Bluetooth host stopped: ${e.message ?: "Connection cancelled"}")
                    )
                }
            } finally {
                runCatching { ss?.close() }
                if (serverSocket === ss) serverSocket = null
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
        intentionalDisconnect = false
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
                if (isActive && !intentionalDisconnect) {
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
            while (currentCoroutineContext().isActive && socket.isConnected) {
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
            runCatching { socket.close() }
            if (currentCoroutineContext().isActive && !intentionalDisconnect) {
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
        intentionalDisconnect = true
        stopDiscovery()
        connectionJob?.cancel(); connectionJob = null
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

    private fun emitPeers() {
        val sorted = synchronized(peersLock) {
            eligiblePeersMap.values.sortedWith(
                compareByDescending<DiscoveredPeer> { it.isChessHost }
                    .thenByDescending { it.isPaired }
                    .thenBy { it.name.lowercase() }
            )
        }
        onPeersUpdated(sorted)
    }

    private fun registerReceiverIfNeeded() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_FOUND)
            addAction(BluetoothDevice.ACTION_UUID)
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
