package `in`.xd.batteryHealth

import android.os.Build
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.max

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InfoScreen(repo: AppRepo, open: (String) -> Unit, scrollState: ScrollState = rememberScrollState()) {
    repo.uiVersion
    val s = repo.snapshot
    val prefs = repo.prefs
    val sem = batteryColors
    val now = System.currentTimeMillis()
    val active = repo.activeDischarge?.takeIf { it.end == 0L }
    val rec = if (s.plugged) repo.lastDischarge else (active ?: repo.lastDischarge)
    val countedCycles = remember(repo.sessions, repo.activeSession) {
        (repo.sessions + listOfNotNull(repo.activeSession)).sumOf { ((it.endLevel - it.startLevel).coerceAtLeast(0)) / 100.0 }
    }
    val chipHealth = when {
        s.chip.fullMah != null && s.chip.designMah != null && s.chip.designMah > 0 -> s.chip.fullMah * 100.0 / s.chip.designMah
        s.chip.soh != null -> s.chip.soh
        else -> null
    }
    var showNotes by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = Spacing.md)
            .padding(bottom = Spacing.bottomBarClearance)
            .navigationBarsPadding()
    ) {
        PageHeader(
            title = "Battery Info",
            kicker = "${Build.MANUFACTURER} ${Build.MODEL}",
            action = {
                TonalIconButton(Icons.Rounded.Info, "Reading notes", onClick = { showNotes = true })
            }
        )
        Spacer(Modifier.height(8.dp))

        // Live hardware trio
        Row(Modifier.fillMaxWidth().staggeredEnter(0), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppCard(
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                padding = PaddingValues(14.dp)
            ) {
                Text("LEVEL", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f))
                Spacer(Modifier.height(4.dp))
                RollingText(s.level?.let { "$it%" } ?: "—", style = MaterialTheme.typography.headlineSmall.copy(fontFamily = GoogleSansDisplay), color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.Bold)
                Text(s.statusLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f), maxLines = 1)
            }
            AppCard(modifier = Modifier.weight(1f), padding = PaddingValues(14.dp)) {
                Text("VOLTAGE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                RollingText(s.voltageMv?.let { "${Calc.fmtNumber(it / 1000.0, 2)}V" } ?: "—", style = MaterialTheme.typography.headlineSmall.copy(fontFamily = GoogleSansDisplay), fontWeight = FontWeight.Bold)
                Text(s.voltageMv?.let { "${Calc.fmtInt(it)} mV" } ?: "—", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            AppCard(modifier = Modifier.weight(1f), padding = PaddingValues(14.dp)) {
                Text("TEMP", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                RollingText(s.tempC?.let { "${Calc.fmtNumber(it)}°" } ?: "—", style = MaterialTheme.typography.headlineSmall.copy(fontFamily = GoogleSansDisplay), color = if ((s.tempC ?: 0.0) >= 40.0) sem.caution else MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                Text(s.tempC?.let { Calc.heatInfo(it, repo.thermalStatus).first } ?: "—", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }

        // Capacity & Health (trimmed, zero duplicates!)
        SectionLabel("Capacity & Chip")
        val capRows = listOfNotNull(
            "Charge counter" to Calc.fmtMah(s.counterMah),
            "Rated capacity" to (Calc.fmtMah(s.capacityMah) + if (prefs.designMah > 0) " (manual)" else if (s.capacityMah != null) " (auto)" else ""),
            "Chip full capacity" to (s.chip.fullMah?.let { "${Calc.fmtInt(it)} mAh" } ?: "Not reported"),
            s.chip.designMah?.let { "Chip design capacity" to "${Calc.fmtInt(it)} mAh" },
            "Chip health" to (chipHealth?.let { "${Calc.fmtNumber(it)}%" } ?: "Not reported"),
            "Health flag" to s.healthFlagLabel,
            "Technology" to (s.technology ?: "Not reported")
        )
        GroupedContainer(capRows.size, modifier = Modifier.staggeredEnter(1)) { i, shape ->
            GroupedActionTile(capRows[i].first, shape, value = capRows[i].second, showChevron = false)
        }

        // Live Electricals
        SectionLabel("Electricals")
        val elecRows = listOfNotNull(
            (if (s.plugged) "Power in" else "Power out") to Calc.fmtW(s.powerW),
            "Power source" to s.plugLabel,
            "Current" to (s.currentMa?.let { "${Calc.fmtNumber(it)} mA" } ?: "Not available"),
            s.rawCurrentUa?.let { "Raw current" to "$it" },
            if (s.cells == 2 && s.voltageMv != null) "Per-cell voltage" to "${Calc.fmtNumber(s.voltageMv / 2000.0, 3)} V" else null,
            "Cell config" to "${s.cellLabel}${if (prefs.cells == 0) " (auto)" else ""}"
        )
        GroupedContainer(elecRows.size, modifier = Modifier.staggeredEnter(2)) { i, shape ->
            GroupedActionTile(elecRows[i].first, shape, value = elecRows[i].second, showChevron = false)
        }

        // Cycles (MERGED duplicate phone/chip cycle rows!)
        SectionLabel("Cycles")
        GroupedContainer(2, modifier = Modifier.staggeredEnter(3)) { i, shape ->
            when (i) {
                0 -> GroupedActionTile(
                    title = "Reported cycles",
                    subtitle = s.chip.cyclesSource ?: "Not exposed by driver",
                    value = s.chip.cycles?.toString() ?: "—",
                    shape = shape,
                    showChevron = false
                )
                else -> GroupedActionTile(
                    title = "Counted by app",
                    subtitle = "${repo.sessions.size} logged charges",
                    value = if (repo.sessions.isEmpty()) "—" else Calc.fmtNumber(countedCycles, 2),
                    shape = shape,
                    showChevron = false
                )
            }
        }

        // Since Unplug snapshot
        if (rec != null) {
            SectionLabel("Since Unplug", action = "Details", onAction = { open("discharge:${rec.start}") })
            val totalMs = rec.liveTotalMs(now)
            val screenOn = repo.accurateScreenOnMs(rec, now)
            val screenOff = (totalMs - screenOn).coerceAtLeast(0L)
            val deep = rec.liveDeepSleepMs(android.os.SystemClock.elapsedRealtime(), android.os.SystemClock.uptimeMillis()).coerceAtMost(screenOff)
            val endLevel = if (rec.end == 0L) (s.level ?: rec.endLevel) else rec.endLevel
            val drop = max(0, rec.startLevel - endLevel)
            val deepPct = if (totalMs > 0L) deep * 100.0 / totalMs else 0.0
            val rate = if (totalMs > 60_000L && drop > 0) drop / (totalMs / 3_600_000.0) else null
            val unplugRows = listOf(
                "Screen on" to Calc.fmtDurationCompact(screenOn),
                "Screen off" to Calc.fmtDurationCompact(screenOff),
                "Deep sleep" to "${Calc.fmtDurationCompact(deep)} (${Calc.fmtNumber(deepPct, 0)}%)",
                "Battery used" to "$drop%",
                "Drain rate" to (rate?.let { "${Calc.fmtNumber(it)} %/h" } ?: "—")
            )
            GroupedContainer(unplugRows.size, modifier = Modifier.staggeredEnter(4)) { i, shape ->
                GroupedActionTile(unplugRows[i].first, shape, value = unplugRows[i].second, showChevron = false)
            }
        }

        SectionLabel("Device")
        GroupedContainer(1) { _, shape ->
            GroupedActionTile(
                title = "${Build.MANUFACTURER} ${Build.MODEL}",
                subtitle = "Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})",
                icon = Icons.Rounded.Smartphone,
                shape = shape,
                onClick = { open("settings_info") }
            )
        }
    }

    if (showNotes) {
        ModalBottomSheet(onDismissRequest = { showNotes = false }, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Reading Notes", style = MaterialTheme.typography.headlineSmall)
                InfoNote("Health flag", "Driver status (Good / Overheat / Voltage). Not a capacity percentage.", Icons.Rounded.BatteryChargingFull)
                InfoNote("Cycles", "Uses battery chip sysfs or Android 14+ EXTRA_CYCLE_COUNT when exposed.", Icons.Rounded.Memory)
                InfoNote("Power & Cells", "watts = current × voltage × cells. Override cells in Usage → Charge if watts look halved.", Icons.Rounded.Bolt)
                InfoNote("Heat", "Temperature comes from the battery thermistor, never estimated.", Icons.Rounded.Thermostat)
            }
        }
    }
}

@Composable
private fun InfoNote(title: String, body: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Row {
        RoundIcon(icon)
        Column(Modifier.padding(start = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
