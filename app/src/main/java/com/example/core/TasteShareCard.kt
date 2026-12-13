package com.example.core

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
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.data.domain.FinancialEngine
import com.example.data.model.CuratedFoodList
import com.example.data.model.FoodSpotRank
import com.example.data.model.TasteSentimentTier
import com.example.ui.components.shareTextExport
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

/**
 * Renders high-resolution editorial PNG cards (1080x1350) for Instagram Stories & WhatsApp
 * using zero-permission FileProvider sharing from cacheDir.
 */
object TasteShareCard {

    fun shareSpotCard(
        context: Context,
        spot: FoodSpotRank,
        rankPosition: Int?,
        currency: String
    ) {
        val caption = buildString {
            val rankPrefix = if (rankPosition != null) "#$rankPosition · " else ""
            appendLine("${rankPrefix}${spot.restaurantName} (${spot.city})")
            if (spot.rankScore > 0.0) {
                appendLine("Trove Taste Score: ${String.format(Locale.US, "%.1f", spot.rankScore)}/10 · ${TasteSentimentTier.fromKey(spot.sentimentTier).label}")
            }
            if (spot.signatureDishes.isNotEmpty()) {
                appendLine("Dishes tried: ${spot.signatureDishes.joinToString(", ")}")
            }
            if (spot.unfilteredNote.isNotBlank()) {
                appendLine("\"${spot.unfilteredNote}\"")
            }
            if (spot.estimatedCostForTwo > 0.0) {
                appendLine("Est. for two: ${FinancialEngine.formatCurrency(spot.estimatedCostForTwo, currency)}")
            }
            append("Ranked on Trove Taste Club · Zero Paid Promotions")
        }

        val bitmap = renderSpotCardBitmap(spot, rankPosition, currency)
        shareBitmapWithCaption(context, bitmap, "trove_spot_${spot.id.ifBlank { "card" }}.png", "Share Spot Card", caption)
    }

    fun shareListCard(
        context: Context,
        list: CuratedFoodList,
        spots: List<FoodSpotRank>,
        currency: String
    ) {
        val caption = buildString {
            appendLine("${list.title}${if (list.city.isNotBlank()) " · ${list.city}" else ""}")
            if (list.description.isNotBlank()) appendLine(list.description)
            spots.take(8).forEachIndexed { idx, s ->
                val scoreTxt = if (s.rankScore > 0.0) " (${String.format(Locale.US, "%.1f", s.rankScore)})" else ""
                val dishTxt = s.signatureDishes.firstOrNull()?.let { " — Try: $it" }.orEmpty()
                appendLine("${idx + 1}. ${s.restaurantName}$scoreTxt$dishTxt")
            }
            append("Curated on Trove Taste Club")
        }

        val bitmap = renderListCardBitmap(list, spots, currency)
        shareBitmapWithCaption(context, bitmap, "trove_list_${list.id.ifBlank { "card" }}.png", "Share Curated Food List", caption)
    }

    private fun shareBitmapWithCaption(
        context: Context,
        bitmap: Bitmap,
        fileName: String,
        chooserTitle: String,
        caption: String
    ) {
        try {
            val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
            val file = File(dir, fileName)
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            bitmap.recycle()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, caption)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, chooserTitle))
        } catch (_: Exception) {
            bitmap.recycle()
            shareTextExport(context, chooserTitle, caption)
        }
    }

    private fun renderSpotCardBitmap(
        spot: FoodSpotRank,
        rankPosition: Int?,
        currency: String
    ): Bitmap {
        val w = 1080
        val h = 1350
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        drawCardBackground(canvas, w, h)

        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#D8F552") }
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#3B2654") }

        // Top badge
        canvas.drawRoundRect(RectF(80f, 96f, 520f, 166f), 36f, 36f, pillPaint)
        val badgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E3C8FF")
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("TROVE · TASTE CLUB", 112f, 142f, badgeTextPaint)

        // Score circle
        if (spot.rankScore > 0.0) {
            canvas.drawCircle(920f, 160f, 92f, accentPaint)
            val scorePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1D132A")
                textSize = 58f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(String.format(Locale.US, "%.1f", spot.rankScore), 920f, 174f, scorePaint)
            val subScorePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#3B2654")
                textSize = 24f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(
                if (rankPosition != null) "RANK #$rankPosition" else "SCORE",
                920f,
                214f,
                subScorePaint
            )
        }

        var cursorY = 235f

        // Optional meal photo hero banner
        val photoBmp = TastePhotoHelper.decodeBase64Bitmap(spot.photoBase64)
        if (photoBmp != null && !photoBmp.isRecycled) {
            val photoRect = RectF(80f, cursorY, 1000f, cursorY + 340f)
            val saveCount = canvas.save()
            val clipPath = android.graphics.Path().apply {
                addRoundRect(photoRect, 34f, 34f, android.graphics.Path.Direction.CW)
            }
            canvas.clipPath(clipPath)
            val srcRatio = photoBmp.width.toFloat() / photoBmp.height.toFloat().coerceAtLeast(1f)
            val dstRatio = photoRect.width() / photoRect.height()
            val drawRect = if (srcRatio > dstRatio) {
                val scaledW = photoRect.height() * srcRatio
                val dx = (scaledW - photoRect.width()) / 2f
                RectF(photoRect.left - dx, photoRect.top, photoRect.right + dx, photoRect.bottom)
            } else {
                val scaledH = photoRect.width() / srcRatio
                val dy = (scaledH - photoRect.height()) / 2f
                RectF(photoRect.left, photoRect.top - dy, photoRect.right, photoRect.bottom + dy)
            }
            canvas.drawBitmap(photoBmp, null, drawRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            canvas.restoreToCount(saveCount)
            cursorY += 374f
        } else {
            cursorY = 300f
        }

        // Restaurant title
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FAF6F0")
            textSize = if (photoBmp != null) 58f else 72f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        cursorY = drawWrappedText(canvas, spot.restaurantName, 80f, cursorY, 760, titlePaint) + 16f

        // Location & cuisine line
        val metaText = buildString {
            append(spot.cuisine)
            if (spot.neighborhood.isNotBlank()) append(" · ${spot.neighborhood}")
            append(" · ${spot.city}")
            if (spot.estimatedCostForTwo > 0.0) {
                append(" · ${FinancialEngine.formatCurrency(spot.estimatedCostForTwo, currency)} for 2")
            }
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D6C7E8")
            textSize = 32f
        }
        cursorY = drawWrappedText(canvas, metaText, 80f, cursorY, 920, metaPaint) + 34f

        // Dish chips section
        if (spot.signatureDishes.isNotEmpty() && cursorY < 1050f) {
            val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#D8F552")
                textSize = 26f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("MUST-ORDER DISHES", 80f, cursorY, sectionPaint)
            cursorY += 24f

            val dishPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FAF6F0")
                textSize = 34f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            spot.signatureDishes.take(if (photoBmp != null) 2 else 4).forEach { dish ->
                cursorY = drawWrappedText(canvas, "• $dish", 88f, cursorY, 900, dishPaint) + 8f
            }
            cursorY += 22f
        }

        // Unfiltered note card
        if (spot.unfilteredNote.isNotBlank() && cursorY < 1080f) {
            val quoteCardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#2A1B3D") }
            val quoteBottom = (cursorY + 210f).coerceAtMost(1180f)
            val quoteRect = RectF(80f, cursorY, 1000f, quoteBottom)
            canvas.drawRoundRect(quoteRect, 30f, 30f, quoteCardPaint)
            val quotePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#F4ECE1")
                textSize = 32f
                typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
            }
            drawWrappedText(canvas, "\"${spot.unfilteredNote.take(160)}\"", 114f, cursorY + 32f, 840, quotePaint)
        }

        drawCardFooter(canvas, w, h)
        return bmp
    }

    private fun renderListCardBitmap(
        list: CuratedFoodList,
        spots: List<FoodSpotRank>,
        currency: String
    ): Bitmap {
        val w = 1080
        val h = 1350
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        drawCardBackground(canvas, w, h)

        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#D8F552") }
        canvas.drawRoundRect(RectF(80f, 96f, 520f, 166f), 36f, 36f, pillPaint)
        val badgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1D132A")
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("CURATED FOOD LIST", 116f, 142f, badgeTextPaint)

        var cursorY = 230f
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FAF6F0")
            textSize = 66f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        cursorY = drawWrappedText(canvas, list.title, 80f, cursorY, 920, titlePaint) + 16f

        val subtitle = listOfNotNull(
            list.city.takeIf { it.isNotBlank() },
            "${spots.size} handpicked ${if (spots.size == 1) "spot" else "spots"}"
        ).joinToString(" · ")
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D6C7E8")
            textSize = 34f
        }
        cursorY = drawWrappedText(canvas, subtitle, 80f, cursorY, 920, metaPaint) + 40f

        val rowBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#2A1B3D") }
        val numPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D8F552")
            textSize = 40f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FAF6F0")
            textSize = 36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val dishPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D6C7E8")
            textSize = 28f
        }

        spots.take(6).forEachIndexed { idx, spot ->
            if (cursorY > 1120f) return@forEachIndexed
            val rowTop = cursorY
            val rowBottom = cursorY + 124f
            canvas.drawRoundRect(RectF(80f, rowTop, 1000f, rowBottom), 28f, 28f, rowBg)
            canvas.drawText("#${idx + 1}", 112f, rowTop + 74f, numPaint)
            val titleLine = if (spot.rankScore > 0.0) {
                "${spot.restaurantName}  (${String.format(Locale.US, "%.1f", spot.rankScore)})"
            } else {
                spot.restaurantName
            }
            canvas.drawText(titleLine.take(34), 206f, rowTop + 54f, namePaint)
            val detailLine = spot.signatureDishes.firstOrNull()?.let { "Try: $it" }
                ?: "${spot.cuisine} · ${FinancialEngine.formatCurrency(spot.estimatedCostForTwo, currency)} for 2"
            canvas.drawText(detailLine.take(46), 206f, rowTop + 96f, dishPaint)
            cursorY = rowBottom + 18f
        }

        drawCardFooter(canvas, w, h)
        return bmp
    }

    private fun drawCardBackground(canvas: Canvas, w: Int, h: Int) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(
                    Color.parseColor("#1D132A"),
                    Color.parseColor("#2B1A42"),
                    Color.parseColor("#140D1E")
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)
    }

    private fun drawCardFooter(canvas: Canvas, w: Int, h: Int) {
        val divider = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#473164")
            strokeWidth = 2f
        }
        canvas.drawLine(80f, h - 130f, w - 80f, h - 130f, divider)
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#C7B5DE")
            textSize = 28f
        }
        canvas.drawText("RANKED ON TROVE · UNFILTERED · NO PAID PROMOTIONS", 80f, h - 72f, footerPaint)
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        maxWidth: Int,
        paint: TextPaint
    ): Float {
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, maxWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(6f, 1f)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
        return y + layout.height
    }
}
