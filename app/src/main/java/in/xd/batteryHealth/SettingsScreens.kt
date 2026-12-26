package `in`.xd.batteryHealth

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(repo: AppRepo, open: (String) -> Unit) {
    val context = LocalContext.current
    val prefs = repo.prefs
    val s = repo.snapshot
    val sem = batteryColors
    var showSettingsHealth by remember { mutableStateOf(false) }
    var showCapacity by remember { mutableStateOf(false) }
    var showLimit by remember { mutableStateOf(false) }
    var showHideNotif by remember { mutableStateOf(false) }
    var showChargeTarget by remember { mutableStateOf(false) }
    var showTempTarget by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.md)
            .padding(bottom = Spacing.bottomBarClearance)
            .navigationBarsPadding()
    ) {
        PageHeader(title = "Settings", kicker = "On-device · private")
        Spacer(Modifier.height(8.dp))

        // Live Monitor Status Hero Strip
        AppCard(
            modifier = Modifier.staggeredEnter(0),
            color = if (prefs.monitor) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = if (prefs.monitor) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            onClick = { open("settings_monitor") },
            padding = PaddingValues(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RoundIcon(
                    Icons.Rounded.MonitorHeart,
                    tint = if (prefs.monitor) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    bg = if (prefs.monitor) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainerHighest
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (prefs.monitor) "Monitor active" else "Monitor paused",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "${Build.MANUFACTURER} ${Build.MODEL} · Health ${repo.health.healthPct?.let { "${it.roundToInt()}%" } ?: "—"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = (if (prefs.monitor) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant).copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(10.dp))
                Pill(
                    text = if (prefs.monitor) "Live" else "Off",
                    container = if (prefs.monitor) sem.healthy.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerHighest,
                    content = if (prefs.monitor) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    leadingDot = if (prefs.monitor) sem.healthy else null,
                    dotActive = prefs.monitor
                )
            }
        }

        // Visual Theme Swatch Selector
        SectionLabel("Appearance")
        ThemeSwatchRow(
            selected = prefs.theme.coerceIn(0, 3),
            onSelect = { prefs.theme = it; repo.bump() },
            modifier = Modifier.staggeredEnter(1)
        )

        // Health Inputs
        SectionLabel("Health Inputs")
        GroupedContainer(3, modifier = Modifier.staggeredEnter(2)) { i, shape ->
            when (i) {
                0 -> GroupedActionTile("Health in Settings", shape, subtitle = "Compare with system %", value = if (prefs.settingsPct > 0) "${prefs.settingsPct}%" else "Off", icon = Icons.Rounded.Shield, onClick = { showSettingsHealth = true })
                1 -> GroupedActionTile("Original capacity", shape, subtitle = if (prefs.designMah > 0) "Manual box value" else "Auto-detected", value = s.capacityMah?.let { "${Calc.fmtInt(it)} mAh" } ?: "—", icon = Icons.Rounded.BatteryStd, onClick = { showCapacity = true })
                else -> GroupedActionTile("Charge limit hint", shape, subtitle = "Marks readings below 100%", value = if (prefs.chargeLimit > 0) "${prefs.chargeLimit}%" else "None", icon = Icons.Rounded.BatteryChargingFull, onClick = { showLimit = true })
            }
        }

        // Monitoring
        SectionLabel("Monitoring")
        GroupedContainer(4, modifier = Modifier.staggeredEnter(3)) { i, shape ->
            when (i) {
                0 -> GroupedActionTile("Battery Monitor", shape, subtitle = "Foreground logging & reboot recovery", value = if (prefs.monitor) "On" else "Off", icon = Icons.Rounded.MonitorHeart, onClick = { open("settings_monitor") })
                1 -> GroupedActionTile("Notification style", shape, subtitle = "Format & visibility", value = when (prefs.hideNotif) { 1 -> "Quiet"; 2 -> "Hidden"; else -> "Live" }, icon = Icons.Rounded.Notifications, onClick = { showHideNotif = true })
                2 -> GroupedActionTile("Usage access", shape, subtitle = "Exact screen-on time", value = if (UsageReader.hasAccess(context)) "Allowed" else "Off", icon = Icons.Rounded.Schedule, onClick = { openUsageAccess(context) })
                else -> GroupedActionTile("Advanced Mode", shape, subtitle = repo.advancedStats?.source ?: "Per-app drain via ADB or file", value = if (repo.advancedStats != null) "On" else "Off", icon = Icons.Rounded.Terminal, onClick = { open("advanced") })
            }
        }

        // Alerts
        SectionLabel("Alerts")
        GroupedContainer(2, modifier = Modifier.staggeredEnter(4)) { i, shape ->
            when (i) {
                0 -> GroupedToggleTile(
                    "Charge alert",
                    shape,
                    prefs.chargeAlert,
                    { prefs.chargeAlert = it; prefs.setFlag("charge_fired", false); repo.bump() },
                    subtitle = "At ${prefs.chargeAlertLevel}% while charging",
                    icon = Icons.Rounded.Bolt,
                    iconBg = sem.healthyContainer,
                    iconTint = sem.onHealthyContainer,
                    trailingAction = { TextButton(onClick = { showChargeTarget = true }) { Text("${prefs.chargeAlertLevel}%", style = MaterialTheme.typography.labelLarge.tabular()) } }
                )
                else -> GroupedToggleTile(
                    "Temperature alert",
                    shape,
                    prefs.tempAlert,
                    { prefs.tempAlert = it; prefs.setFlag("temp_fired", false); repo.bump() },
                    subtitle = "At ${prefs.tempAlertC}°C · re-arms −2°C",
                    icon = Icons.Rounded.Thermostat,
                    iconBg = sem.cautionContainer,
                    iconTint = sem.onCautionContainer,
                    trailingAction = { TextButton(onClick = { showTempTarget = true }) { Text("${prefs.tempAlertC}°C", style = MaterialTheme.typography.labelLarge.tabular()) } }
                )
            }
        }

        // Overnight
        SectionLabel("Overnight Drain")
        GroupedContainer(3) { i, shape ->
            when (i) {
                0 -> GroupedToggleTile("Auto-detect nights", shape, prefs.nightAuto, { prefs.nightAuto = it; if (!it) prefs.nightCand = null; repo.bump() }, subtitle = "3+ h screen off (00:00–05:59)", icon = Icons.Rounded.Bedtime)
                1 -> GroupedToggleTile("Morning summary", shape, prefs.nightNotify, { prefs.nightNotify = it; repo.bump() }, subtitle = "Notify drain rate on wake", icon = Icons.Rounded.Notifications)
                else -> GroupedActionTile("Overnight details", shape, subtitle = "History & manual test", icon = Icons.Rounded.Bedtime, onClick = { open("overnight") })
            }
        }

        // Widgets & About
        SectionLabel("Widgets & Help")
        GroupedContainer(5) { i, shape ->
            when (i) {
                0 -> GroupedActionTile("Home screen widgets", shape, subtitle = "6 solid Material 3 widgets", icon = Icons.Rounded.Widgets, onClick = { open("settings_widgets") })
                1 -> GroupedActionTile("How it's measured", shape, subtitle = "Methods & weights", icon = Icons.Rounded.Shield, onClick = { open("how") })
                2 -> GroupedActionTile("Send feedback", shape, subtitle = "Opens form in browser", icon = Icons.Rounded.Feedback, onClick = { open("settings_feedback") })
                3 -> GroupedActionTile("Diagnostics", shape, subtitle = "Log, raw data & current calibration", icon = Icons.Rounded.BugReport, onClick = { open("settings_diagnostics") })
                else -> GroupedActionTile("Phone & app info", shape, subtitle = "v1.0.0 · No internet permission", icon = Icons.Rounded.Smartphone, onClick = { open("settings_info") })
            }
        }

        Spacer(Modifier.height(12.dp))
        GroupedContainer(1) { _, shape ->
            GroupedActionTile(
                "Maintenance & reset",
                shape,
                subtitle = "Clear logs, readings, or re-run setup",
                icon = Icons.Rounded.RestartAlt,
                iconBg = MaterialTheme.colorScheme.surfaceContainerHighest,
                iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                onClick = { open("settings_maintenance") }
            )
        }
    }

    if (showSettingsHealth) {
        NumberDialog("Health in Settings", "Phone Settings health", if (prefs.settingsPct > 0) prefs.settingsPct.toString() else "", "%", "0 clears comparison.", allowZero = true, onConfirm = { v ->
            if (v in 0..100) { prefs.settingsPct = v; repo.bump() }
        }, onDismiss = { showSettingsHealth = false })
    }
    if (showCapacity) {
        NumberDialog("Original capacity", "Capacity", (if (prefs.designMah > 0) prefs.designMah else s.capacityMah ?: 0).toString(), "mAh", "0 resets to auto (${BatteryReader.readPhoneCapacity(context)?.let { "${Calc.fmtInt(it)} mAh" } ?: "n/a"}).", allowZero = true, onConfirm = { v ->
            when {
                v == 0 -> { prefs.designMah = 0; repo.recompute(); repo.showNotice("Set to auto") }
                v in 500..30000 -> { prefs.designMah = v; repo.recompute(); repo.showNotice("Set to ${Calc.fmtInt(v)} mAh") }
                else -> repo.showNotice("Enter 500–30,000 mAh")
            }
        }, onDismiss = { showCapacity = false })
    }
    if (showLimit) {
        NumberDialog("Charge limit hint", "Usual limit", prefs.chargeLimit.toString(), "%", "0 = No limit, or 50–99%.", allowZero = true, onConfirm = { v ->
            if (v == 0 || v in 50..99) { prefs.chargeLimit = v; repo.bump() }
        }, onDismiss = { showLimit = false })
    }
    if (showHideNotif) {
        ChoiceDialog(
            "Notification style",
            listOf("Live · full metrics & ETA", "Quiet · one minimal line", "Hidden · monitor keeps running"),
            prefs.hideNotif.coerceIn(0, 2),
            { idx ->
                prefs.hideNotif = idx
                if (prefs.monitor) MonitorJob.refreshMonitor(context)
                repo.bump()
            },
            { showHideNotif = false }
        )
    }
    if (showChargeTarget) {
        NumberDialog("Charge alert target", "Notify at", prefs.chargeAlertLevel.toString(), "%", "5–100%", onConfirm = { v ->
            if (v in 5..100) { prefs.chargeAlertLevel = v; prefs.chargeAlert = true; prefs.setFlag("charge_fired", false); repo.bump() }
        }, onDismiss = { showChargeTarget = false })
    }
    if (showTempTarget) {
        NumberDialog("Temperature alert", "Notify at", prefs.tempAlertC.toString(), "°C", "30–70°C", onConfirm = { v ->
            if (v in 30..70) { prefs.tempAlertC = v; prefs.tempAlert = true; prefs.setFlag("temp_fired", false); repo.bump() }
        }, onDismiss = { showTempTarget = false })
    }
}

@Composable
private fun ThemeSwatchRow(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val haptic = LocalHapticFeedback.current
    val items = listOf(
        Triple(0, "Dynamic", listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)),
        Triple(1, "Light", listOf(Color(0xFFF3F8F5), Color(0xFF006B58), Color(0xFF9AF2DA))),
        Triple(2, "Dark", listOf(Color(0xFF0C1411), Color(0xFF77DABF), Color(0xFF005142))),
        Triple(3, "AMOLED", listOf(Color.Black, Color(0xFF77DABF), Color(0xFF1A211E)))
    )
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { (mode, label, colors) ->
            val isSel = selected == mode
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow)
                    .border(
                        width = if (isSel) 2.dp else 0.dp,
                        color = if (isSel) MaterialTheme.colorScheme.primary else Color.Transparent,
                        shape = RoundedCornerShape(22.dp)
                    )
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(mode)
                    }
                    .padding(vertical = 12.dp, horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(Modifier.size(34.dp).clip(CircleShape).background(colors[0]).border(1.dp, Color.Gray.copy(alpha = 0.25f), CircleShape), contentAlignment = Alignment.Center) {
                    Row(Modifier.fillMaxSize()) {
                        Box(Modifier.weight(1f).background(colors[1]).height(34.dp))
                        Box(Modifier.weight(1f).background(colors[2]).height(34.dp))
                    }
                    if (isSel) {
                        Box(Modifier.size(18.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(12.dp))
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSel) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

private fun themeName(mode: Int): String = when (mode) {
    1 -> "Light"; 2 -> "Dark"; 3 -> "AMOLED"; else -> "Dynamic"
}

fun openUsageAccess(context: Context) {
    runCatching {
        context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

@Composable
fun MonitorSettingsScreen(repo: AppRepo, onBack: () -> Unit, open: (String) -> Unit) {
    val context = LocalContext.current
    val prefs = repo.prefs
    val notif = Notifications.hasPermission(context)
    val batteryFree = remember(repo.uiVersion) {
        try {
            (context.getSystemService(Context.POWER_SERVICE) as PowerManager).isIgnoringBatteryOptimizations(context.packageName)
        } catch (_: Throwable) { false }
    }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { repo.bump() }

    SubScreen(title = "Battery Monitor", onBack = onBack) {
        Spacer(Modifier.height(6.dp))
        AppHero(
            container = if (prefs.monitor) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = if (prefs.monitor) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
        ) {
            Text(if (prefs.monitor) "ACTIVE" else "PAUSED", style = MaterialTheme.typography.labelMedium, letterSpacing = 1.2.sp)
            Spacer(Modifier.height(4.dp))
            Text(if (prefs.monitor) "Tracking in background" else "Enable Battery Monitor", style = MaterialTheme.typography.headlineSmall)
            Text("Logs sessions, screen-on time, deep sleep, overnight drain & alerts.", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(12.dp))
            PrimaryButton(
                if (prefs.monitor) "Turn off monitor" else "Turn on monitor",
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    if (prefs.monitor) {
                        repo.setMonitor(false)
                        repo.showNotice("Monitor turned off")
                    } else {
                        if (!notif && Build.VERSION.SDK_INT >= 33) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        repo.setMonitor(true)
                        repo.showNotice("Monitor turned on")
                    }
                }
            )
        }

        SectionLabel("Notification format")
        ExpressiveSegmentedTabs(
            options = listOf("Live", "Quiet", "Hidden"),
            selectedIndex = prefs.hideNotif.coerceIn(0, 2),
            onSelect = { idx ->
                prefs.hideNotif = idx
                if (prefs.monitor) MonitorJob.refreshMonitor(context)
                repo.bump()
            }
        )
        HelpCard("Live shows % icon, watts, Full In ETA, temp, and screen-on drain since unplug — matching the original app format.")

        SectionLabel("Permissions & Reliability")
        GroupedContainer(3) { i, shape ->
            when (i) {
                0 -> GroupedActionTile(
                    "Notifications", shape,
                    subtitle = if (notif) "Allowed" else "Required for alerts & live status",
                    value = if (notif) "OK" else "Grant",
                    icon = Icons.Rounded.Notifications,
                    onClick = { if (!notif && Build.VERSION.SDK_INT >= 33) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                )
                1 -> GroupedActionTile(
                    "Battery optimization", shape,
                    subtitle = if (batteryFree) "Unrestricted" else "Set Unrestricted to keep logging overnight",
                    value = if (batteryFree) "OK" else "Open",
                    icon = Icons.Rounded.BatteryChargingFull,
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    }
                )
                else -> GroupedActionTile(
                    "Channel settings", shape,
                    subtitle = "Customize or hide notification categories",
                    icon = Icons.Rounded.Info,
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun WidgetsHelpScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val widgets = listOf(
        Triple("Battery", "Health %, level, status & progress", BatteryWidget::class.java),
        Triple("Temperature", "Live °C, heat level & %", TempWidget::class.java),
        Triple("Charging Power", "Watts in/out & plug source", PowerWidget::class.java),
        Triple("Voltage", "Pack voltage & cell info", VoltageWidget::class.java),
        Triple("Battery Status", "Charging state & ETA", StatusWidget::class.java),
        Triple("Top Battery Use", "Top 3 apps from Advanced Mode", AppsWidget::class.java)
    )
    SubScreen(title = "Widgets", subtitle = "Solid Material 3 · Dynamic color", onBack = onBack) {
        Spacer(Modifier.height(6.dp))
        GroupedContainer(widgets.size) { i, shape ->
            val (name, desc, cls) = widgets[i]
            GroupedActionTile(
                name, shape,
                subtitle = desc,
                value = "Add",
                valueColor = MaterialTheme.colorScheme.primary,
                icon = Icons.Rounded.Widgets,
                onClick = {
                    runCatching {
                        val ok = android.appwidget.AppWidgetManager.getInstance(context).requestPinAppWidget(ComponentName(context, cls), null, null)
                        if (!ok) android.widget.Toast.makeText(context, "Long-press home screen → Widgets → Battery Health", android.widget.Toast.LENGTH_LONG).show()
                    }
                }
            )
        }
    }
}

@Composable
fun FeedbackScreen(repo: AppRepo, onBack: () -> Unit) {
    val context = LocalContext.current
    val topics = listOf("Bug or crash", "Wrong reading", "Feature idea", "Design", "Other")
    var topic by rememberSaveable { mutableIntStateOf(0) }
    var message by rememberSaveable { mutableStateOf("") }
    var includeDetails by rememberSaveable { mutableStateOf(true) }
    var showTopics by remember { mutableStateOf(false) }

    SubScreen(title = "Feedback", onBack = onBack) {
        Spacer(Modifier.height(6.dp))
        GroupedContainer(1) { _, shape ->
            GroupedActionTile("Topic", shape, value = topics[topic], onClick = { showTopics = true })
        }
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = message, onValueChange = { message = it.take(3500) },
            placeholder = { Text("Describe what happened…") },
            modifier = Modifier.fillMaxWidth().height(140.dp),
            shape = RoundedCornerShape(22.dp)
        )
        Spacer(Modifier.height(10.dp))
        GroupedContainer(1) { _, shape ->
            GroupedToggleTile("Include device snapshot", shape, includeDetails, { includeDetails = it }, subtitle = "Model, Android version & battery readings")
        }
        Spacer(Modifier.height(14.dp))
        PrimaryButton("Open form in browser", modifier = Modifier.fillMaxWidth(), onClick = {
            val url = Sharing.feedbackUrl(repo, topics[topic], message, includeDetails)
            if (!Sharing.openUrl(context, url)) {
                Sharing.copy(context, "feedback", Sharing.feedbackText(repo, topics[topic], message, includeDetails))
                repo.showNotice("Copied to clipboard")
            }
        })
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TonalButton("Share text", { runCatching { Sharing.shareText(context, Sharing.feedbackText(repo, topics[topic], message, includeDetails)) } }, Modifier.weight(1f))
            TonalButton("Copy", { Sharing.copy(context, "feedback", Sharing.feedbackText(repo, topics[topic], message, includeDetails)); repo.showNotice("Copied") }, Modifier.weight(1f))
        }
    }
    if (showTopics) ChoiceDialog("Topic", topics, topic, { topic = it }, { showTopics = false })
}

@Composable
fun DiagnosticsScreen(repo: AppRepo, onBack: () -> Unit, open: (String) -> Unit) {
    val context = LocalContext.current
    val prefs = repo.prefs
    val text = remember(repo.uiVersion) { repo.buildDiagnostics() }

    SubScreen(title = "Diagnostics", onBack = onBack) {
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PrimaryButton("Share file", modifier = Modifier.weight(1f), onClick = {
                runCatching { Sharing.shareFile(context, repo.writeDiagnosticsFile(), "text/plain", "Diagnostics") }
            })
            TonalButton("Copy", modifier = Modifier.weight(1f), onClick = {
                Sharing.copy(context, "diagnostics", text); repo.showNotice("Copied")
            })
        }
        SectionLabel("Current sensor calibration")
        GroupedContainer(2) { i, shape ->
            when (i) {
                0 -> GroupedToggleTile("Raw current in µA", shape, prefs.currentMicro, { prefs.currentMicro = it; repo.bump() }, subtitle = "Divide driver value by 1000")
                else -> GroupedToggleTile("Flip current sign", shape, prefs.currentInverted, { prefs.currentInverted = it; repo.bump() }, subtitle = "Multiply by −1 if charging reads negative")
            }
        }
        SectionLabel("Snapshot")
        AppCard(color = MaterialTheme.colorScheme.surfaceContainerLow, padding = PaddingValues(14.dp)) {
            Text(text, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 16.sp))
        }
    }
}

@Composable
fun PhoneInfoScreen(repo: AppRepo, onBack: () -> Unit) {
    val context = LocalContext.current
    SubScreen(title = "Phone & App Info", onBack = onBack) {
        Spacer(Modifier.height(6.dp))
        AppHero {
            Text("BATTERY HEALTH", style = MaterialTheme.typography.labelMedium, letterSpacing = 1.2.sp)
            Text("v1.0.0 (1)", style = MaterialTheme.typography.headlineMedium)
            Text("${context.packageName} · Offline · No ads", style = MaterialTheme.typography.bodySmall)
        }
        SectionLabel("Device")
        val rows = listOf(
            "Manufacturer" to Build.MANUFACTURER,
            "Model" to Build.MODEL,
            "Android" to "${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})",
            "Build" to Build.DISPLAY,
            "Security patch" to Build.VERSION.SECURITY_PATCH,
            "ABIs" to Build.SUPPORTED_ABIS.joinToString(", ")
        )
        GroupedContainer(rows.size) { i, shape ->
            GroupedActionTile(rows[i].first, shape, value = rows[i].second.ifBlank { "—" }, showChevron = false)
        }
    }
}

@Composable
fun MaintenanceScreen(repo: AppRepo, onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = repo.prefs
    var pending by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }
    var showResetAll by remember { mutableStateOf(false) }

    val actions: List<Triple<String, String, () -> Unit>> = listOf(
        Triple("Clear full-charge readings", "${repo.readings.size} saved") { prefs.readings = ""; repo.reloadFromPrefs(); repo.showNotice("Readings cleared") },
        Triple("Clear charge sessions", "${repo.sessions.size} saved") { repo.clearSessionsOnly(); repo.showNotice("Sessions cleared") },
        Triple("Clear discharge history", "${repo.discharges.size} saved") {
            prefs.discharges = "[]"; prefs.activeDischarge = null; prefs.lastDischarge = null
            prefs.dischargePoints = "[]"; prefs.lastDischargePoints = "[]"; prefs.timelinePoints = "[]"
            repo.reloadFromPrefs(); repo.showNotice("History cleared")
        },
        Triple("Clear test results", "${repo.capResults.size + repo.lifeResults.size} saved") {
            prefs.capResults = "[]"; prefs.capRun = null; prefs.lifeResults = "[]"; prefs.lifeStart = 0L; prefs.brightSaved = false
            repo.reloadFromPrefs(); repo.showNotice("Tests cleared")
        },
        Triple("Clear overnight data", "${repo.nights.size} nights") {
            prefs.nights = "[]"; prefs.nightCand = null; prefs.drainStart = 0L
            repo.reloadFromPrefs(); repo.showNotice("Overnight cleared")
        },
        Triple("Clear share cache", "Temp images & logs") {
            java.io.File(context.cacheDir, "share").listFiles()?.forEach { it.delete() }
            prefs.diagLog = ""; repo.showNotice("Cache cleared")
        }
    )

    SubScreen(title = "Maintenance", onBack = onBack) {
        Spacer(Modifier.height(6.dp))
        GroupedContainer(actions.size + 2) { i, shape ->
            when {
                i < actions.size -> {
                    val (t, s, a) = actions[i]
                    GroupedActionTile(t, shape, subtitle = s, onClick = { pending = t to a })
                }
                i == actions.size -> GroupedActionTile("Run setup again", shape, subtitle = "Replays welcome flow; keeps data", onClick = { prefs.setupDone = false; prefs.setupStep = 0; repo.bump() })
                else -> GroupedActionTile("Reset all data", shape, subtitle = "Wipes history, readings & alerts", valueColor = MaterialTheme.colorScheme.error, onClick = { showResetAll = true })
            }
        }
    }
    if (pending != null) {
        AlertDialog(
            onDismissRequest = { pending = null }, shape = RoundedCornerShape(32.dp),
            title = { Text(pending!!.first) }, text = { Text("This cannot be undone.") },
            confirmButton = { TextButton(onClick = { val a = pending!!.second; pending = null; a() }) { Text("Clear", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { pending = null }) { Text("Cancel") } }
        )
    }
    if (showResetAll) {
        AlertDialog(
            onDismissRequest = { showResetAll = false }, shape = RoundedCornerShape(32.dp),
            title = { Text("Reset all data?") }, text = { Text("Clears all logged sessions, readings, tests and alerts.") },
            confirmButton = { TextButton(onClick = { repo.resetAllData(false); showResetAll = false; repo.showNotice("All data reset") }) { Text("Reset", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { showResetAll = false }) { Text("Cancel") } }
        )
    }
}
