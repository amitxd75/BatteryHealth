package `in`.xd.batteryHealth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ChargeHistoryScreen(repo: AppRepo, onBack: () -> Unit, open: (String) -> Unit) {
    val sessions = repo.sessions.sortedByDescending { it.end }
    SubScreen(title = "Charge History", subtitle = "${sessions.size} saved sessions", onBack = onBack) {
        Spacer(Modifier.height(6.dp))
        if (sessions.isEmpty()) {
            AppCard {
                Text("No charges logged yet", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    if (repo.prefs.monitor) "Plug in and charge — sessions save automatically when you unplug."
                    else "Turn on Battery Monitor in Settings to log charges automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            GroupedContainer(sessions.size) { i, shape ->
                val session = sessions[i]
                val parts = listOfNotNull(
                    Calc.fmtDateTime(session.end),
                    Calc.fmtDurationCompact(session.durationMs),
                    if (session.addedMah > 0) "+${Calc.fmtInt(session.addedMah)} mAh" else null,
                    if (session.maxTemp > 0) "${Calc.fmtNumber(session.maxTemp)}°C" else null
                ).joinToString(" · ")
                GroupedActionTile(
                    title = "${session.startLevel}% → ${session.endLevel}%",
                    subtitle = parts,
                    value = if (session.peakW > 0) "${Calc.fmtNumber(session.peakW)} W" else null,
                    valueColor = batteryColors.charging,
                    icon = Icons.Rounded.Bolt,
                    iconBg = batteryColors.healthyContainer,
                    iconTint = batteryColors.onHealthyContainer,
                    shape = shape,
                    sharedKey = "session:${session.start}",
                    onClick = { open("session:${session.start}") }
                )
            }
        }
    }
}

@Composable
fun SessionDetailScreen(repo: AppRepo, startKey: Long, onBack: () -> Unit) {
    val session = (repo.sessions + listOfNotNull(repo.activeSession)).firstOrNull { it.start == startKey }
    SubScreen(title = "Charge Session", onBack = onBack) {
        Spacer(Modifier.height(6.dp))
        if (session == null) {
            AppCard { Text("That charge is no longer saved.", style = MaterialTheme.typography.bodyMedium) }
            return@SubScreen
        }
        val isActive = repo.activeSession?.start == session.start
        val sem = batteryColors
        AppHero(
            sharedKey = "session:${session.start}",
            container = sem.healthyContainer,
            contentColor = sem.onHealthyContainer
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (isActive) "LIVE CHARGE" else "SAVED CHARGE",
                    style = MaterialTheme.typography.labelMedium,
                    color = sem.onHealthyContainer.copy(alpha = 0.72f),
                    letterSpacing = 1.2.sp,
                    modifier = Modifier.weight(1f)
                )
                Pill(
                    when (session.plug) { 1 -> "AC"; 2 -> "USB"; 4 -> "Wireless"; 8 -> "Dock"; else -> "Plugged" },
                    container = sem.onHealthyContainer.copy(alpha = 0.12f),
                    content = sem.onHealthyContainer
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "${session.startLevel}% → ${session.endLevel}%",
                style = MaterialTheme.typography.displaySmall,
                color = sem.onHealthyContainer
            )
            Text(
                "${Calc.fmtDateTime(session.start)} · ${Calc.fmtDurationCompact(session.durationMs)}",
                style = MaterialTheme.typography.bodyMedium,
                color = sem.onHealthyContainer.copy(alpha = 0.8f)
            )
        }

        if (session.samples.size >= 2) {
            Spacer(Modifier.height(10.dp))
            AppCard {
                Text("Charge curve", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(4.dp))
                LineChart(points = session.samples.map { it.t.toFloat() to it.level.toFloat() }, color = sem.charging, height = 150.dp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(Calc.fmtTime(session.samples.first().t), style = MaterialTheme.typography.labelSmall.tabular(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(Calc.fmtTime(session.samples.last().t), style = MaterialTheme.typography.labelSmall.tabular(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard("Added", if (session.addedMah > 0) Calc.fmtInt(session.addedMah) else "—", "mAh delivered", Modifier.weight(1f), unit = if (session.addedMah > 0) "mAh" else null)
            MetricCard("Peak", if (session.peakW > 0) Calc.fmtNumber(session.peakW) else "—", "avg ${if (session.avgW > 0) "${Calc.fmtNumber(session.avgW)} W" else "—"}", Modifier.weight(1f), unit = if (session.peakW > 0) "W" else null, accentColor = sem.charging)
        }

        SectionLabel("Details")
        val rows = listOf(
            "Started" to Calc.fmtDateTime(session.start),
            "Ended" to if (isActive) "Still charging" else Calc.fmtDateTime(session.end),
            "Cycles used" to "≈ ${Calc.fmtNumber((session.endLevel - session.startLevel).coerceAtLeast(0) / 100.0, 2)}",
            "Charge counter" to "${Calc.fmtMah(session.startMah)} → ${Calc.fmtMah(session.endMah)}",
            "Max temperature" to if (session.maxTemp > 0) "${Calc.fmtNumber(session.maxTemp)}°C" else "—"
        )
        GroupedContainer(rows.size) { i, shape ->
            GroupedActionTile(rows[i].first, shape, value = rows[i].second, showChevron = false)
        }

        val cap = session.capacityMah
        Spacer(Modifier.height(10.dp))
        AppCard(
            color = if (cap != null) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = if (cap != null) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (cap != null) {
                    RoundIcon(Icons.Rounded.Verified, tint = MaterialTheme.colorScheme.onSecondaryContainer, bg = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.12f))
                    Spacer(Modifier.width(12.dp))
                }
                Column {
                    Text(
                        cap?.let { "${Calc.fmtInt(it)} mAh estimated" } ?: "Capacity estimate unavailable",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        if (cap != null) "From ${session.endLevel - session.startLevel}% charge delta (weight ×2)"
                        else "Needs ≥60% delta (this charge: ${session.endLevel - session.startLevel}%)",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (cap != null) MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
