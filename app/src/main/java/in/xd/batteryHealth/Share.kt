package `in`.xd.batteryHealth

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

object Sharing {
    fun copy(context: Context, label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun openUrl(context: Context, url: String): Boolean = try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (_: Throwable) { false }

    fun shareText(context: Context, text: String, title: String = "Share") {
        val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
        context.startActivity(Intent.createChooser(i, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun shareFile(context: Context, file: File, mime: String, title: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        val i = Intent(Intent.ACTION_SEND).setType(mime).putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(Intent.createChooser(i, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun createHealthCard(context: Context, repo: AppRepo): File? {
        val h = repo.health
        val s = repo.snapshot
        if (h.healthPct == null) return null
        val w = 1080
        val height = 1350
        val bmp = Bitmap.createBitmap(w, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val accent = try { context.getColor(android.R.color.system_accent1_200) } catch (_: Throwable) { Color.rgb(119, 218, 191) }
        val bgTop = Color.rgb(12, 20, 17)
        val bgBottom = Color.rgb(22, 34, 30)
        val white = Color.rgb(232, 240, 236)
        val muted = Color.rgb(166, 184, 176)

        c.drawPaint(Paint().apply {
            shader = LinearGradient(0f, 0f, w.toFloat(), height.toFloat(), bgTop, bgBottom, Shader.TileMode.CLAMP)
        })

        // Outer tonal rounded frame
        c.drawRoundRect(
            RectF(56f, 56f, w - 56f, height - 56f),
            76f, 76f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(24, 36, 32) }
        )

        fun paint(size: Float, color: Int, bold: Boolean = false): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = size
            typeface = Typeface.create(Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
        }

        c.drawText("BATTERY HEALTH", 120f, 168f, paint(30f, accent, true))
        c.drawText("${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}", 120f, 224f, paint(36f, muted))

        // Expressive arc gauge
        val cx = w / 2f
        val cy = 505f
        val r = 200f
        val arcRect = RectF(cx - r, cy - r, cx + r, cy + r)
        c.drawArc(arcRect, 135f, 270f, false, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(46, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 34f
            strokeCap = Paint.Cap.ROUND
        })
        val sweep = (h.healthPct / 100.0).toFloat().coerceIn(0f, 1.02f) * 270f
        c.drawArc(arcRect, 135f, sweep, false, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            style = Paint.Style.STROKE
            strokeWidth = 34f
            strokeCap = Paint.Cap.ROUND
        })
        val pctText = "${h.healthPct.roundToInt()}%"
        val pctPaint = paint(124f, white, true).apply { textAlign = Paint.Align.CENTER }
        c.drawText(pctText, cx, cy + 36f, pctPaint)
        val subPaint = paint(34f, muted).apply { textAlign = Paint.Align.CENTER }
        c.drawText(if (h.direct) "Direct · 100%" else if (h.estimate) "Estimated" else "Combined", cx, cy + 92f, subPaint)

        val capStr = "${Calc.fmtInt(h.capacityInt ?: 0)} of ${Calc.fmtInt(h.originalMah?.roundToInt() ?: 0)} mAh"
        c.drawText(capStr, cx, 800f, paint(52f, white, true).apply { textAlign = Paint.Align.CENTER })

        var y = 920f
        fun row(label: String, value: String) {
            c.drawText(label, 120f, y, paint(34f, muted))
            val p = paint(36f, white, true)
            c.drawText(value, w - 120f - p.measureText(value), y, p)
            y += 74f
        }
        row("Confidence", h.confidence.ifBlank { if (h.direct) "Measured at 100%" else "Estimated" })
        row("Cycles reported", s.chip.cycles?.toString() ?: "Not reported")
        row("Level now", s.level?.let { "$it%" } ?: "—")
        row("Methods", if (h.methods.isNotEmpty()) "${h.methods.count { it.included }} weighted" else "Charge counter")

        c.drawText("Measured on-device · ${SimpleDateFormat("d MMM yyyy", Locale.US).format(Date())}", 120f, height - 118f, paint(28f, muted))
        val dir = File(context.cacheDir, "share").apply { mkdirs() }
        val f = File(dir, "battery-health-card.png")
        return try {
            FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            f
        } catch (_: Throwable) { null }
    }

    fun feedbackText(repo: AppRepo, topic: String, message: String, includeDetails: Boolean): String {
        if (!includeDetails) return "Battery Health – Feedback\n\nTopic: $topic\n\n${message.ifBlank { "(no message)" }}"
        val s = repo.snapshot
        val h = repo.health
        return buildString {
            appendLine("Battery Health – Feedback")
            appendLine()
            appendLine("Topic: $topic")
            appendLine(message.ifBlank { "(no message)" })
            appendLine()
            appendLine("— Phone —")
            appendLine("Model: ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}")
            appendLine("Android ${android.os.Build.VERSION.RELEASE} (SDK ${android.os.Build.VERSION.SDK_INT})")
            appendLine("App 1.0.0 (1)")
            appendLine()
            appendLine("— Battery —")
            appendLine("Level ${s.level ?: "n/a"}% · ${s.statusLabel} · ${s.plugLabel}")
            appendLine("Counter: ${Calc.fmtMah(s.counterMah)} / Rated: ${Calc.fmtMah(s.capacityMah)}")
            appendLine("Health: ${h.healthPct?.let { "${Calc.fmtNumber(it)}%" } ?: "n/a"} · Temp: ${Calc.fmtTemp(s.tempC)}")
        }
    }

    fun feedbackUrl(repo: AppRepo, topic: String, message: String, includeDetails: Boolean): String {
        val url = Uri.parse("https://docs.google.com/forms/d/e/1FAIpQLScQrTC2h3ksudcliFCCklMRmwYxvLvejR1PvipF1Pi7KVegfg/viewform")
            .buildUpon().appendQueryParameter("usp", "pp_url")
            .appendQueryParameter("entry.15216877", topic)
            .appendQueryParameter("entry.1086716108", "Android ${android.os.Build.VERSION.RELEASE} · ${android.os.Build.DISPLAY}")
            .appendQueryParameter("entry.343264377", "1.0.0 (1)")
        val h = repo.health
        if (repo.prefs.settingsPct > 0) url.appendQueryParameter("entry.630336924", "${repo.prefs.settingsPct}%")
        if (h.healthPct != null) url.appendQueryParameter("entry.253167367", String.format(Locale.US, "%.1f%%", h.healthPct))
        val body = if (includeDetails) feedbackText(repo, topic, message, true) else message
        url.appendQueryParameter("entry.1477730305", body.take(3500))
        return url.build().toString()
    }
}
