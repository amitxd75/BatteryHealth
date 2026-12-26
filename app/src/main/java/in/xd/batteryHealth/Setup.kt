package `in`.xd.batteryHealth

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SetupFlow(repo: AppRepo, onDone: () -> Unit) {
    val context = LocalContext.current
    var step by rememberSaveable { mutableIntStateOf(repo.prefs.setupStep.coerceIn(0, 4)) }
    var showCapacity by remember { mutableStateOf(false) }
    var showLimit by remember { mutableStateOf(false) }
    val notifications = Notifications.hasPermission(context)
    val usage = UsageReader.hasAccess(context)

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted && repo.prefs.monitor) MonitorJob.startMonitor(context)
        repo.bump()
    }

    fun go(next: Int) {
        step = next.coerceIn(0, 4)
        repo.prefs.setupStep = step
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Expressive stretching dot stepper
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (step > 0) {
                TonalIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onClick = { go(step - 1) })
            } else {
                Spacer(Modifier.size(44.dp))
            }
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                for (i in 0..4) {
                    val active = i == step
                    val done = i < step
                    val w by animateDpAsState(if (active) 32.dp else 10.dp, ExpressiveMotion.spatialBouncy(), label = "dot-$i")
                    Box(
                        Modifier
                            .width(w)
                            .height(8.dp)
                            .clip(PillShape)
                            .background(
                                when {
                                    active -> MaterialTheme.colorScheme.primary
                                    done -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                    else -> MaterialTheme.colorScheme.surfaceContainerHighest
                                }
                            )
                    )
                }
            }
            Text("${step + 1}/5", style = MaterialTheme.typography.labelMedium.tabular(), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(44.dp), textAlign = androidx.compose.ui.text.style.TextAlign.End)
        }

        AnimatedContent(
            targetState = step,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            transitionSpec = {
                val forward = targetState > initialState
                (slideInHorizontally(ExpressiveMotion.spatialDefault()) { w -> if (forward) w / 4 else -w / 4 } + fadeIn())
                    .togetherWith(slideOutHorizontally(ExpressiveMotion.spatialFast()) { w -> if (forward) -w / 4 else w / 4 } + fadeOut())
            },
            label = "setup-step"
        ) { current ->
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 12.dp)
            ) {
                when (current) {
                    0 -> WelcomeStep()
                    1 -> PermissionsStep(
                        notifications, usage, repo.prefs.monitor,
                        onEnableNotifications = { if (Build.VERSION.SDK_INT >= 33) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        onOpenUsage = { openUsageAccess(context) },
                        onOpenBatterySettings = {
                            runCatching { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                        },
                        onEnableMonitor = {
                            if (!notifications && Build.VERSION.SDK_INT >= 33) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            repo.setMonitor(true)
                        }
                    )
                    2 -> PhoneStep(repo, { showCapacity = true }, { showLimit = true })
                    3 -> AdvancedStep()
                    else -> AllSetStep(repo)
                }
            }
        }

        Box(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp)) {
            PrimaryButton(
                text = when (step) { 0 -> "Get started"; 4 -> "Start using app"; else -> "Continue" },
                onClick = { if (step < 4) go(step + 1) else onDone() },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (showCapacity) {
        NumberDialog("Original capacity", "Box capacity", if (repo.prefs.designMah > 0) repo.prefs.designMah.toString() else "", "mAh", "e.g. 5000", onConfirm = { v ->
            repo.prefs.designMah = v; repo.bump()
        }, onDismiss = { showCapacity = false })
    }
    if (showLimit) {
        val opts = listOf("No limit", "70%", "75%", "80%", "85%", "90%", "95%")
        val vals = listOf(0, 70, 75, 80, 85, 90, 95)
        ChoiceDialog("Charge limit", opts, vals.indexOf(repo.prefs.chargeLimit).coerceAtLeast(0), { repo.prefs.chargeLimit = vals[it]; repo.bump() }, { showLimit = false })
    }
}

@Composable
private fun WelcomeStep() {
    Spacer(Modifier.height(4.dp))
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        OrganicHealthGauge(
            progress = 0.94f,
            displayText = "94",
            subtitle = "Real health",
            size = 148.dp,
            accentColor = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.primaryContainer,
            badgeFill = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            charging = true
        )
    }
    Spacer(Modifier.height(14.dp))
    Text("BATTERY HEALTH", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, letterSpacing = 1.4.sp)
    Spacer(Modifier.height(4.dp))
    Text("Measured honestly.\nZero guesswork.", style = MaterialTheme.typography.headlineLarge.copy(fontFamily = GoogleSansDisplay, fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onBackground)
    Spacer(Modifier.height(6.dp))
    Text("Reads your phone's fuel gauge, charge counter and sessions directly on-device.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(16.dp))
    GroupedContainer(3) { i, shape ->
        when (i) {
            0 -> GroupedActionTile("Fuel gauge & charge counter", shape, icon = Icons.Rounded.Memory, showChevron = false)
            1 -> GroupedActionTile("Weighted confidence score", shape, icon = Icons.Rounded.Shield, showChevron = false)
            else -> GroupedActionTile("100% private · no internet", shape, icon = Icons.Rounded.Lock, showChevron = false)
        }
    }
}

@Composable
private fun PermissionsStep(
    notifications: Boolean, usage: Boolean, monitorOn: Boolean,
    onEnableNotifications: () -> Unit, onOpenUsage: () -> Unit,
    onOpenBatterySettings: () -> Unit, onEnableMonitor: () -> Unit
) {
    Text("Permissions", style = MaterialTheme.typography.headlineLarge)
    Spacer(Modifier.height(4.dp))
    Text("All optional. Tap any tile to grant.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(16.dp))
    GroupedContainer(4) { i, shape ->
        when (i) {
            0 -> GroupedActionTile("Battery Monitor", shape, subtitle = "Logs sessions, screen time & alerts", value = if (monitorOn) "On" else "Turn on", valueColor = if (monitorOn) batteryColors.healthy else MaterialTheme.colorScheme.primary, icon = Icons.Rounded.MonitorHeart, onClick = onEnableMonitor)
            1 -> GroupedActionTile("Notifications", shape, subtitle = "Live status bar % & alerts", value = if (notifications) "OK" else "Allow", valueColor = if (notifications) batteryColors.healthy else MaterialTheme.colorScheme.primary, icon = Icons.Rounded.Notifications, onClick = onEnableNotifications)
            2 -> GroupedActionTile("Usage access", shape, subtitle = "Exact screen-on time", value = if (usage) "OK" else "Allow", valueColor = if (usage) batteryColors.healthy else MaterialTheme.colorScheme.primary, icon = Icons.Rounded.Schedule, onClick = onOpenUsage)
            else -> GroupedActionTile("Background access", shape, subtitle = "Prevents overnight stoppage", value = "Open", icon = Icons.Rounded.BatteryChargingFull, onClick = onOpenBatterySettings)
        }
    }
}

@Composable
private fun PhoneStep(repo: AppRepo, onEditCapacity: () -> Unit, onEditLimit: () -> Unit) {
    val detected = remember { BatteryReader.readPhoneCapacity(repo.appContextCompat()) }
    Text("Your phone", style = MaterialTheme.typography.headlineLarge)
    Spacer(Modifier.height(4.dp))
    Text("Set the rated capacity for exact health percentages.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(16.dp))
    GroupedContainer(2) { i, shape ->
        when (i) {
            0 -> GroupedActionTile(
                "Original capacity", shape,
                subtitle = if (repo.prefs.designMah > 0) "Manual override" else "Auto-detected",
                value = if (repo.prefs.designMah > 0) "${Calc.fmtInt(repo.prefs.designMah)} mAh" else detected?.let { "${Calc.fmtInt(it)} mAh" } ?: "Set",
                icon = Icons.Rounded.Memory,
                onClick = onEditCapacity
            )
            else -> GroupedActionTile(
                "Usual charge limit", shape,
                subtitle = "Hint for estimates below 100%",
                value = if (repo.prefs.chargeLimit > 0) "${repo.prefs.chargeLimit}%" else "None",
                icon = Icons.Rounded.BatteryChargingFull,
                onClick = onEditLimit
            )
        }
    }
}

@Composable
private fun AdvancedStep() {
    Text("Advanced Mode", style = MaterialTheme.typography.headlineLarge)
    Spacer(Modifier.height(4.dp))
    Text("Optional. Adds per-app battery use & wakelocks.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(16.dp))
    GroupedContainer(2) { i, shape ->
        when (i) {
            0 -> GroupedActionTile("One-time ADB permission", shape, subtitle = "Run two commands once for live reads", icon = Icons.Rounded.Terminal, showChevron = false)
            else -> GroupedActionTile("Import batterystats file", shape, subtitle = "Pick dumpsys output anytime in Settings", icon = Icons.Rounded.Download, showChevron = false)
        }
    }
}

@Composable
private fun AllSetStep(repo: AppRepo) {
    Spacer(Modifier.height(24.dp))
    Box(Modifier.size(72.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
        Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(36.dp))
    }
    Spacer(Modifier.height(20.dp))
    Text("All set", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(6.dp))
    Text("Everything can be changed later in Settings.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(18.dp))
    val detected = remember { BatteryReader.readPhoneCapacity(repo.appContextCompat()) }
    val rows = listOf(
        "Capacity" to (if (repo.prefs.designMah > 0) "${Calc.fmtInt(repo.prefs.designMah)} mAh" else detected?.let { "${Calc.fmtInt(it)} mAh (auto)" } ?: "—"),
        "Charge limit" to (if (repo.prefs.chargeLimit > 0) "${repo.prefs.chargeLimit}%" else "None"),
        "Battery Monitor" to (if (repo.prefs.monitor) "On" else "Off"),
        "Notifications" to (if (Notifications.hasPermission(repo.appContextCompat())) "Allowed" else "Off")
    )
    GroupedContainer(rows.size) { i, shape ->
        GroupedActionTile(rows[i].first, shape, value = rows[i].second, showChevron = false)
    }
}
