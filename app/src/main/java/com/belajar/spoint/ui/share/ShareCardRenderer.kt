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
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.graphics.drawable.DrawableCompat
import com.belajar.spoint.R
import com.belajar.spoint.data.AppStringsProvider
import com.belajar.spoint.data.Formatters
import com.belajar.spoint.data.FunFactProvider
import com.belajar.spoint.model.AppLanguage
import com.belajar.spoint.model.SportType
import com.belajar.spoint.model.WorkoutSession
import java.io.File
import java.io.FileOutputStream

object ShareCardRenderer {

    fun shareSessionCard(
        context: Context,
        session: WorkoutSession,
        language: AppLanguage = AppLanguage.INDONESIAN
    ) {
        val bitmap = renderBitmap(context, session, language)
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(dir, "stadia_summary_${session.id}.png")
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
                "${session.title} — ${Formatters.formatDistanceKm(session.distanceMeters)} km • Stadia"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, AppStringsProvider.get(language).shareSheetTitle))
    }

    fun saveSessionCardToGallery(
        context: Context,
        session: WorkoutSession,
        language: AppLanguage = AppLanguage.INDONESIAN
    ): Boolean {
        val bitmap = renderBitmap(context, session, language)
        val ok = GallerySaver.savePngToGallery(
            context,
            bitmap,
            "Stadia_${session.id}_${System.currentTimeMillis()}"
        )
        bitmap.recycle()
        return ok
    }

    private fun drawVectorIcon(
        context: Context,
        canvas: Canvas,
        drawableRes: Int,
        left: Int,
        top: Int,
        sizePx: Int,
        tintColor: Int
    ) {
        val drawable = ContextCompat.getDrawable(context, drawableRes)?.mutate() ?: return
        DrawableCompat.setTint(drawable, tintColor)
        drawable.setBounds(left, top, left + sizePx, top + sizePx)
        drawable.draw(canvas)
    }

    private fun renderBitmap(
        context: Context,
        session: WorkoutSession,
        language: AppLanguage
    ): Bitmap {
        val strings = AppStringsProvider.get(language)
        val localizedFact = FunFactProvider.generate(session.distanceMeters, language)
        val isEn = language == AppLanguage.ENGLISH

        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        canvas.drawColor(Color.parseColor("#F4F9F5"))

        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#5FA87D") }
        val accentSoftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#D9F0E2") }
        val barTrackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#EAF2EC") }

        val darkInk = Color.parseColor("#1A241E")
        val mutedInk = Color.parseColor("#5B6B61")
        val darkGreenInk = Color.parseColor("#133822")

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkInk
            textSize = 50f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedInk
            textSize = 30f
        }
        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedInk
            textSize = 26f
        }
        val statPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkInk
            textSize = 50f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        // Top brand pill
        canvas.drawRoundRect(RectF(64f, 64f, 290f, 124f), 30f, 30f, accentSoftPaint)
        val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkGreenInk
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("STADIA", 106f, 105f, brandPaint)

        // Sport type badge + icon on top right
        val sportLabel = session.sportType.label(language).uppercase()
        val sportTextWidth = brandPaint.measureText(sportLabel)
        val sportIconRes = when (session.sportType) {
            SportType.CYCLING -> R.drawable.ic_sport_bike
            SportType.RUNNING -> R.drawable.ic_sport_run
            SportType.WALKING -> R.drawable.ic_sport_walk
        }
        drawVectorIcon(
            context, canvas, sportIconRes,
            left = (width - 64f - sportTextWidth - 44f).toInt(),
            top = 76,
            sizePx = 34,
            tintColor = darkGreenInk
        )
        canvas.drawText(sportLabel, width - 64f - sportTextWidth, 105f, brandPaint)

        // Session header circle icon + title + date
        canvas.drawCircle(110f, 206f, 44f, accentSoftPaint)
        drawVectorIcon(context, canvas, sportIconRes, left = 84, top = 180, sizePx = 52, tintColor = darkGreenInk)
        canvas.drawText(session.title.take(24), 174f, 202f, titlePaint)
        canvas.drawText(Formatters.formatDateTime(session.startTimeMillis, language), 174f, 246f, subPaint)

        // Hero stats card with icons
        canvas.drawRoundRect(RectF(64f, 290f, width - 64f, 570f), 32f, 32f, cardPaint)

        drawVectorIcon(context, canvas, R.drawable.ic_stat_location, left = 104, top = 330, sizePx = 28, tintColor = mutedInk)
        canvas.drawText(strings.distanceLabel, 142f, 354f, labelPaint)
        canvas.drawText("${Formatters.formatDistanceKm(session.distanceMeters)} km", 104f, 414f, statPaint)

        drawVectorIcon(context, canvas, R.drawable.ic_stat_timer, left = 560, top = 330, sizePx = 28, tintColor = mutedInk)
        canvas.drawText(strings.movingTimeLabel, 598f, 354f, labelPaint)
        canvas.drawText(Formatters.formatDurationReadable(session.movingSeconds, language), 560f, 414f, statPaint)

        val avgLabel = if (session.sportType == SportType.CYCLING) {
            strings.summaryAvgSpeed.uppercase()
        } else {
            strings.summaryAvgPace.uppercase()
        }
        drawVectorIcon(context, canvas, R.drawable.ic_stat_speed, left = 104, top = 456, sizePx = 28, tintColor = mutedInk)
        canvas.drawText(avgLabel, 142f, 480f, labelPaint)
        canvas.drawText(Formatters.formatPrimaryMetric(session.sportType, session.avgSpeedKmh, language), 104f, 538f, statPaint)

        drawVectorIcon(context, canvas, R.drawable.ic_stat_bolt, left = 560, top = 456, sizePx = 28, tintColor = mutedInk)
        canvas.drawText(strings.maxLabel, 598f, 480f, labelPaint)
        canvas.drawText("${Formatters.formatSpeedKmh(session.maxSpeedKmh)} ${Formatters.speedUnit(language)}", 560f, 538f, statPaint)

        // Splits card
        canvas.drawRoundRect(RectF(64f, 600f, width - 64f, 1030f), 32f, 32f, cardPaint)
        val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkInk
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(strings.splitsTitle, 104f, 662f, sectionPaint)

        val displayedSplits = session.splits.take(5)
        if (displayedSplits.isEmpty()) {
            val emptySplitMsg = if (isEn) "No 1 km segments recorded yet" else "Belum ada segmen 1 km tercatat"
            canvas.drawText(emptySplitMsg, 104f, 750f, subPaint)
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
                    SportType.CYCLING -> "${Formatters.formatSpeedKmh(split.avgSpeedKmh)} ${Formatters.speedUnit(language)}"
                    SportType.RUNNING, SportType.WALKING -> "${Formatters.formatPace(split.paceSecondsPerKm)} /km"
                }
                canvas.drawText(valText, trackRight + 20f, y + 32f, subPaint)
                y += 62f
            }
        }

        // Fun Fact Banner with sparkle icon
        canvas.drawRoundRect(RectF(64f, 1060f, width - 64f, 1265f), 32f, 32f, accentSoftPaint)
        canvas.drawCircle(126f, 1162f, 36f, accentPaint)
        drawVectorIcon(context, canvas, R.drawable.ic_stat_sparkle, left = 104, top = 1140, sizePx = 44, tintColor = Color.WHITE)

        val factTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkGreenInk
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(strings.funFactTitle.uppercase(), 184f, 1112f, factTitlePaint)

        val factBodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkGreenInk
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val staticLayout = StaticLayout.Builder
            .obtain(localizedFact.text, 0, localizedFact.text.length, factBodyPaint, width - 268)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setMaxLines(3)
            .build()
        canvas.save()
        canvas.translate(184f, 1130f)
        staticLayout.draw(canvas)
        canvas.restore()

        val footerText = if (isEn) "Recorded offline with Stadia" else "Dicatat secara offline dengan Stadia"
        val fw = labelPaint.measureText(footerText)
        canvas.drawText(footerText, (width - fw) / 2f, 1315f, labelPaint)

        return bitmap
    }
}
