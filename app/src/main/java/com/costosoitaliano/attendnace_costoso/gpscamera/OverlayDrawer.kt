package com.costosoitaliano.attendnace_costoso.gpscamera

import android.graphics.*
import android.util.Log
import java.util.*
import kotlin.math.max

fun drawOverlay(src: Bitmap, info: LocationInfo): Bitmap {
    val w = src.width
    val h = src.height
    val result = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = Canvas(result)
    c.drawBitmap(src, 0f, 0f, null)

    // Panel height
    val panelHeight = (h * 0.20f).coerceAtLeast(400f)
    val panelTop = h - panelHeight

    // Background overlay
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#E61F1F1F")
    }
    c.drawRect(0f, panelTop, w.toFloat(), h.toFloat(), bgPaint)

    // Scaling factor
    val scaleFactor = max(w, h) / 1080f
    val titleSizeRaw = 20f * scaleFactor
    val textSizeRaw = 20f * scaleFactor
    val badgeSizeRaw = 20f * scaleFactor

    val actualTitleSize = titleSizeRaw
    val actualTextSize = textSizeRaw
    val actualBadgeSize = badgeSizeRaw

    Log.d("GPSOverlay", "scaleFactor=$scaleFactor, titleSizeRaw=$titleSizeRaw, textSizeRaw=$textSizeRaw")

    val horizontalPadding = w * 0.05f
    val verticalPadding = h * 0.04f
    val lineSpacingFactor = 0.3f

    val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }

    val titlePaint = Paint(white).apply {
        textSize = actualTitleSize
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val textPaint = Paint(white).apply {
        textSize = actualTextSize
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
    }
    val badgePaint = Paint(white).apply {
        textSize = actualBadgeSize
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    val title = if (info.address.length > 40) {
        info.address.substring(0, 40) + "..."
    } else info.address
    val coord = "Lat: ${"%.6f".format(Locale.US, info.lat)}  Long: ${"%.6f".format(Locale.US, info.lon)}"
    val time = info.timeText
    val gmt = "GMT ${info.gmtOffset}"

    fun heightFromFM(p: Paint): Float {
        val fm = p.fontMetrics
        return fm.descent - fm.ascent
    }
    val titleHeight = heightFromFM(titlePaint)
    val textHeight = heightFromFM(textPaint)

    var currentY = panelTop + verticalPadding - titlePaint.fontMetrics.ascent

    c.drawText(title, horizontalPadding, currentY, titlePaint)
    currentY += titleHeight + (titleHeight * lineSpacingFactor)

    c.drawText(coord, horizontalPadding, currentY, textPaint)
    currentY += textHeight + (textHeight * lineSpacingFactor)

    c.drawText(time, horizontalPadding, currentY, textPaint)
    currentY += textHeight + (textHeight * lineSpacingFactor)

    c.drawText(gmt, horizontalPadding, currentY, textPaint)

    val badgeText = "GPS Map Camera"
    val badgeTextWidth = badgePaint.measureText(badgeText)
    val badgeBgPadding = actualBadgeSize * 0.8f
    val badgeRect = RectF(
        w - badgeTextWidth - badgeBgPadding * 2 - horizontalPadding,
        panelTop + verticalPadding,
        w - horizontalPadding,
        panelTop + verticalPadding + actualBadgeSize + badgeBgPadding * 2
    )

    val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#CC2196F3")
    }
    val cornerRadius = actualBadgeSize * 0.5f
    c.drawRoundRect(badgeRect, cornerRadius, cornerRadius, badgeBgPaint)

    c.drawText(
        badgeText,
        badgeRect.left + badgeBgPadding,
        badgeRect.top + badgeBgPadding - badgePaint.fontMetrics.ascent,
        badgePaint
    )

    return result
}
