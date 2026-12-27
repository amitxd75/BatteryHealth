package `in`.xd.batteryHealth

import android.os.Build
import android.os.SystemClock
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Power
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Speed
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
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
    val heatLabel = Calc.heatInfo(s.tempC, repo.thermalStatus).first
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

        // Live Hardware Hero Banner
        AppHero(modifier = Modifier.staggeredEnter(0)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Pill(
                    text = if (s.plugged) "${s.statusLabel} · ${s.plugLabel}" else "On battery",
                    container = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.14f),
                    content = MaterialTheme.colorScheme.onPrimaryContainer,
                    leadingDot = if (s.charging && !s.full) sem.charging else null,
                    dotActive = s.charging && !s.full
                )
                Spacer(Modifier.weight(1f))
                Text(
                    s.healthFlagLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.80f)
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.weight(1f)) {
                    RollingDigits(
                        text = s.level?.toString() ?: "—",
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = GoogleSansDisplay,
                            fontSize = 56.sp,
                            lineHeight = 56.sp,
                            letterSpacing = (-2.0).sp
                        ),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold
                    )
                    if (s.level != null) {
                        Text(
                            "%",
                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = GoogleSansDisplay),
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                            modifier = Modifier.padding(bottom = 7.dp, start = 2.dp)
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        s.powerW?.let { "${Calc.fmtNumber(it)} W" } ?: "—",
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = GoogleSansDisplay).tabular(),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        if (s.charging) "Power in" else "Power out",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InfoHeroChip("Voltage", s.voltageMv?.let { "${Calc.fmtNumber(it / 1000.0, 2)} V" } ?: "—", Modifier.weight(1f))
                InfoHeroChip("Current", s.currentMa?.let { "${Calc.fmtNumber(abs(it), 0)} mA" } ?: "—", Modifier.weight(1f))
                InfoHeroChip("Temp", s.tempC?.let { "${Calc.fmtNumber(it)}°C" } ?: "—", Modifier.weight(1f))
            }
        }

        // Bento Row: Charge Counter + Cycles
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().staggeredEnter(1), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard(
                label = "Charge counter",
                iconVec = Icons.Rounded.BatteryStd,
                value = s.counterMah?.let { Calc.fmtInt(it) } ?: "—",
                unit = if (s.counterMah != null) "mAh" else null,
                sub = s.capacityMah?.let { "of ${Calc.fmtInt(it)} mAh rated" } ?: "Rated unknown",
                modifier = Modifier.weight(1f)
            )
            MetricCard(
                label = "Cycles",
                iconVec = Icons.Rounded.Repeat,
                value = s.chip.cycles?.toString() ?: if (repo.sessions.isNotEmpty()) Calc.fmtNumber(countedCycles, 1) else "—",
                sub = when {
                    s.chip.cycles != null -> "${s.chip.cyclesSource ?: "Chip"} · ${Calc.fmtNumber(countedCycles, 1)} app"
                    repo.sessions.isNotEmpty() -> "Counted across ${repo.sessions.size} charges"
                    else -> "Not exposed by driver"
                },
                modifier = Modifier.weight(1f)
            )
        }

        // Battery Chip & Specs
        SectionLabel("Capacity & Chip")
        val capSpecs = listOfNotNull(
            Triple("Rated capacity", Calc.fmtMah(s.capacityMah), if (prefs.designMah > 0) "Manual override" else if (s.capacityMah != null) "Auto-detected" else null),
            Triple("Chip full capacity", s.chip.fullMah?.let { "${Calc.fmtInt(it)} mAh" } ?: "Not reported", "Fuel gauge"),
            s.chip.designMah?.let { Triple("Chip design capacity", "${Calc.fmtInt(it)} mAh", "Factory spec") },
            Triple("Chip health", chipHealth?.let { "${Calc.fmtNumber(it)}%" } ?: "Not reported", s.chip.soh?.let { "SOH register" }),
            Triple("Technology", s.technology ?: "Not reported", s.healthFlagLabel)
        )
        GroupedContainer(capSpecs.size, modifier = Modifier.staggeredEnter(2)) { i, shape ->
            GroupedActionTile(
                title = capSpecs[i].first,
                subtitle = capSpecs[i].third,
                value = capSpecs[i].second,
                icon = Icons.Rounded.Memory,
                shape = shape,
                showChevron = false
            )
        }

        // Live Electricals
        SectionLabel("Electricals")
        val elecSpecs = listOfNotNull(
            Triple(if (s.charging) "Power in" else "Power out", Calc.fmtW(s.powerW), Icons.Rounded.Bolt),
            Triple("Source", s.plugLabel, Icons.Rounded.Power),
            Triple("Current", s.currentMa?.let { "${Calc.fmtNumber(it)} mA" } ?: "Not available", Icons.Rounded.ElectricBolt),
            if (s.cells == 2 && s.voltageMv != null) Triple("Per-cell voltage", "${Calc.fmtNumber(s.voltageMv / 2000.0, 3)} V", Icons.Rounded.Speed) else null,
            Triple("Cell config", "${s.cellLabel}${if (prefs.cells == 0) " (auto)" else ""}", Icons.Rounded.BatteryChargingFull),
            Triple("Heat level", "$heatLabel${s.tempC?.let { " · ${Calc.fmtNumber(it)}°C" } ?: ""}", Icons.Rounded.Thermostat)
        )
        GroupedContainer(elecSpecs.size, modifier = Modifier.staggeredEnter(3)) { i, shape ->
            GroupedActionTile(
                title = elecSpecs[i].first,
                value = elecSpecs[i].second,
                icon = elecSpecs[i].third,
                shape = shape,
                showChevron = false
            )
        }

        // Since Unplug summary with split drain rates & visual bar
        if (rec != null) {
            SectionLabel("Since Unplug", action = "Details", onAction = { open("discharge:${rec.start}") })
            val split = repo.drainSplit(rec, now, s.level)
            val screenOff = split.screenOffMs
            val deep = rec.liveDeepSleepMs(SystemClock.elapsedRealtime(), SystemClock.uptimeMillis()).coerceAtMost(screenOff)
            val offAwake = (screenOff - deep).coerceAtLeast(0L)
            val endLevel = if (rec.end == 0L) (s.level ?: rec.endLevel) else rec.endLevel
            val drop = max(0, rec.startLevel - endLevel)
            val totalParts = (split.screenOnMs + offAwake + deep).coerceAtLeast(1L).toFloat()

            AppCard(
                modifier = Modifier.staggeredEnter(4),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                onClick = { open("discharge:${rec.start}") },
                padding = PaddingValues(16.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${rec.startLevel}% → $endLevel% (−$drop%)",
                        style = MaterialTheme.typography.titleMedium.tabular(),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        Calc.fmtDurationCompact(split.totalMs),
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(10.dp))
                SplitBar(
                    listOf(
                        (split.screenOnMs / totalParts) to sem.screenOn,
                        (offAwake / totalParts) to sem.caution,
                        (deep / totalParts) to sem.deepSleep
                    ),
                    height = 10.dp
                )
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    InfoMiniCol("Screen on", Calc.fmtDurationCompact(split.screenOnMs), sem.screenOn, Modifier.weight(1f))
                    InfoMiniCol("Awake off", Calc.fmtDurationCompact(offAwake), sem.caution, Modifier.weight(1f))
                    InfoMiniCol("Deep sleep", Calc.fmtDurationCompact(deep), sem.deepSleep, Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
                DividerLine()
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    InfoMiniRate("Combined", split.overallPctPerHr?.let { "${Calc.fmtNumber(it)}%/h" } ?: "—", Modifier.weight(1f))
                    InfoMiniRate("Screen on", split.screenOnPctPerHr?.let { "${Calc.fmtNumber(it)}%/h" } ?: "—", Modifier.weight(1f))
                    InfoMiniRate("Screen off", split.screenOffPctPerHr?.let { "${Calc.fmtNumber(it)}%/h" } ?: "—", Modifier.weight(1f))
                }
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
                InfoNote("Drain split", "Combined includes sleep + screen on. Screen-on and screen-off rates are tracked separately.", Icons.Rounded.Speed)
                InfoNote("Heat", "Temperature comes from the battery thermistor, never estimated.", Icons.Rounded.Thermostat)
            }
        }
    }
}

@Composable
private fun InfoHeroChip(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.11f))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.76f), maxLines = 1)
        Text(value, style = MaterialTheme.typography.labelLarge.tabular(), color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun InfoMiniCol(label: String, value: String, dot: Color, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(dot))
        Spacer(Modifier.width(5.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            Text(value, style = MaterialTheme.typography.labelMedium.tabular(), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
private fun InfoMiniRate(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        Text(value, style = MaterialTheme.typography.labelLarge.tabular(), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, maxLines = 1)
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
