package com.jeysi.chess.multiplayer

import android.content.Context
import android.os.Build
import com.jeysi.chess.engine.PieceColor
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

class MultiplayerManager(context: Context) {

    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Idle)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _wifiPeers = MutableStateFlow<List<DiscoveredPeer>>(emptyList())
    val wifiPeers: StateFlow<List<DiscoveredPeer>> = _wifiPeers.asStateFlow()

    private val _bluetoothPeers = MutableStateFlow<List<DiscoveredPeer>>(emptyList())
    val bluetoothPeers: StateFlow<List<DiscoveredPeer>> = _bluetoothPeers.asStateFlow()

    private val _isScanningBluetooth = MutableStateFlow(false)
    val isScanningBluetooth: StateFlow<Boolean> = _isScanningBluetooth.asStateFlow()

    private val _messages = MutableSharedFlow<WireMessage>(extraBufferCapacity = 32)
    val messages: SharedFlow<WireMessage> = _messages.asSharedFlow()

    private var activeTransport: MultiplayerTransportType? = null

    val defaultPlayerName: String = Build.MODEL?.takeIf { it.isNotBlank() } ?: "Android Player"

    private val wifiTransport = WifiHotspotTransport(
        context = context.applicationContext,
        onStateChanged = { _connectionState.value = it },
        onMessageReceived = { _messages.tryEmit(it) },
        onPeersUpdated = { _wifiPeers.value = it }
    )

    private val bluetoothTransport = BluetoothTransport(
        context = context.applicationContext,
        onStateChanged = { _connectionState.value = it },
        onMessageReceived = { _messages.tryEmit(it) },
        onPeersUpdated = { _bluetoothPeers.value = it },
        onScanningChanged = { _isScanningBluetooth.value = it }
    )

    fun getLocalIps(): List<String> = wifiTransport.getLocalIpAddresses()
    fun guessHotspotHostIp(): String = wifiTransport.guessHotspotHostIp()

    fun isBluetoothAvailable(): Boolean = bluetoothTransport.isBluetoothAvailable()
    fun isBluetoothEnabled(): Boolean = bluetoothTransport.isBluetoothEnabled()

    fun startWifiHost(playerName: String, hostColor: PieceColor, timeControlId: String) {
        disconnectAll()
        activeTransport = MultiplayerTransportType.HOTSPOT_WIFI
        wifiTransport.startHosting(playerName, hostColor, timeControlId)
    }

    fun startWifiDiscovery() {
        wifiTransport.startDiscovery()
    }

    fun stopWifiDiscovery() {
        wifiTransport.stopDiscovery()
    }

    fun connectWifi(hostIp: String, playerName: String) {
        disconnectAll()
        activeTransport = MultiplayerTransportType.HOTSPOT_WIFI
        wifiTransport.connectToHost(hostIp, playerName)
    }

    fun refreshBluetoothPaired() {
        bluetoothTransport.refreshPairedDevices()
    }

    fun startBluetoothDiscovery() {
        bluetoothTransport.startDiscovery()
    }

    fun stopBluetoothDiscovery() {
        bluetoothTransport.stopDiscovery()
    }

    fun startBluetoothHost(playerName: String, hostColor: PieceColor, timeControlId: String) {
        disconnectAll()
        activeTransport = MultiplayerTransportType.BLUETOOTH
        bluetoothTransport.startHosting(playerName, hostColor, timeControlId)
    }

    fun connectBluetooth(address: String, displayName: String, playerName: String) {
        disconnectAll()
        activeTransport = MultiplayerTransportType.BLUETOOTH
        bluetoothTransport.connectToDevice(address, displayName, playerName)
    }

    fun send(message: WireMessage) {
        when (activeTransport) {
            MultiplayerTransportType.HOTSPOT_WIFI -> wifiTransport.send(message)
            MultiplayerTransportType.BLUETOOTH -> bluetoothTransport.send(message)
            null -> Unit
        }
    }

    fun disconnectAll() {
        wifiTransport.disconnect()
        bluetoothTransport.disconnect()
        activeTransport = null
        _connectionState.value = ConnectionState.Idle
    }

    fun destroy() {
        disconnectAll()
        wifiTransport.destroy()
        bluetoothTransport.destroy()
    }
}
