package com.hammoudalouai.coolraybattle.core.telemetry

import android.Manifest
import android.annotation.SuppressLint
import android.app.ActivityManager
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.roundToInt

/**
 * Collects strictly HOST ANDROID DEVICE telemetry (phone, tablet, or emulator).
 * Output is permanently tagged TelemetryDomain.HOST_DEVICE and must NEVER be presented
 * as vehicle speed, vehicle battery, or car sensor readings.
 */
class DeviceTelemetryCollector(private val context: Context) {

    private val _snapshot = MutableStateFlow(DeviceTelemetrySnapshot())
    val snapshot: StateFlow<DeviceTelemetrySnapshot> = _snapshot.asStateFlow()

    private val sensorManager by lazy { context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager }
    private val locationManager by lazy { context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager }

    private var sensorsActive = false
    private var gpsActive = false
    private var lastCompassEmitMs = 0L
    private var lastCompassDeg = Float.NaN

    private val rotationListener = object : SensorEventListener {
        private val rotationMatrix = FloatArray(9)
        private val orientation = FloatArray(3)

        override fun onSensorChanged(event: SensorEvent) {
            if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                val nowMs = System.currentTimeMillis()
                if (nowMs - lastCompassEmitMs < 250L) return
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                SensorManager.getOrientation(rotationMatrix, orientation)
                val rawAzimuth = ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
                val roundedAzimuth = rawAzimuth.roundToInt().toFloat() % 360f
                if (!lastCompassDeg.isNaN()) {
                    val delta = kotlin.math.abs(((roundedAzimuth - lastCompassDeg + 540f) % 360f) - 180f)
                    if (delta < 1.5f) return
                }
                lastCompassEmitMs = nowMs
                lastCompassDeg = roundedAzimuth
                _snapshot.update {
                    it.copy(
                        compassHeadingDeg = roundedAzimuth,
                        updatedAtMs = nowMs
                    )
                }
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            val speedKmh = if (location.hasSpeed()) location.speed * 3.6f else 0f
            _snapshot.update {
                it.copy(
                    gpsSpeedKmh = (speedKmh * 10f).roundToInt() / 10f,
                    latitude = location.latitude,
                    longitude = location.longitude,
                    updatedAtMs = System.currentTimeMillis()
                )
            }
        }

        override fun onProviderDisabled(provider: String) {
            _snapshot.update {
                it.copy(
                    gpsSpeedKmh = null,
                    latitude = null,
                    longitude = null,
                    updatedAtMs = System.currentTimeMillis()
                )
            }
        }
    }

    fun refreshNow() {
        val current = _snapshot.value
        val fresh = readStaticAndBatteryMetrics()
        _snapshot.value = fresh.copy(
            gpsSpeedKmh = if (fresh.locationPermissionGranted) current.gpsSpeedKmh else null,
            compassHeadingDeg = current.compassHeadingDeg,
            latitude = if (fresh.locationPermissionGranted) current.latitude else null,
            longitude = if (fresh.locationPermissionGranted) current.longitude else null
        )
        if (fresh.locationPermissionGranted && !gpsActive) {
            startLocationUpdatesIfPermitted()
        }
    }

    fun startMonitoring() {
        if (!sensorsActive) {
            val rotationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            if (rotationSensor != null) {
                sensorManager?.registerListener(
                    rotationListener,
                    rotationSensor,
                    SensorManager.SENSOR_DELAY_NORMAL
                )
                sensorsActive = true
            }
        }
        startLocationUpdatesIfPermitted()
    }

    fun stopMonitoring() {
        if (sensorsActive) {
            sensorManager?.unregisterListener(rotationListener)
            sensorsActive = false
        }
        if (gpsActive) {
            try {
                locationManager?.removeUpdates(locationListener)
            } catch (_: SecurityException) {
                // Safe teardown
            }
            gpsActive = false
        }
    }

    @SuppressLint("MissingPermission")
    private fun startLocationUpdatesIfPermitted() {
        val lm = locationManager ?: return
        if (!hasLocationPermission() || gpsActive) return
        try {
            val provider = when {
                lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
                else -> null
            } ?: return
            lm.requestLocationUpdates(provider, 2_000L, 1f, locationListener)
            gpsActive = true
        } catch (_: Exception) {
            gpsActive = false
        }
    }

    private fun readStaticAndBatteryMetrics(): DeviceTelemetrySnapshot {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(memInfo)
        val totalRamMb = memInfo.totalMem / (1024L * 1024L)
        val usedRamMb = (memInfo.totalMem - memInfo.availMem).coerceAtLeast(0L) / (1024L * 1024L)
        val glVersion = activityManager?.deviceConfigurationInfo?.glEsVersion ?: "Unknown"

        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val batteryPct = if (level >= 0 && scale > 0) (level * 100) / scale else null
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val thermalLabel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            when (pm?.currentThermalStatus) {
                PowerManager.THERMAL_STATUS_NONE -> "Nominal"
                PowerManager.THERMAL_STATUS_LIGHT -> "Warm (Light)"
                PowerManager.THERMAL_STATUS_MODERATE -> "Moderate — LOD Guard"
                PowerManager.THERMAL_STATUS_SEVERE -> "Severe — Throttling"
                PowerManager.THERMAL_STATUS_CRITICAL,
                PowerManager.THERMAL_STATUS_EMERGENCY,
                PowerManager.THERMAL_STATUS_SHUTDOWN -> "Critical — 2D Fallback"
                else -> "Nominal"
            }
        } else {
            "Nominal (API < 29)"
        }

        val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val hasBtHardware = context.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH) &&
            btManager?.adapter != null
        val hasGpsHardware = context.packageManager.hasSystemFeature(PackageManager.FEATURE_LOCATION_GPS)

        val likelyEmulator = (Build.FINGERPRINT.startsWith("generic") ||
            Build.FINGERPRINT.lowercase().contains("emulator") ||
            Build.MODEL.contains("Emulator") ||
            Build.MODEL.contains("Android SDK built for") ||
            Build.HARDWARE.contains("ranchu") ||
            Build.HARDWARE.contains("goldfish") ||
            Build.PRODUCT.contains("sdk_gphone"))

        return DeviceTelemetrySnapshot(
            domain = TelemetryDomain.HOST_DEVICE,
            deviceModel = Build.MODEL ?: "Android Device",
            manufacturer = Build.MANUFACTURER ?: "Unknown",
            androidVersion = Build.VERSION.RELEASE ?: "Unknown",
            apiLevel = Build.VERSION.SDK_INT,
            isEmulatorLikely = likelyEmulator,
            ramUsedMb = usedRamMb,
            ramTotalMb = totalRamMb,
            phoneBatteryPercent = batteryPct,
            phoneCharging = charging,
            thermalStatusLabel = thermalLabel,
            openGlEsVersion = "OpenGL ES $glVersion",
            hasBluetoothAdapter = hasBtHardware,
            hasGpsHardware = hasGpsHardware,
            locationPermissionGranted = hasLocationPermission(),
            bluetoothPermissionGranted = hasBluetoothPermission(),
            updatedAtMs = System.currentTimeMillis()
        )
    }

    private fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    private fun hasBluetoothPermission(): Boolean {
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
}
