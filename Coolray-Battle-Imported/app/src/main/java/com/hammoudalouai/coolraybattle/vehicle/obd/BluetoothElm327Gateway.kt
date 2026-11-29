package com.hammoudalouai.coolraybattle.vehicle.obd

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.hammoudalouai.coolraybattle.core.capabilities.ConnectedInterfaceState
import com.hammoudalouai.coolraybattle.core.telemetry.ControlActionState
import com.hammoudalouai.coolraybattle.core.telemetry.TelemetryDomain
import com.hammoudalouai.coolraybattle.core.telemetry.VehicleTelemetrySnapshot
import com.hammoudalouai.coolraybattle.vehicle.gateway.VehicleGatewayProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID

data class PairedObdDevice(
    val name: String,
    val address: String
)

data class ObdScannerUiState(
    val hasBluetoothAdapter: Boolean = false,
    val hasPermission: Boolean = false,
    val isConnecting: Boolean = false,
    val isConnected: Boolean = false,
    val connectedDeviceName: String? = null,
    val connectedDeviceAddress: String? = null,
    val pairedDevices: List<PairedObdDevice> = emptyList(),
    val supportedPids: Set<String> = emptySet(),
    val storedDtcs: List<String> = emptyList(),
    val pendingDtcs: List<String> = emptyList(),
    val vin: String? = null,
    val lastStatusNote: String = "Disconnected — pair an ELM327 Bluetooth adapter to scan."
)

/**
 * Real Android Bluetooth Classic RFCOMM SPP client for ELM327 / STN OBD-II adapters.
 * Implements [VehicleGatewayProvider] while remaining 100% safe on emulators or phones
 * lacking Bluetooth hardware or permissions.
 */
class BluetoothElm327Gateway(
    private val context: Context,
    private val scope: CoroutineScope
) : VehicleGatewayProvider {

    override val providerId: String = "bluetooth_elm327"

    private val _connectedState = MutableStateFlow(ConnectedInterfaceState())
    override val connectedState: StateFlow<ConnectedInterfaceState> = _connectedState.asStateFlow()

    private val _liveTelemetry = MutableStateFlow<VehicleTelemetrySnapshot?>(null)
    override val liveTelemetry: StateFlow<VehicleTelemetrySnapshot?> = _liveTelemetry.asStateFlow()

    private val _scannerState = MutableStateFlow(ObdScannerUiState())
    val scannerState: StateFlow<ObdScannerUiState> = _scannerState.asStateFlow()

    private var activeSocket: BluetoothSocket? = null
    private var pollingJob: Job? = null

    private val bluetoothAdapter: BluetoothAdapter?
        get() = (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter

    fun hasBluetoothPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH) ==
                PackageManager.PERMISSION_GRANTED
        }
    }

    @SuppressLint("MissingPermission")
    fun refreshPairedDevices() {
        val adapter = bluetoothAdapter
        val perm = hasBluetoothPermission()
        if (adapter == null) {
            _scannerState.update {
                it.copy(
                    hasBluetoothAdapter = false,
                    hasPermission = perm,
                    pairedDevices = emptyList(),
                    lastStatusNote = "No Bluetooth adapter on this host device."
                )
            }
            return
        }
        if (!perm) {
            _scannerState.update {
                it.copy(
                    hasBluetoothAdapter = true,
                    hasPermission = false,
                    pairedDevices = emptyList(),
                    lastStatusNote = "Bluetooth permission required before scanning paired ELM327 adapters."
                )
            }
            return
        }
        val paired = runCatching {
            adapter.bondedDevices
                ?.map { dev ->
                    PairedObdDevice(
                        name = dev.name ?: "Bluetooth Device",
                        address = dev.address ?: ""
                    )
                }
                ?.sortedByDescending { d ->
                    val u = d.name.uppercase()
                    "OBD" in u || "ELM" in u || "VGATE" in u || "VEEPEAK" in u
                }
                ?: emptyList()
        }.getOrDefault(emptyList())

        _scannerState.update {
            it.copy(
                hasBluetoothAdapter = true,
                hasPermission = true,
                pairedDevices = paired,
                lastStatusNote = if (!it.isConnected) {
                    if (paired.isEmpty()) "No paired Bluetooth devices found in Android Settings."
                    else "Select a paired ELM327 adapter (${paired.size} paired)."
                } else {
                    it.lastStatusNote
                }
            )
        }
    }

    @SuppressLint("MissingPermission")
    fun connectToDevice(address: String) {
        val adapter = bluetoothAdapter
        if (adapter == null || !hasBluetoothPermission()) {
            refreshPairedDevices()
            return
        }
        disconnect()
        _scannerState.update {
            it.copy(isConnecting = true, lastStatusNote = "Opening RFCOMM socket to $address…")
        }

        pollingJob = scope.launch(Dispatchers.IO) {
            try {
                val device: BluetoothDevice = adapter.getRemoteDevice(address)
                val socket = device.createRfcommSocketToServiceRecord(SPP_UUID)
                runCatching { adapter.cancelDiscovery() }
                socket.connect()
                activeSocket = socket

                val input = socket.inputStream
                val output = socket.outputStream

                // 1. AT Initialization sequence
                for (cmd in Elm327Protocol.AT_INIT_COMMANDS) {
                    sendAtOrObdCommand(input, output, cmd)
                }

                // 2. Supported PIDs check (Mode 01 PID 00 & 20) + VIN (Mode 09 02)
                val pid00Resp = sendAtOrObdCommand(input, output, "0100")
                val pid20Resp = sendAtOrObdCommand(input, output, "0120")
                val supported = Elm327Protocol.decodeSupportedPids(pid00Resp, 0x00) +
                    Elm327Protocol.decodeSupportedPids(pid20Resp, 0x20)
                val vin = Elm327Protocol.decodeVin(sendAtOrObdCommand(input, output, "0902"))
                val dtcs = Elm327Protocol.decodeStoredDtcs(sendAtOrObdCommand(input, output, "03"))
                val pendingDtcs = Elm327Protocol.decodePendingDtcs(sendAtOrObdCommand(input, output, "07"))

                val devName = device.name ?: "ELM327 OBD-II"
                _connectedState.value = ConnectedInterfaceState(
                    obdAdapterConnected = true,
                    obdAdapterName = devName,
                    obdSupportedPidsVerified = supported.isNotEmpty(),
                    oemFlymeGatewayConnected = false
                )
                _scannerState.update {
                    it.copy(
                        isConnecting = false,
                        isConnected = true,
                        connectedDeviceName = devName,
                        connectedDeviceAddress = address,
                        supportedPids = supported,
                        storedDtcs = dtcs,
                        pendingDtcs = pendingDtcs,
                        vin = vin,
                        lastStatusNote = "Connected to $devName • ${supported.size} PIDs verified"
                    )
                }

                // 3. Read-only Mode 01 polling loop filtered by adapter-reported supported PIDs
                val pollAllIfEmpty = supported.isEmpty()
                while (isActive && activeSocket?.isConnected == true) {
                    val speed = if (pollAllIfEmpty || "0D" in supported) {
                        Elm327Protocol.decodeSpeedKmh(sendAtOrObdCommand(input, output, "010D"))
                    } else null
                    val rpm = if (pollAllIfEmpty || "0C" in supported) {
                        Elm327Protocol.decodeRpm(sendAtOrObdCommand(input, output, "010C"))
                    } else null
                    val coolant = if (pollAllIfEmpty || "05" in supported) {
                        Elm327Protocol.decodeCoolantTempC(sendAtOrObdCommand(input, output, "0105"))
                    } else null
                    val boost = if (pollAllIfEmpty || "0B" in supported) {
                        Elm327Protocol.decodeMapPressureKpa(sendAtOrObdCommand(input, output, "010B"))
                    } else null
                    val fuel = if (pollAllIfEmpty || "2F" in supported) {
                        Elm327Protocol.decodeFuelLevelPercent(sendAtOrObdCommand(input, output, "012F"))
                    } else null
                    val volts = Elm327Protocol.decodeBatteryVolts(sendAtOrObdCommand(input, output, "ATRV"))

                    _liveTelemetry.value = VehicleTelemetrySnapshot(
                        domain = TelemetryDomain.VEHICLE_VERIFIED,
                        sourceLabel = "OBD-II • $devName",
                        isSimulated = false,
                        speedKmh = speed,
                        engineRpm = rpm,
                        coolantTempC = coolant,
                        boostKpa = boost,
                        fuelLevelPercent = fuel,
                        vehicleBatteryVolts = volts,
                        gearPosition = null, // Generic OBD-II does not reliably expose Coolray 7DCT gear
                        isParkedConfirmed = speed?.let { it < 1.0f },
                        frontLeftWindowOpenPct = 0f,
                        frontRightWindowOpenPct = 0f,
                        rearLeftWindowOpenPct = 0f,
                        rearRightWindowOpenPct = 0f,
                        sunroofOpenPct = 0f,
                        driverDoorOpen = false,
                        passengerDoorOpen = false,
                        headlightsOn = false,
                        lastControlState = ControlActionState.VISUAL_PREVIEW,
                        lastControlNote = "OBD-II Read-Only • OEM body controls unsupported on generic ELM327.",
                        timestampMs = System.currentTimeMillis()
                    )
                    delay(650L)
                }
            } catch (e: Exception) {
                disconnectInternal(
                    status = "ELM327 connection closed: ${e.localizedMessage ?: "Adapter unreachable"}"
                )
            }
        }
    }

    suspend fun readStoredDtcs(): List<String> = withContext(Dispatchers.IO) {
        val sock = activeSocket ?: return@withContext emptyList()
        if (!sock.isConnected) return@withContext emptyList()
        val storedResp = runCatching { sendAtOrObdCommand(sock.inputStream, sock.outputStream, "03") }.getOrDefault("")
        val pendingResp = runCatching { sendAtOrObdCommand(sock.inputStream, sock.outputStream, "07") }.getOrDefault("")
        val stored = Elm327Protocol.decodeStoredDtcs(storedResp)
        val pending = Elm327Protocol.decodePendingDtcs(pendingResp)
        _scannerState.update { it.copy(storedDtcs = stored, pendingDtcs = pending) }
        stored
    }

    suspend fun clearDtcsWithGuard(
        firstStepArmed: Boolean,
        secondStepConfirmed: Boolean
    ): Elm327Protocol.ClearDtcGuardResult = withContext(Dispatchers.IO) {
        val sock = activeSocket
        val guard = Elm327Protocol.validateClearDtcsRequest(
            adapterConnected = sock?.isConnected == true,
            speedKmh = _liveTelemetry.value?.speedKmh,
            firstConfirmationArmed = firstStepArmed,
            secondConfirmationPressed = secondStepConfirmed
        )
        if (!guard.allowed || sock == null) {
            return@withContext guard
        }
        val resp = runCatching { sendAtOrObdCommand(sock.inputStream, sock.outputStream, "04") }.getOrDefault("")
        val ok = "44" in Elm327Protocol.normalizeResponse(resp) || !Elm327Protocol.hasObdErrorOrNoData(resp)
        if (ok) {
            _scannerState.update {
                it.copy(
                    storedDtcs = emptyList(),
                    lastStatusNote = "Mode 04 transmitted: stored DTCs cleared."
                )
            }
            Elm327Protocol.ClearDtcGuardResult(true, "Stored DTCs cleared cleanly via Mode 04.")
        } else {
            Elm327Protocol.ClearDtcGuardResult(false, "Adapter rejected Mode 04 clear ($resp).")
        }
    }

    fun disconnect() {
        pollingJob?.cancel()
        pollingJob = null
        disconnectInternal("Disconnected from ELM327 OBD-II.")
    }

    private fun disconnectInternal(status: String) {
        runCatching { activeSocket?.close() }
        activeSocket = null
        _connectedState.value = ConnectedInterfaceState()
        _liveTelemetry.value = null
        _scannerState.update {
            it.copy(
                isConnecting = false,
                isConnected = false,
                connectedDeviceName = null,
                connectedDeviceAddress = null,
                supportedPids = emptySet(),
                lastStatusNote = status
            )
        }
    }

    private fun sendAtOrObdCommand(
        input: InputStream,
        output: OutputStream,
        command: String
    ): String {
        while (input.available() > 0) {
            input.read()
        }
        output.write("$command\r".toByteArray(Charsets.US_ASCII))
        output.flush()
        val sb = StringBuilder()
        val deadline = System.currentTimeMillis() + 1_600L
        while (System.currentTimeMillis() < deadline) {
            if (input.available() > 0) {
                val ch = input.read()
                if (ch < 0) break
                val c = ch.toChar()
                if (c == '>') break
                sb.append(c)
            } else {
                Thread.sleep(15L)
            }
        }
        return sb.toString()
    }

    companion object {
        private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    }
}
