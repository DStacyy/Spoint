package com.belajar.spoint.ui.share

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.belajar.spoint.data.Formatters
import com.belajar.spoint.model.SportType
import com.belajar.spoint.model.WorkoutSession
import java.io.File
import java.io.FileOutputStream

object ShareCardRenderer {

    fun shareSessionCard(context: Context, session: WorkoutSession) {
        val bitmap = renderBitmap(session)
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(dir, "spoint_summary_${session.id}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_TEXT,
                "${session.title} — ${Formatters.formatDistanceKm(session.distanceMeters)} km bersama Spoint!"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Bagikan Kartu Ringkasan"))
    }

    private fun renderBitmap(session: WorkoutSession): Bitmap {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Soft pastel background
        canvas.drawColor(Color.parseColor("#F4F9F5"))

        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5FA87D")
        }
        val accentSoftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D9F0E2")
        }
        val barTrackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#EAF2EC")
        }

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1A241E")
            textSize = 54f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5B6B61")
            textSize = 30f
        }
        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5B6B61")
            textSize = 26f
        }
        val statPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1A241E")
            textSize = 52f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        // Top brand pill
        canvas.drawRoundRect(RectF(64f, 64f, 300f, 124f), 30f, 30f, accentSoftPaint)
        val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#133822")
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("SPOINT", 110f, 105f, brandPaint)

        // Sport type label on top right
        val sportLabel = session.sportType.label.uppercase()
        val sportTextWidth = brandPaint.measureText(sportLabel)
        canvas.drawText(sportLabel, width - 64f - sportTextWidth, 105f, brandPaint)

        // Title & Date
        canvas.drawText(session.title.take(28), 64f, 200f, titlePaint)
        canvas.drawText(Formatters.formatDateTime(session.startTimeMillis), 64f, 248f, subPaint)

        // Hero stats card
        canvas.drawRoundRect(RectF(64f, 290f, width - 64f, 570f), 32f, 32f, cardPaint)
        canvas.drawText("JARAK TEMPUH", 104f, 355f, labelPaint)
        canvas.drawText("${Formatters.formatDistanceKm(session.distanceMeters)} km", 104f, 415f, statPaint)

        canvas.drawText("WAKTU BERGERAK", 560f, 355f, labelPaint)
        canvas.drawText(Formatters.formatDurationReadable(session.movingSeconds), 560f, 415f, statPaint)

        val avgLabel = if (session.sportType == SportType.CYCLING) "RATA-RATA" else "RATA-RATA PACE"
        canvas.drawText(avgLabel, 104f, 480f, labelPaint)
        canvas.drawText(Formatters.formatPrimaryMetric(session.sportType, session.avgSpeedKmh), 104f, 538f, statPaint)

        canvas.drawText("MAKSIMUM", 560f, 480f, labelPaint)
        canvas.drawText("${Formatters.formatSpeedKmh(session.maxSpeedKmh)} km/j", 560f, 538f, statPaint)

        // Splits card
        canvas.drawRoundRect(RectF(64f, 600f, width - 64f, 1030f), 32f, 32f, cardPaint)
        val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1A241E")
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("Splits per 1 KM", 104f, 662f, sectionPaint)

        val displayedSplits = session.splits.take(5)
        if (displayedSplits.isEmpty()) {
            canvas.drawText("Belum ada segmen 1 km tercatat", 104f, 750f, subPaint)
        } else {
            val maxSpeed = displayedSplits.maxOf { it.avgSpeedKmh }.coerceAtLeast(1.0)
            var y = 710f
            displayedSplits.forEach { split ->
                val kmLabel = if (split.isPartial) "Km ${split.kmIndex}*" else "Km ${split.kmIndex}"
                canvas.drawText(kmLabel, 104f, y + 32f, subPaint)

                val trackLeft = 220f
                val trackRight = width - 250f
                canvas.drawRoundRect(RectF(trackLeft, y, trackRight, y + 42f), 14f, 14f, barTrackPaint)

                val frac = (split.avgSpeedKmh / maxSpeed).toFloat().coerceIn(0.18f, 1f)
                val barRight = trackLeft + (trackRight - trackLeft) * frac
                canvas.drawRoundRect(RectF(trackLeft, y, barRight, y + 42f), 14f, 14f, accentPaint)

                val valText = when (session.sportType) {
                    SportType.CYCLING -> "${Formatters.formatSpeedKmh(split.avgSpeedKmh)} km/j"
                    SportType.RUNNING -> "${Formatters.formatPace(split.paceSecondsPerKm)} /km"
                }
                canvas.drawText(valText, trackRight + 20f, y + 32f, subPaint)
                y += 62f
            }
        }

        // Fun Fact Banner
        canvas.drawRoundRect(RectF(64f, 1060f, width - 64f, 1265f), 32f, 32f, accentSoftPaint)
        val factTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#133822")
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("FUN FACT SESI INI", 104f, 1112f, factTitlePaint)

        val factBodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#133822")
            textSize = 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val staticLayout = StaticLayout.Builder
            .obtain(session.funFactText, 0, session.funFactText.length, factBodyPaint, width - 208)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setMaxLines(3)
            .build()
        canvas.save()
        canvas.translate(104f, 1130f)
        staticLayout.draw(canvas)
        canvas.restore()

        // Footer
        val footerText = "Dicatat secara offline dengan Spoint"
        val fw = labelPaint.measureText(footerText)
        canvas.drawText(footerText, (width - fw) / 2f, 1315f, labelPaint)

        return bitmap
    }
}
