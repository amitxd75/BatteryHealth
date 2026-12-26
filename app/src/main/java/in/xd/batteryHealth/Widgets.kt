package `in`.xd.batteryHealth

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.view.View
import android.widget.RemoteViews
import kotlin.math.roundToInt

private fun accentColor(context: Context): Int = try {
    context.getColor(android.R.color.system_accent1_200)
} catch (_: Throwable) { 0xFF77DABF.toInt() }

private fun clickIntent(context: Context): PendingIntent {
    val i = Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
    return PendingIntent.getActivity(context, 0, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
}

private fun RemoteViews.tintProgress(context: Context, id: Int) {
    runCatching { setColorStateList(id, "setProgressTintList", ColorStateList.valueOf(accentColor(context))) }
}

abstract class BaseWidget : AppWidgetProvider() {
    abstract fun render(context: Context, views: RemoteViews, widgetId: Int, repo: AppRepo, layoutId: Int)

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val repo = AppRepo.get(context)
        for (id in appWidgetIds) appWidgetManager.updateAppWidget(id, build(context, id, repo))
    }

    override fun onAppWidgetOptionsChanged(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: android.os.Bundle) {
        appWidgetManager.updateAppWidget(appWidgetId, build(context, appWidgetId, AppRepo.get(context)))
    }

    private fun build(context: Context, id: Int, repo: AppRepo): RemoteViews {
        val minWidth = AppWidgetManager.getInstance(context).getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 110)
        val layoutId = layoutFor(minWidth, repo)
        val views = RemoteViews(context.packageName, layoutId)
        views.setOnClickPendingIntent(R.id.widget_root, clickIntent(context))
        runCatching { views.setTextColor(R.id.widget_title, accentColor(context)) }
        render(context, views, id, repo, layoutId)
        return views
    }

    open fun layoutFor(minWidth: Int, repo: AppRepo): Int = R.layout.widget_generic
}

class BatteryWidget : BaseWidget() {
    override fun layoutFor(minWidth: Int, repo: AppRepo): Int =
        if (minWidth >= 220) R.layout.widget_battery_large else R.layout.widget_battery_small

    override fun render(context: Context, views: RemoteViews, widgetId: Int, repo: AppRepo, layoutId: Int) {
        val h = repo.health
        val s = repo.snapshot
        views.setTextViewText(R.id.widget_value, h.healthPct?.let { "${it.roundToInt()}%" } ?: "—")
        views.setTextViewText(R.id.widget_title, "Real health")
        views.setTextViewText(R.id.widget_time, Calc.fmtTime(s.ts))
        val level = s.level?.let { "$it%" } ?: "—"
        views.setTextViewText(R.id.widget_sub, "Level $level · ${s.statusLabel}")
        if (layoutId == R.layout.widget_battery_large) {
            val caption = if (h.healthPct != null && h.capacityInt != null && h.originalMah != null) {
                "${Calc.fmtInt(h.capacityInt!!)} of ${Calc.fmtInt(h.originalMah.roundToInt())} mAh"
            } else "Charge to 100% to measure"
            views.setTextViewText(R.id.widget_cap, caption)
        }
        views.setProgressBar(R.id.widget_progress, 100, s.level ?: 0, false)
        views.tintProgress(context, R.id.widget_progress)
    }
}

class TempWidget : BaseWidget() {
    override fun render(context: Context, views: RemoteViews, widgetId: Int, repo: AppRepo, layoutId: Int) {
        val s = repo.snapshot
        views.setTextViewText(R.id.widget_title, "Temperature")
        views.setTextViewText(R.id.widget_value, s.tempC?.let { "${Calc.fmtNumber(it)}°C" } ?: "—")
        views.setTextViewText(R.id.widget_sub, "${Calc.heatInfo(s.tempC, repo.thermalStatus).first} · ${s.level?.let { "$it%" } ?: "—"}")
        views.setViewVisibility(R.id.widget_progress, View.GONE)
    }
}

class PowerWidget : BaseWidget() {
    override fun render(context: Context, views: RemoteViews, widgetId: Int, repo: AppRepo, layoutId: Int) {
        val s = repo.snapshot
        views.setTextViewText(R.id.widget_title, if (s.plugged) "Charging power" else "Battery power")
        views.setTextViewText(
            R.id.widget_value,
            when {
                s.full -> "Full"
                s.powerW != null -> "${Calc.fmtNumber(s.powerW!!)} W"
                else -> "—"
            }
        )
        views.setTextViewText(
            R.id.widget_sub,
            if (s.plugged) "${s.currentMa?.let { "${Calc.fmtNumber(kotlin.math.abs(it), 0)} mA" } ?: "—"} · ${s.plugLabel}"
            else "${s.level?.let { "$it%" } ?: "—"} · On battery"
        )
        views.setViewVisibility(R.id.widget_progress, View.GONE)
    }
}

class VoltageWidget : BaseWidget() {
    override fun render(context: Context, views: RemoteViews, widgetId: Int, repo: AppRepo, layoutId: Int) {
        val s = repo.snapshot
        views.setTextViewText(R.id.widget_title, "Voltage")
        views.setTextViewText(R.id.widget_value, s.voltageMv?.let { "${Calc.fmtNumber(it / 1000.0, 2)} V" } ?: "—")
        views.setTextViewText(R.id.widget_sub, "${s.cellLabel} · ${s.level?.let { "$it%" } ?: "—"}")
        views.setViewVisibility(R.id.widget_progress, View.GONE)
    }
}

class StatusWidget : BaseWidget() {
    override fun render(context: Context, views: RemoteViews, widgetId: Int, repo: AppRepo, layoutId: Int) {
        val s = repo.snapshot
        views.setTextViewText(R.id.widget_title, "Battery status")
        views.setTextViewText(R.id.widget_value, s.statusLabel)
        val eta = if (s.charging && !s.full) Calc.chargeEtaMs(s, repo.activeSession, 100)?.let { " · Full in ${Calc.fmtDurationCompact(it)}" } ?: "" else ""
        views.setTextViewText(R.id.widget_sub, "${s.level?.let { "$it%" } ?: "—"} · ${s.plugLabel}$eta")
        views.setViewVisibility(R.id.widget_progress, View.GONE)
    }
}

class AppsWidget : BaseWidget() {
    override fun layoutFor(minWidth: Int, repo: AppRepo): Int = R.layout.widget_apps

    override fun render(context: Context, views: RemoteViews, widgetId: Int, repo: AppRepo, layoutId: Int) {
        val stats = repo.advancedStats
        val apps = stats?.apps?.take(3).orEmpty()
        val total = stats?.totalMah ?: 0.0
        views.setTextViewText(R.id.widget_title, "Top battery use")
        views.setTextViewText(R.id.widget_time, stats?.source ?: "Advanced")
        val names = intArrayOf(R.id.app1_name, R.id.app2_name, R.id.app3_name)
        val vals = intArrayOf(R.id.app1_val, R.id.app2_val, R.id.app3_val)
        for (i in 0..2) {
            val app = apps.getOrNull(i)
            views.setTextViewText(names[i], app?.label ?: "—")
            // Fixed bug: previously printed mAh with a '%' suffix!
            val label = when {
                app == null -> "—"
                total > 0.0 -> "${Calc.fmtNumber(app.mah * 100.0 / total, 0)}%"
                else -> "${Calc.fmtNumber(app.mah, 0)} mAh"
            }
            views.setTextViewText(vals[i], label)
        }
        views.setTextViewText(
            R.id.widget_sub,
            if (apps.isEmpty()) "Enable Advanced Mode for app drain"
            else if (total > 0.0) "Share of ${Calc.fmtNumber(total, 0)} mAh used"
            else "Battery used per app"
        )
    }
}

object WidgetUpdater {
    fun updateAll(context: Context) {
        val mgr = AppWidgetManager.getInstance(context)
        val repo = AppRepo.get(context)
        val all = listOf(
            BatteryWidget::class.java, TempWidget::class.java, PowerWidget::class.java,
            VoltageWidget::class.java, StatusWidget::class.java, AppsWidget::class.java
        )
        for (cls in all) {
            val ids = mgr.getAppWidgetIds(ComponentName(context, cls))
            if (ids.isEmpty()) continue
            val base = cls.getDeclaredConstructor().newInstance() as BaseWidget
            for (id in ids) {
                val minWidth = mgr.getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 110)
                val layout = base.layoutFor(minWidth, repo)
                val views = RemoteViews(context.packageName, layout)
                views.setOnClickPendingIntent(R.id.widget_root, clickIntent(context))
                runCatching { views.setTextColor(R.id.widget_title, accentColor(context)) }
                base.render(context, views, id, repo, layout)
                mgr.updateAppWidget(id, views)
            }
        }
    }
}
