package com.belajar.spoint.ui.share

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.media.ExifInterface
import android.net.Uri
import android.text.TextPaint
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.graphics.drawable.DrawableCompat
import com.belajar.spoint.R
import com.belajar.spoint.data.Formatters
import com.belajar.spoint.model.SportType
import com.belajar.spoint.model.WorkoutSession
import java.io.File
import java.io.FileOutputStream

object PhotoOverlayRenderer {

    fun loadOrientedBitmap(context: Context, uri: Uri, maxDimension: Int = 1920): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

        var sampleSize = 1
        val longest = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
        while (longest / sampleSize > maxDimension) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        val rotation = readExifRotation(context, uri)
        if (rotation == 0f) return raw

        val matrix = Matrix().apply { postRotate(rotation) }
        val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
        if (rotated != raw) raw.recycle()
        return rotated
    }

    private fun readExifRotation(context: Context, uri: Uri): Float {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        }.getOrDefault(0f)
    }

    fun renderAndShare(
        context: Context,
        sourceBitmap: Bitmap,
        session: WorkoutSession,
        preset: OverlayStylePreset,
        normalizedCenterX: Float,
        normalizedCenterY: Float
    ) {
        val outBitmap = sourceBitmap.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(outBitmap)

        val w = outBitmap.width.toFloat()
        val h = outBitmap.height.toFloat()
        val minDim = minOf(w, h)
        val scale = minDim / 1080f

        val boxWidth = w * 0.84f
        val boxHeight = 250f * scale
        val (cxNorm, cyNorm) = OverlayGeometry.clampCenter(
            normalizedCenterX,
            normalizedCenterY,
            (boxWidth / 2f) / w,
            (boxHeight / 2f) / h
        )

        val centerX = cxNorm * w
        val centerY = cyNorm * h
        val left = centerX - boxWidth / 2f
        val top = centerY - boxHeight / 2f
        val right = centerX + boxWidth / 2f
        val bottom = centerY + boxHeight / 2f

        preset.backdropColorArgb?.let { bgColor ->
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor }
            canvas.drawRoundRect(RectF(left, top, right, bottom), 28f * scale, 28f * scale, bgPaint)
        }

        val headerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = preset.textColorArgb
            textSize = 26f * scale
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            preset.shadowColorArgb?.let { setShadowLayer(6f * scale, 0f, 2f * scale, it) }
        }
        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = preset.textColorArgb
            alpha = 215
            textSize = 23f * scale
            preset.shadowColorArgb?.let { setShadowLayer(5f * scale, 0f, 2f * scale, it) }
        }
        val valuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = preset.textColorArgb
            textSize = 44f * scale
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            preset.shadowColorArgb?.let { setShadowLayer(8f * scale, 0f, 2f * scale, it) }
        }

        val padX = 30f * scale
        val headerY = top + 46f * scale
        val sportIconRes = if (session.sportType == SportType.CYCLING) {
            R.drawable.ic_sport_bike
        } else {
            R.drawable.ic_sport_run
        }
        drawTintedIcon(
            context, canvas, sportIconRes,
            left = (left + padX).toInt(),
            top = (headerY - 26f * scale).toInt(),
            sizePx = (30f * scale).toInt(),
            tintColor = preset.textColorArgb
        )
        canvas.drawText(
            "SPOINT • ${session.sportType.label.uppercase()}",
            left + padX + 40f * scale,
            headerY,
            headerPaint
        )

        // 3 clean metrics evenly spaced
        val colWidth = (boxWidth - padX * 2f) / 3f
        val labelY = top + 122f * scale
        val valueY = top + 186f * scale
        val iconSize = (24f * scale).toInt()

        // Col 1: Jarak
        drawStatCol(
            context = context,
            canvas = canvas,
            iconRes = R.drawable.ic_stat_location,
            label = "Jarak",
            value = "${Formatters.formatDistanceKm(session.distanceMeters)} km",
            x = left + padX,
            labelY = labelY,
            valueY = valueY,
            iconSize = iconSize,
            scale = scale,
            tint = preset.textColorArgb,
            labelPaint = labelPaint,
            valuePaint = valuePaint
        )

        // Col 2: Waktu
        drawStatCol(
            context = context,
            canvas = canvas,
            iconRes = R.drawable.ic_stat_timer,
            label = "Waktu",
            value = Formatters.formatDurationReadable(session.movingSeconds),
            x = left + padX + colWidth,
            labelY = labelY,
            valueY = valueY,
            iconSize = iconSize,
            scale = scale,
            tint = preset.textColorArgb,
            labelPaint = labelPaint,
            valuePaint = valuePaint
        )

        // Col 3: Speed / Pace
        val avgLabel = if (session.sportType == SportType.CYCLING) "Avg Speed" else "Avg Pace"
        val avgVal = if (session.sportType == SportType.CYCLING) {
            "${Formatters.formatSpeedKmh(session.avgSpeedKmh)} km/j"
        } else {
            "${Formatters.formatPace(Formatters.speedToPaceSeconds(session.avgSpeedKmh))} /km"
        }
        drawStatCol(
            context = context,
            canvas = canvas,
            iconRes = R.drawable.ic_stat_speed,
            label = avgLabel,
            value = avgVal,
            x = left + padX + colWidth * 2f,
            labelY = labelY,
            valueY = valueY,
            iconSize = iconSize,
            scale = scale,
            tint = preset.textColorArgb,
            labelPaint = labelPaint,
            valuePaint = valuePaint
        )

        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(dir, "spoint_overlay_${session.id}_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            outBitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        outBitmap.recycle()

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "${session.title} — Spoint")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Bagikan Foto Overlay"))
    }

    private fun drawStatCol(
        context: Context,
        canvas: Canvas,
        iconRes: Int,
        label: String,
        value: String,
        x: Float,
        labelY: Float,
        valueY: Float,
        iconSize: Int,
        scale: Float,
        tint: Int,
        labelPaint: TextPaint,
        valuePaint: TextPaint
    ) {
        drawTintedIcon(
            context,
            canvas,
            iconRes,
            left = x.toInt(),
            top = (labelY - 21f * scale).toInt(),
            sizePx = iconSize,
            tintColor = tint
        )
        canvas.drawText(label, x + iconSize + 6f * scale, labelY, labelPaint)
        canvas.drawText(value, x, valueY, valuePaint)
    }

    private fun drawTintedIcon(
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
}
