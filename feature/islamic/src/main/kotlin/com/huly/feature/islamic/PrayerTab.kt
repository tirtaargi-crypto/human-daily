package com.huly.feature.islamic

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huly.core.Prayer
import com.huly.core.PrayerMethod
import com.huly.core.nextPrayer
import com.huly.core.prayerTimes
import com.huly.designsystem.ButtonKind
import com.huly.designsystem.Huly
import com.huly.designsystem.HulyButton
import com.huly.designsystem.HulyDropdown
import com.huly.designsystem.HulySurface
import com.huly.designsystem.HulySwitch
import com.huly.designsystem.IndonesianLocale
import com.huly.designsystem.R
import com.huly.designsystem.SectionHeader
import com.huly.domain.IslamicSettings
import com.huly.domain.Place
import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoField
import kotlinx.coroutines.delay

/** City centres, usable without location permission. */
private val cities = listOf(
    Place("Jakarta", -6.2088, 106.8456, "Asia/Jakarta"),
    Place("Bandung", -6.9175, 107.6191, "Asia/Jakarta"),
    Place("Semarang", -6.9667, 110.4167, "Asia/Jakarta"),
    Place("Yogyakarta", -7.7956, 110.3695, "Asia/Jakarta"),
    Place("Surabaya", -7.2575, 112.7521, "Asia/Jakarta"),
    Place("Medan", 3.5952, 98.6722, "Asia/Jakarta"),
    Place("Palembang", -2.9761, 104.7754, "Asia/Jakarta"),
    Place("Pontianak", -0.0263, 109.3425, "Asia/Pontianak"),
    Place("Banjarmasin", -3.3186, 114.5944, "Asia/Makassar"),
    Place("Denpasar", -8.6705, 115.2126, "Asia/Makassar"),
    Place("Makassar", -5.1477, 119.4327, "Asia/Makassar"),
    Place("Manado", 1.4748, 124.8421, "Asia/Makassar"),
    Place("Jayapura", -2.5337, 140.7181, "Asia/Jayapura"),
)

private val hijriMonths = listOf(
    "Muharram", "Safar", "Rabiul Awal", "Rabiul Akhir", "Jumadil Awal", "Jumadil Akhir",
    "Rajab", "Syakban", "Ramadan", "Syawal", "Zulkaidah", "Zulhijah",
)

private val clock = DateTimeFormatter.ofPattern("HH:mm")

private fun hijriText(offset: Int): String {
    val date = HijrahDate.from(java.time.LocalDate.now().plusDays(offset.toLong()))
    val month = hijriMonths[date.get(ChronoField.MONTH_OF_YEAR) - 1]
    return "${date.get(ChronoField.DAY_OF_MONTH)} $month ${date.get(ChronoField.YEAR)} H"
}

private fun granted(context: Context, permission: String) =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

@Composable
fun PrayerTab(viewModel: IslamicViewModel) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val c = Huly.colors
    var message by remember { mutableStateOf<String?>(null) }
    var locating by remember { mutableStateOf(false) }
    var exact by remember { mutableStateOf(AdhanScheduler.canScheduleExact(context)) }

    fun change(transform: (IslamicSettings) -> IslamicSettings) {
        viewModel.update(transform)
        AdhanScheduler.schedule(context)
    }

    LifecycleResumeEffect(Unit) {
        exact = AdhanScheduler.canScheduleExact(context)
        AdhanScheduler.schedule(context)
        onPauseOrDispose { }
    }

    fun locate() {
        locating = true
        message = null
        requestLocation(context) { location ->
            locating = false
            if (location == null) {
                message = "Lokasi tidak ditemukan. Pilih kota."
            } else {
                change { it.copy(place = Place("Lokasi saya", location.latitude, location.longitude)) }
            }
        }
    }

    val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it) {
            locate()
        } else {
            message = "Izin lokasi ditolak. Pilih kota."
        }
    }
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (!it) {
            message = "Aktifkan notifikasi agar pengingat salat muncul."
        }
    }

    val place = settings.place
    val zone = place?.zone?.let { ZoneId.of(it) } ?: ZoneId.systemDefault()
    val now by produceState(ZonedDateTime.now(zone), zone) {
        while (true) {
            value = ZonedDateTime.now(zone)
            delay(15_000)
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(hijriText(settings.hijriOffset), color = c.textSecondary, style = MaterialTheme.typography.bodyMedium)

        if (place != null) {
            val upcoming = nextPrayer(
                now, place.latitude, place.longitude, settings.method, settings.hanafi,
                Prayer.entries.filter { it.obligatory }.toSet(),
            )
            if (upcoming != null) {
                HulySurface(Modifier.fillMaxWidth(), color = c.accentSoft) {
                    Column(Modifier.padding(20.dp)) {
                        val left = Duration.between(now, upcoming.time).toMinutes() + 1
                        Text("${upcoming.prayer.label} · ${place.name}", color = c.textPrimary, style = MaterialTheme.typography.titleSmall)
                        Text(upcoming.time.format(clock), color = c.textPrimary, style = MaterialTheme.typography.displaySmall)
                        Text("${left / 60} jam ${left % 60} menit lagi", color = c.textSecondary, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            val times = prayerTimes(now.toLocalDate(), place.latitude, place.longitude, zone, settings.method, settings.hanafi)
            times.forEach { (prayer, time) ->
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        prayer.label, color = if (prayer.obligatory) c.textPrimary else c.textSecondary,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(time.format(clock), color = c.textPrimary, style = MaterialTheme.typography.titleMedium)
                    if (prayer.obligatory) {
                        val on = prayer in settings.adhan
                        IconButton({
                            if (!on && Build.VERSION.SDK_INT >= 33 && !granted(context, Manifest.permission.POST_NOTIFICATIONS)) {
                                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            AdhanScheduler.createChannel(context)
                            change { it.copy(adhan = if (on) it.adhan - prayer else it.adhan + prayer) }
                        }) {
                            Icon(
                                painterResource(if (on) R.drawable.ic_bell else R.drawable.ic_bell_off),
                                "${if (on) "Matikan" else "Nyalakan"} pengingat ${prayer.label}",
                                Modifier.size(20.dp),
                                tint = if (on) c.accent else c.textSecondary,
                            )
                        }
                    } else {
                        Spacer(Modifier.size(48.dp))
                    }
                }
            }
        }

        if (settings.adhan.isNotEmpty()) {
            if (!exact && Build.VERSION.SDK_INT >= 31) {
                Text("Pengingat bisa terlambat tanpa izin alarm presisi.", color = c.warning, style = MaterialTheme.typography.bodyMedium)
                HulyButton("Izinkan alarm presisi", {
                    context.startActivity(
                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")),
                    )
                }, kind = ButtonKind.SECONDARY)
            }
            TextButton({
                context.startActivity(
                    Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        .putExtra(Settings.EXTRA_CHANNEL_ID, AdhanScheduler.CHANNEL),
                )
            }) { Text("Atur suara adzan") }
        }

        SectionHeader("Lokasi")
        if (place == null) Text("Pilih lokasi untuk melihat jadwal", color = c.textPrimary, style = MaterialTheme.typography.bodyLarge)
        message?.let { Text(it, color = c.error, style = MaterialTheme.typography.bodyMedium) }
        HulyButton("Gunakan lokasi saya", {
            if (granted(context, Manifest.permission.ACCESS_COARSE_LOCATION)) locate()
            else locationPermission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }, loading = locating)
        val names = listOf("Pilih kota") + cities.map { it.name }
        HulyDropdown(names, cities.indexOfFirst { it.name == place?.name } + 1, { index ->
            if (index > 0) change { it.copy(place = cities[index - 1]) }
        })

        SectionHeader("Perhitungan")
        HulyDropdown(PrayerMethod.entries.map { it.label }, settings.method.ordinal, { index ->
            change { it.copy(method = PrayerMethod.entries[index]) }
        })
        HulySwitch("Ashar mazhab Hanafi", settings.hanafi, { on -> change { it.copy(hanafi = on) } })
        Text("Koreksi tanggal Hijriah: ${settings.hijriOffset} hari", color = c.textPrimary, style = MaterialTheme.typography.bodyLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HulyButton("−1", { change { it.copy(hijriOffset = (it.hijriOffset - 1).coerceAtLeast(-2)) } }, kind = ButtonKind.SECONDARY)
            HulyButton("+1", { change { it.copy(hijriOffset = (it.hijriOffset + 1).coerceAtMost(2)) } }, kind = ButtonKind.SECONDARY)
        }
        Text(
            "Jadwal dan tanggal Hijriah (Umm al-Qura) dihitung di perangkat. Ikuti jadwal resmi setempat bila berbeda.",
            color = c.textSecondary, style = MaterialTheme.typography.bodySmall,
        )

        if (place != null) {
            SectionHeader("Arah kiblat")
            QiblaCompass(place)
        }
    }
}
