package com.example.core

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.data.domain.FinancialEngine
import com.example.data.model.CuratedFoodList
import com.example.data.model.FoodSpotRank
import com.example.data.model.TastePersonalityProfile
import com.example.data.model.TasteSentimentTier
import com.example.data.model.normalizeClinkCity
import com.example.ui.components.shareTextExport
import java.io.File
import java.io.FileOutputStream

enum class TasteShareTarget(val label: String) {
    WHATSAPP("WhatsApp"),
    INSTAGRAM_STORIES("Instagram Stories"),
    SYSTEM("More Apps")
}

/**
 * Renders high-resolution, zero-star, rank-first editorial PNG cards for WhatsApp
 * and Instagram Stories (9:16 story canvas) using zero-permission FileProvider sharing.
 */
object TasteShareCard {

    fun shareSpotCard(
        context: Context,
        spot: FoodSpotRank,
        rankPosition: Int?,
        currency: String,
        target: TasteShareTarget = TasteShareTarget.SYSTEM
    ) {
        val tier = TasteSentimentTier.fromKey(spot.sentimentTier)
        val city = normalizeClinkCity(spot.city)
        val caption = buildString {
            val rankPrefix = if (rankPosition != null) "#$rankPosition · " else ""
            appendLine("${rankPrefix}${spot.restaurantName} ($city)")
            appendLine("How it felt: ${tier.label} · No stars, just honest food thoughts")
            if (spot.signatureDishes.isNotEmpty()) {
                appendLine("Ordered: ${spot.signatureDishes.joinToString(", ")}")
            }
            if (spot.unfilteredNote.isNotBlank()) {
                appendLine("\"${spot.unfilteredNote}\"")
            }
            if (spot.estimatedCostForTwo > 0.0) {
                appendLine("Est. for two: ${FinancialEngine.formatCurrency(spot.estimatedCostForTwo, currency)}")
            }
            append("Unfiltered Food Thoughts · Zero Paid Promotions")
        }

        val isStory = target == TasteShareTarget.INSTAGRAM_STORIES
        val bitmap = renderSpotCardBitmap(spot, rankPosition, currency, isStory)
        shareBitmapWithTarget(
            context = context,
            bitmap = bitmap,
            fileName = "clink_spot_${spot.id.ifBlank { "card" }}_${if (isStory) "story" else "post"}.png",
            chooserTitle = "Share Unfiltered Take",
            caption = caption,
            target = target
        )
    }

    fun shareListCard(
        context: Context,
        list: CuratedFoodList,
        spots: List<FoodSpotRank>,
        currency: String,
        target: TasteShareTarget = TasteShareTarget.SYSTEM
    ) {
        val caption = buildString {
            appendLine("${list.title}${if (list.city.isNotBlank()) " · ${normalizeClinkCity(list.city)}" else ""}")
            if (list.description.isNotBlank()) appendLine(list.description)
            spots.take(8).forEachIndexed { idx, s ->
                val tier = TasteSentimentTier.fromKey(s.sentimentTier).label
                val dishTxt = s.signatureDishes.firstOrNull()?.let { " — Order: $it" }.orEmpty()
                appendLine("#${idx + 1} ${s.restaurantName} ($tier)$dishTxt")
            }
            append("Curated on Taste Club · No stars, no paid placements")
        }

        val isStory = target == TasteShareTarget.INSTAGRAM_STORIES
        val bitmap = renderListCardBitmap(list, spots, currency, isStory)
        shareBitmapWithTarget(
            context = context,
            bitmap = bitmap,
            fileName = "clink_list_${list.id.ifBlank { "card" }}_${if (isStory) "story" else "post"}.png",
            chooserTitle = "Share Restaurant List",
            caption = caption,
            target = target
        )
    }

    fun sharePersonalityCard(
        context: Context,
        authorName: String,
        personality: TastePersonalityProfile,
        followedDishes: Set<String>,
        target: TasteShareTarget = TasteShareTarget.SYSTEM
    ) {
        val caption = buildString {
            appendLine("${authorName.ifBlank { "My" }} Food Personality: ${personality.archetypeTitle}")
            appendLine(personality.archetypeSummary)
            appendLine("${personality.totalBeen} ranked spots · ${personality.totalDishesLogged} dishes logged")
            if (followedDishes.isNotEmpty()) {
                appendLine("Following dishes: ${followedDishes.joinToString(", ")}")
            }
            append("Built from what I actually eat · Zero stars, zero paid promotions")
        }

        val isStory = target == TasteShareTarget.INSTAGRAM_STORIES
        val bitmap = renderPersonalityCardBitmap(authorName, personality, followedDishes, isStory)
        shareBitmapWithTarget(
            context = context,
            bitmap = bitmap,
            fileName = "clink_personality_${if (isStory) "story" else "post"}.png",
            chooserTitle = "Share Food Personality",
            caption = caption,
            target = target
        )
    }

    private fun shareBitmapWithTarget(
        context: Context,
        bitmap: Bitmap,
        fileName: String,
        chooserTitle: String,
        caption: String,
        target: TasteShareTarget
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

            when (target) {
                TasteShareTarget.INSTAGRAM_STORIES -> {
                    if (tryLaunchInstagramStory(context, uri)) return
                    launchGenericImageShare(context, uri, chooserTitle, caption)
                }

                TasteShareTarget.WHATSAPP -> {
                    if (tryLaunchWhatsApp(context, uri, caption)) return
                    launchGenericImageShare(context, uri, chooserTitle, caption)
                }

                TasteShareTarget.SYSTEM -> {
                    launchGenericImageShare(context, uri, chooserTitle, caption)
                }
            }
        } catch (_: Exception) {
            if (!bitmap.isRecycled) bitmap.recycle()
            shareTextExport(context, chooserTitle, caption)
        }
    }

    private fun tryLaunchInstagramStory(context: Context, imageUri: Uri): Boolean {
        val storyIntent = Intent("com.instagram.share.ADD_TO_STORY").apply {
            setDataAndType(imageUri, "image/png")
            setPackage("com.instagram.android")
            putExtra("top_background_color", "#1D132A")
            putExtra("bottom_background_color", "#140D1E")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return if (canResolve(context, storyIntent)) {
            context.grantUriPermission(
                "com.instagram.android",
                imageUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
            context.startActivity(storyIntent)
            true
        } else {
            false
        }
    }

    private fun tryLaunchWhatsApp(context: Context, imageUri: Uri, caption: String): Boolean {
        val packages = listOf("com.whatsapp", "com.whatsapp.w4b")
        for (pkg in packages) {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                setPackage(pkg)
                putExtra(Intent.EXTRA_STREAM, imageUri)
                putExtra(Intent.EXTRA_TEXT, caption)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (canResolve(context, intent)) {
                context.grantUriPermission(pkg, imageUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                context.startActivity(intent)
                return true
            }
        }
        return false
    }

    private fun launchGenericImageShare(
        context: Context,
        uri: Uri,
        chooserTitle: String,
        caption: String
    ) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    private fun canResolve(context: Context, intent: Intent): Boolean {
        return context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY) != null
    }

    private fun renderSpotCardBitmap(
        spot: FoodSpotRank,
        rankPosition: Int?,
        currency: String,
        storyAspect: Boolean
    ): Bitmap {
        val w = 1080
        val h = if (storyAspect) 1920 else 1350
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        drawCardBackground(canvas, w, h)

        val topOffset = if (storyAspect) 210f else 96f
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#D8F552") }
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#3B2654") }

        // Top badge
        canvas.drawRoundRect(RectF(80f, topOffset, 600f, topOffset + 70f), 36f, 36f, pillPaint)
        val badgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E3C8FF")
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("UNFILTERED FOOD THOUGHTS", 114f, topOffset + 46f, badgeTextPaint)

        // Pure Rank + Feeling badge (NO stars, NO numeric score!)
        val tier = TasteSentimentTier.fromKey(spot.sentimentTier)
        val rankBadgeCenterY = topOffset + 58f
        canvas.drawCircle(920f, rankBadgeCenterY, 84f, accentPaint)
        val rankPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1D132A")
            textSize = if (rankPosition != null) 54f else 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            if (rankPosition != null) "#$rankPosition" else tier.emojiLabel.uppercase(),
            920f,
            rankBadgeCenterY + 10f,
            rankPaint
        )
        val subRankPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3B2654")
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(tier.emojiLabel.uppercase(), 920f, rankBadgeCenterY + 46f, subRankPaint)

        var cursorY = topOffset + 150f

        val photoBmp = TastePhotoHelper.decodeBase64Bitmap(spot.photoBase64)
        if (photoBmp != null && !photoBmp.isRecycled) {
            val photoH = if (storyAspect) 460f else 340f
            val photoRect = RectF(80f, cursorY, 1000f, cursorY + photoH)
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
            cursorY += photoH + 36f
        } else {
            cursorY += 40f
        }

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FAF6F0")
            textSize = if (photoBmp != null) 58f else 74f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        cursorY = drawWrappedText(canvas, spot.restaurantName, 80f, cursorY, 800, titlePaint) + 18f

        val metaText = buildString {
            append(spot.cuisine)
            if (spot.neighborhood.isNotBlank()) append(" · ${spot.neighborhood}")
            append(" · ${normalizeClinkCity(spot.city)}")
            if (spot.estimatedCostForTwo > 0.0) {
                append(" · ${FinancialEngine.formatCurrency(spot.estimatedCostForTwo, currency)} for 2")
            }
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D6C7E8")
            textSize = 32f
        }
        cursorY = drawWrappedText(canvas, metaText, 80f, cursorY, 920, metaPaint) + 38f

        val footerLimit = h - 220f
        if (spot.signatureDishes.isNotEmpty() && cursorY < footerLimit - 140f) {
            val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#D8F552")
                textSize = 26f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("WHAT TO ORDER", 80f, cursorY, sectionPaint)
            cursorY += 24f

            val dishPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FAF6F0")
                textSize = 36f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            spot.signatureDishes.take(if (photoBmp != null && !storyAspect) 2 else 4).forEach { dish ->
                cursorY = drawWrappedText(canvas, "• $dish", 88f, cursorY, 900, dishPaint) + 10f
            }
            cursorY += 26f
        }

        if (spot.unfilteredNote.isNotBlank() && cursorY < footerLimit - 80f) {
            val quoteCardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#2A1B3D") }
            val quoteBottom = (cursorY + 230f).coerceAtMost(footerLimit)
            val quoteRect = RectF(80f, cursorY, 1000f, quoteBottom)
            canvas.drawRoundRect(quoteRect, 30f, 30f, quoteCardPaint)
            val quotePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#F4ECE1")
                textSize = 33f
                typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
            }
            drawWrappedText(canvas, "\"${spot.unfilteredNote.take(180)}\"", 114f, cursorY + 34f, 840, quotePaint)
        }

        drawCardFooter(canvas, w, h)
        return bmp
    }

    private fun renderListCardBitmap(
        list: CuratedFoodList,
        spots: List<FoodSpotRank>,
        currency: String,
        storyAspect: Boolean
    ): Bitmap {
        val w = 1080
        val h = if (storyAspect) 1920 else 1350
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        drawCardBackground(canvas, w, h)

        val topOffset = if (storyAspect) 200f else 96f
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#D8F552") }
        canvas.drawRoundRect(RectF(80f, topOffset, 560f, topOffset + 70f), 36f, 36f, pillPaint)
        val badgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1D132A")
            textSize = 27f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("TRUSTED FOOD LIST", 116f, topOffset + 46f, badgeTextPaint)

        var cursorY = topOffset + 125f
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FAF6F0")
            textSize = 68f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        cursorY = drawWrappedText(canvas, list.title, 80f, cursorY, 920, titlePaint) + 16f

        val subtitle = listOfNotNull(
            list.city.takeIf { it.isNotBlank() }?.let { normalizeClinkCity(it) },
            "${spots.size} unfiltered ${if (spots.size == 1) "spot" else "spots"}"
        ).joinToString(" · ")
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D6C7E8")
            textSize = 34f
        }
        cursorY = drawWrappedText(canvas, subtitle, 80f, cursorY, 920, metaPaint) + 42f

        val rowBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#2A1B3D") }
        val numPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D8F552")
            textSize = 42f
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

        val maxRows = if (storyAspect) 8 else 6
        val limitY = h - 220f
        spots.take(maxRows).forEachIndexed { idx, spot ->
            if (cursorY > limitY) return@forEachIndexed
            val rowTop = cursorY
            val rowBottom = cursorY + 126f
            canvas.drawRoundRect(RectF(80f, rowTop, 1000f, rowBottom), 28f, 28f, rowBg)
            canvas.drawText("#${idx + 1}", 112f, rowTop + 76f, numPaint)
            val tierLabel = TasteSentimentTier.fromKey(spot.sentimentTier).emojiLabel
            val titleLine = "${spot.restaurantName} · $tierLabel"
            canvas.drawText(titleLine.take(36), 206f, rowTop + 54f, namePaint)
            val detailLine = spot.signatureDishes.firstOrNull()?.let { "Order: $it" }
                ?: "${spot.cuisine}${if (spot.estimatedCostForTwo > 0) " · ${FinancialEngine.formatCurrency(spot.estimatedCostForTwo, currency)}" else ""}"
            canvas.drawText(detailLine.take(48), 206f, rowTop + 98f, dishPaint)
            cursorY = rowBottom + 18f
        }

        drawCardFooter(canvas, w, h)
        return bmp
    }

    private fun renderPersonalityCardBitmap(
        authorName: String,
        personality: TastePersonalityProfile,
        followedDishes: Set<String>,
        storyAspect: Boolean
    ): Bitmap {
        val w = 1080
        val h = if (storyAspect) 1920 else 1350
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        drawCardBackground(canvas, w, h)

        val topOffset = if (storyAspect) 220f else 100f
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#D8F552") }
        canvas.drawRoundRect(RectF(80f, topOffset, 600f, topOffset + 70f), 36f, 36f, pillPaint)
        val badgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1D132A")
            textSize = 27f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("MY FOOD PERSONALITY", 116f, topOffset + 46f, badgeTextPaint)

        var cursorY = topOffset + 130f
        val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D6C7E8")
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(authorName.ifBlank { "Explorer" }.uppercase(), 80f, cursorY, namePaint)
        cursorY += 36f

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FAF6F0")
            textSize = 72f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        cursorY = drawWrappedText(canvas, personality.archetypeTitle, 80f, cursorY, 920, titlePaint) + 22f

        val summaryPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E6DCF2")
            textSize = 34f
        }
        cursorY = drawWrappedText(canvas, personality.archetypeSummary, 80f, cursorY, 920, summaryPaint) + 46f

        // 3 stat boxes
        val statBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#2A1B3D") }
        val statValPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D8F552")
            textSize = 48f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val statLblPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D6C7E8")
            textSize = 26f
            textAlign = Paint.Align.CENTER
        }
        val stats = listOf(
            "${personality.totalBeen}" to "SPOTS RANKED",
            "${personality.totalDishesLogged}" to "DISHES LOGGED",
            "${personality.citiesExplored.size}" to "CITIES"
        )
        val boxW = 286f
        stats.forEachIndexed { idx, (v, l) ->
            val left = 80f + idx * (boxW + 31f)
            canvas.drawRoundRect(RectF(left, cursorY, left + boxW, cursorY + 148f), 28f, 28f, statBg)
            canvas.drawText(v, left + boxW / 2f, cursorY + 72f, statValPaint)
            canvas.drawText(l, left + boxW / 2f, cursorY + 116f, statLblPaint)
        }
        cursorY += 196f

        if (followedDishes.isNotEmpty()) {
            val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#D8F552")
                textSize = 26f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("DISHES I FOLLOW", 80f, cursorY, sectionPaint)
            cursorY += 24f
            val dishLinePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FAF6F0")
                textSize = 36f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            cursorY = drawWrappedText(
                canvas,
                followedDishes.joinToString("  ·  "),
                80f,
                cursorY,
                920,
                dishLinePaint
            ) + 36f
        }

        if (personality.topCuisines.isNotEmpty() && cursorY < h - 240f) {
            val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#D8F552")
                textSize = 26f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("BUILT FROM WHAT I ACTUALLY EAT", 80f, cursorY, sectionPaint)
            cursorY += 26f
            val itemPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FAF6F0")
                textSize = 34f
            }
            personality.topCuisines.take(3).forEachIndexed { idx, stat ->
                cursorY = drawWrappedText(
                    canvas,
                    "#${idx + 1} ${stat.cuisine} (${stat.count} ${if (stat.count == 1) "spot" else "spots"})",
                    80f,
                    cursorY,
                    920,
                    itemPaint
                ) + 12f
            }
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
        canvas.drawLine(80f, h - 140f, w - 80f, h - 140f, divider)
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#C7B5DE")
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("NO STARS · NO PAID PROMOTIONS · BANGALORE & HYDERABAD", 80f, h - 82f, footerPaint)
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
