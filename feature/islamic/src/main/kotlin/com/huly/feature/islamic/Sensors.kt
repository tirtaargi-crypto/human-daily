package com.huly.feature.islamic

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.huly.core.qiblaBearing
import com.huly.designsystem.Huly
import com.huly.domain.Place
import kotlin.math.abs
import kotlin.math.roundToInt

/** Coarse location without Google Play services. Calls [onResult] once, with null on failure. */
fun requestLocation(context: Context, onResult: (Location?) -> Unit) {
    val manager = context.getSystemService(LocationManager::class.java)
    try {
        val providers = manager.getProviders(true)
        val last = providers.mapNotNull { runCatching { manager.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time }
        if (last != null) return onResult(last)
        if (LocationManager.NETWORK_PROVIDER !in providers) return onResult(null)

        val handler = Handler(Looper.getMainLooper())
        val listener = object : LocationListener {
            var done = false
            override fun onLocationChanged(location: Location) = finish(location)
            override fun onProviderEnabled(provider: String) = Unit
            override fun onProviderDisabled(provider: String) = Unit

            @Deprecated("Needed below API 29")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

            fun finish(location: Location?) {
                if (done) return
                done = true
                manager.removeUpdates(this)
                onResult(location)
            }
        }
        @Suppress("DEPRECATION")
        manager.requestSingleUpdate(LocationManager.NETWORK_PROVIDER, listener, Looper.getMainLooper())
        handler.postDelayed({ listener.finish(null) }, 15_000)
    } catch (e: SecurityException) {
        onResult(null)
    }
}

@Composable
fun QiblaCompass(place: Place) {
    val context = LocalContext.current
    val sensors = remember { context.getSystemService(SensorManager::class.java) }
    val sensor = remember { sensors.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) }
    var heading by remember { mutableStateOf<Float?>(null) }
    val bearing = qiblaBearing(place.latitude, place.longitude).toFloat()

    LifecycleResumeEffect(place) {
        val declination = GeomagneticField(
            place.latitude.toFloat(), place.longitude.toFloat(), 0f, System.currentTimeMillis(),
        ).declination
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val matrix = FloatArray(9)
                SensorManager.getRotationMatrixFromVector(matrix, event.values)
                val orientation = FloatArray(3)
                SensorManager.getOrientation(matrix, orientation)
                val degrees = Math.toDegrees(orientation[0].toDouble()).toFloat()
                heading = (degrees + declination + 360f) % 360f
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (sensor != null) sensors.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onPauseOrDispose { sensors.unregisterListener(listener) }
    }

    val c = Huly.colors
    val turn = bearing - (heading ?: 0f)
    val aligned = heading != null && abs((turn + 540f) % 360f - 180f) < 5f
    val needle = if (aligned) c.success else c.accent

    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Canvas(Modifier.size(200.dp).semantics { contentDescription = "Kompas kiblat" }) {
            val radius = size.minDimension / 2
            drawCircle(c.border, radius, style = Stroke(2.dp.toPx()))
            rotate(-(heading ?: 0f)) {
                drawCircle(c.textSecondary, 4.dp.toPx(), Offset(center.x, center.y - radius + 12.dp.toPx()))
            }
            rotate(turn) {
                drawLine(needle, center, Offset(center.x, center.y - radius * .72f), 6.dp.toPx(), StrokeCap.Round)
                drawCircle(needle, 10.dp.toPx(), Offset(center.x, center.y - radius * .72f))
            }
            drawCircle(c.textPrimary, 6.dp.toPx())
        }
        Text("${bearing.roundToInt()}° dari utara", color = c.textPrimary, style = MaterialTheme.typography.titleMedium)
        Text(
            when {
                sensor == null -> "Perangkat ini tidak punya sensor kompas"
                aligned -> "Sudah menghadap kiblat"
                else -> "Letakkan ponsel mendatar, jauhkan dari logam"
            },
            color = if (aligned) c.success else c.textSecondary,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
