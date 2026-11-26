package com.eujc.cantiques.core.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.eujc.cantiques.BuildConfig
import com.eujc.cantiques.R
import com.eujc.cantiques.core.design.ThemeTokens
import com.eujc.cantiques.core.model.Hymn
import com.eujc.cantiques.core.model.HymnVersion
import com.eujc.cantiques.core.model.asCleanString
import com.eujc.cantiques.core.text.canonicalLanguageLabel
import com.eujc.cantiques.core.text.getShareFilename
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object ShareCardRenderer {

    fun autoFormatFor(version: HymnVersion): String {
        val blocks = version.content
        val chars = blocks.sumOf { blk -> blk.lines.sumOf { it.length } }
        return when {
            chars < 240 && blocks.size <= 3 -> "1:1"
            chars < 420 && blocks.size <= 4 -> "4:5"
            chars < 600 && blocks.size <= 5 -> "3:4"
            chars < 800 && blocks.size <= 6 -> "2:3"
            chars < 1100 && blocks.size <= 8 -> "9:16"
            chars < 1400 && blocks.size <= 10 -> "9:17"
            chars < 1800 && blocks.size <= 12 -> "9:18"
            else -> "9:19"
        }
    }

    private fun loadAssetBitmap(context: Context, candidates: List<String>): Bitmap? {
        for (path in candidates) {
            val bmp = runCatching {
                context.assets.open(path).use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
            if (bmp != null) return bmp
        }
        return null
    }

    private data class CardTypefaces(
        val displayBold: Typeface,
        val displayItalic: Typeface,
        val bodyRegular: Typeface,
        val bodyBold: Typeface,
        val bodyItalic: Typeface,
    )

    private fun loadResFont(context: Context, resId: Int, fallback: Typeface): Typeface {
        return runCatching { ResourcesCompat.getFont(context, resId) }.getOrNull() ?: fallback
    }

    private fun resolveTypefaces(context: Context, fontPref: String): CardTypefaces {
        val loraBold = loadResFont(context, R.font.lora_bold, Typeface.create(Typeface.SERIF, Typeface.BOLD))
        val loraItalic = loadResFont(context, R.font.lora_italic, Typeface.create(Typeface.SERIF, Typeface.ITALIC))
        return when (fontPref) {
            "lora" -> CardTypefaces(
                displayBold = loraBold,
                displayItalic = loraItalic,
                bodyRegular = loadResFont(context, R.font.lora_regular, Typeface.SERIF),
                bodyBold = loraBold,
                bodyItalic = loraItalic,
            )
            "atkinson" -> CardTypefaces(
                displayBold = loraBold,
                displayItalic = loraItalic,
                bodyRegular = loadResFont(context, R.font.atkinson_hyperlegible_regular, Typeface.SANS_SERIF),
                bodyBold = loadResFont(context, R.font.atkinson_hyperlegible_bold, Typeface.DEFAULT_BOLD),
                bodyItalic = loadResFont(context, R.font.atkinson_hyperlegible_italic, Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)),
            )
            "system" -> CardTypefaces(
                displayBold = loraBold,
                displayItalic = loraItalic,
                bodyRegular = Typeface.DEFAULT,
                bodyBold = Typeface.DEFAULT_BOLD,
                bodyItalic = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC),
            )
            else -> CardTypefaces(
                displayBold = loraBold,
                displayItalic = loraItalic,
                bodyRegular = loadResFont(context, R.font.open_sans_regular, Typeface.SANS_SERIF),
                bodyBold = loadResFont(context, R.font.open_sans_bold, Typeface.DEFAULT_BOLD),
                bodyItalic = loadResFont(context, R.font.open_sans_italic, Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)),
            )
        }
    }

    private sealed interface LayoutItem {
        data class SourceNumber(val text: String, val y: Float, val size: Float) : LayoutItem
        data class Title(val layout: StaticLayout, val y: Float) : LayoutItem
        data class Language(val text: String, val y: Float, val size: Float) : LayoutItem
        data class Divider(val y: Float) : LayoutItem
        data class Refrain(
            val labelLayout: StaticLayout,
            val bodyLayout: StaticLayout,
            val y: Float,
            val height: Float,
            val paddingY: Float,
        ) : LayoutItem
        data class Comment(val layout: StaticLayout, val y: Float) : LayoutItem
        data class Verse(
            val number: String?,
            val layout: StaticLayout,
            val y: Float,
            val size: Float,
            val numberGutter: Float,
        ) : LayoutItem
    }

    private data class PreparedCardLayout(
        val width: Int,
        val scale: Float,
        val marginX: Float,
        val headerHeight: Float,
        val footerHeight: Float,
        val items: List<LayoutItem>,
        val requiredHeight: Int,
    )

    private fun makeStaticLayout(
        text: CharSequence,
        paint: TextPaint,
        width: Int,
        align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL,
        lineMult: Float = 1.45f,
    ): StaticLayout {
        val safeW = max(24, width)
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, safeW)
            .setAlignment(align)
            .setLineSpacing(0f, lineMult)
            .setIncludePad(false)
            .build()
    }

    private fun prepareLayout(
        hymn: Hymn,
        version: HymnVersion,
        width: Int,
        scale: Float,
        typefaces: CardTypefaces,
    ): PreparedCardLayout {
        val marginX = width * 0.08f
        val contentWidth = (width - marginX * 2f).roundToInt()
        val headerHeight = 168f * scale
        val footerHeight = 112f * scale
        val titleSize = max(24f, 38f * scale)
        val numberSize = max(15f, 19f * scale)
        val languageSize = max(14f, 17f * scale)
        val bodySize = max(16f, 22f * scale)
        val smallSize = max(13f, 16f * scale)
        val refrainLabelSize = max(13f, 15f * scale)
        val gap = 24f * scale

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = typefaces.displayBold
            textSize = titleSize
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = typefaces.bodyRegular
            textSize = bodySize
        }
        val refrainBodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = typefaces.bodyBold
            textSize = bodySize
        }
        val refrainLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = typefaces.displayBold
            textSize = refrainLabelSize
        }
        val commentPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = typefaces.bodyItalic
            textSize = smallSize
        }

        var y = headerHeight + 42f * scale
        val items = mutableListOf<LayoutItem>()

        val sourceNumber = version.source?.number.asCleanString()
        if (!sourceNumber.isNullOrEmpty()) {
            items.add(LayoutItem.SourceNumber("N° $sourceNumber", y, numberSize))
            y += numberSize * 1.8f
        }

        val title = (version.title ?: hymn.title).trim()
        val titleLayout = makeStaticLayout(title, titlePaint, contentWidth, Layout.Alignment.ALIGN_CENTER, 1.24f)
        items.add(LayoutItem.Title(titleLayout, y))
        y += titleLayout.height + 14f * scale

        val langLabel = canonicalLanguageLabel(version.language.code, version.language.label)
        if (langLabel.isNotBlank()) {
            items.add(LayoutItem.Language(langLabel, y, languageSize))
            y += languageSize * 2.0f
        }

        items.add(LayoutItem.Divider(y))
        y += 32f * scale

        var verseCounter = 0
        for (block in version.content) {
            val cleanLines = block.lines.map { it.trim() }.filter { it.isNotEmpty() }
            if (cleanLines.isEmpty()) continue
            val joined = cleanLines.joinToString("\n")

            when (block.type) {
                "refrain" -> {
                    val innerWidth = max(24, contentWidth - (32f * scale).roundToInt())
                    val labelLayout = makeStaticLayout("REFRAIN", refrainLabelPaint, innerWidth, Layout.Alignment.ALIGN_NORMAL, 1.2f)
                    val bodyLayout = makeStaticLayout(joined, refrainBodyPaint, innerWidth, Layout.Alignment.ALIGN_NORMAL, 1.45f)
                    val paddingY = 16f * scale
                    val blockHeight = paddingY * 2f + labelLayout.height + 10f * scale + bodyLayout.height
                    items.add(LayoutItem.Refrain(labelLayout, bodyLayout, y, blockHeight, paddingY))
                    y += blockHeight + gap
                }
                "comment" -> {
                    val layout = makeStaticLayout(joined, commentPaint, contentWidth, Layout.Alignment.ALIGN_NORMAL, 1.45f)
                    items.add(LayoutItem.Comment(layout, y))
                    y += layout.height + 18f * scale
                }
                else -> {
                    verseCounter++
                    val explicitNum = if (block.type == "verse") {
                        block.number.asCleanString() ?: verseCounter.toString()
                    } else null
                    val gutter = if (explicitNum != null) 46f * scale else 0f
                    val layout = makeStaticLayout(joined, bodyPaint, max(24, (contentWidth - gutter).roundToInt()), Layout.Alignment.ALIGN_NORMAL, 1.45f)
                    items.add(LayoutItem.Verse(explicitNum, layout, y, bodySize, gutter))
                    y += layout.height + 22f * scale
                }
            }
        }

        return PreparedCardLayout(
            width = width,
            scale = scale,
            marginX = marginX,
            headerHeight = headerHeight,
            footerHeight = footerHeight,
            items = items,
            requiredHeight = (y + 32f * scale + footerHeight).roundToInt(),
        )
    }

    suspend fun renderBitmap(
        context: Context,
        hymn: Hymn,
        version: HymnVersion,
        formatId: String,
        themeId: String,
        fontPref: String,
    ): Bitmap = withContext(Dispatchers.Default) {
        val format = ThemeTokens.shareFormats.firstOrNull { it.id == formatId } ?: ThemeTokens.shareFormats.first()
        val palette = ThemeTokens.shareThemes[themeId] ?: ThemeTokens.shareThemes.values.first()
        val formatKey = format.id.replace(':', 'x')
        val typefaces = resolveTypefaces(context, fontPref)

        var scale = 1f
        var layout = prepareLayout(hymn, version, format.width, scale, typefaces)
        while (layout.requiredHeight > format.height && scale > 0.68f) {
            scale = max(0.68f, scale - 0.04f)
            layout = prepareLayout(hymn, version, format.width, scale, typefaces)
        }
        val maxScale = 1.9f
        while (layout.requiredHeight < format.height * 0.9f && scale < maxScale) {
            val next = min(maxScale, scale + 0.06f)
            val trial = prepareLayout(hymn, version, format.width, next, typefaces)
            if (trial.requiredHeight > format.height) break
            scale = next
            layout = trial
        }

        val width = format.width
        val height = max(format.height, layout.requiredHeight)

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.background.toInt() }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val bgImage = loadAssetBitmap(
            context,
            listOf(
                "share/themes/theme-${palette.assetSlug}-$formatKey.jpg",
                "share/themes/theme-${palette.assetSlug}-$formatKey.png",
                "share/themes/theme-${palette.id}-$formatKey.jpg",
            ),
        )
        val logoImage = loadAssetBitmap(
            context,
            listOf(
                "share/logo/logo-cantiques-eujc-${palette.assetSlug}.png",
                "share/logo/logo-share-${palette.logoVariant}.png",
            ),
        )

        if (bgImage != null) {
            val imgAspect = bgImage.width.toFloat() / bgImage.height.toFloat()
            val canvasAspect = width.toFloat() / height.toFloat()
            val srcRect = if (imgAspect > canvasAspect) {
                val sw = (bgImage.height * canvasAspect).roundToInt()
                val sx = (bgImage.width - sw) / 2
                Rect(sx, 0, sx + sw, bgImage.height)
            } else {
                val sh = (bgImage.width / canvasAspect).roundToInt()
                val sy = (bgImage.height - sh) / 2
                Rect(0, sy, bgImage.width, sy + sh)
            }
            canvas.drawBitmap(bgImage, srcRect, Rect(0, 0, width, height), Paint(Paint.FILTER_BITMAP_FLAG))
            bgImage.recycle()

            val overlayPaint = Paint().apply { color = palette.overlay.toInt() }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), overlayPaint)

            val scrimPaint = Paint().apply {
                shader = LinearGradient(
                    0f,
                    height * 0.55f,
                    0f,
                    height.toFloat(),
                    intArrayOf(0x00000000, palette.background.toInt()),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP,
                )
                alpha = 108
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), scrimPaint)
        } else {
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2f
                color = palette.accent.toInt()
                alpha = 52
            }
            canvas.drawRect(32f, 32f, width - 32f, height - 32f, borderPaint)
        }

        val centerX = width / 2f
        val logoSize = (68f * scale)
        if (logoImage != null) {
            val ratio = min(logoSize / logoImage.width.toFloat(), logoSize / logoImage.height.toFloat())
            val drawW = logoImage.width * ratio
            val drawH = logoImage.height * ratio
            val dst = RectF(
                centerX - drawW / 2f,
                44f * scale + (logoSize - drawH) / 2f,
                centerX + drawW / 2f,
                44f * scale + (logoSize - drawH) / 2f + drawH,
            )
            canvas.drawBitmap(logoImage, null, dst, Paint(Paint.FILTER_BITMAP_FLAG))
            logoImage.recycle()
        }

        val headerTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = typefaces.displayBold
            textSize = 23f * scale
            color = palette.title.toInt()
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Cantiques EUJC", centerX, 140f * scale, headerTitlePaint)

        val headerTagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = typefaces.displayItalic
            textSize = 14f * scale
            color = palette.muted.toInt()
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Le recueil dans votre poche", centerX, 166f * scale, headerTagPaint)

        val accentTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = typefaces.displayBold
            color = palette.accent.toInt()
        }
        val mutedCenterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = typefaces.bodyBold
            color = palette.muted.toInt()
            textAlign = Paint.Align.CENTER
        }

        for (item in layout.items) {
            when (item) {
                is LayoutItem.SourceNumber -> {
                    accentTextPaint.textAlign = Paint.Align.CENTER
                    accentTextPaint.textSize = item.size
                    canvas.drawText(item.text, centerX, item.y + item.size, accentTextPaint)
                }
                is LayoutItem.Title -> {
                    item.layout.paint.color = palette.title.toInt()
                    canvas.save()
                    canvas.translate(layout.marginX, item.y)
                    item.layout.draw(canvas)
                    canvas.restore()
                }
                is LayoutItem.Language -> {
                    mutedCenterPaint.textSize = item.size
                    canvas.drawText(item.text, centerX, item.y + item.size, mutedCenterPaint)
                }
                is LayoutItem.Divider -> {
                    val half = 44f * scale
                    val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = palette.accentLight.toInt()
                        strokeWidth = 2.5f
                    }
                    canvas.drawLine(centerX - half, item.y, centerX + half, item.y, divPaint)
                }
                is LayoutItem.Refrain -> {
                    val padX = 16f * scale
                    val box = RectF(
                        layout.marginX - padX,
                        item.y,
                        width - (layout.marginX - padX),
                        item.y + item.height,
                    )
                    val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.refrain.toInt() }
                    canvas.drawRoundRect(box, 18f, 18f, boxPaint)

                    item.labelLayout.paint.color = palette.accent.toInt()
                    canvas.save()
                    canvas.translate(layout.marginX, item.y + item.paddingY)
                    item.labelLayout.draw(canvas)
                    canvas.restore()

                    item.bodyLayout.paint.color = palette.text.toInt()
                    canvas.save()
                    canvas.translate(layout.marginX, item.y + item.paddingY + item.labelLayout.height + 10f * scale)
                    item.bodyLayout.draw(canvas)
                    canvas.restore()
                }
                is LayoutItem.Comment -> {
                    item.layout.paint.color = palette.comment.toInt()
                    canvas.save()
                    canvas.translate(layout.marginX, item.y)
                    item.layout.draw(canvas)
                    canvas.restore()
                }
                is LayoutItem.Verse -> {
                    if (item.number != null) {
                        accentTextPaint.textAlign = Paint.Align.LEFT
                        accentTextPaint.textSize = item.size * 0.94f
                        canvas.drawText("${item.number}.", layout.marginX, item.y + item.size * 0.9f, accentTextPaint)
                    }
                    item.layout.paint.color = palette.text.toInt()
                    canvas.save()
                    canvas.translate(layout.marginX + item.numberGutter, item.y)
                    item.layout.draw(canvas)
                    canvas.restore()
                }
            }
        }

        val footerLineY = height - layout.footerHeight + 24f * scale
        val footLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accent.toInt()
            alpha = 72
            strokeWidth = 1.5f
        }
        canvas.drawLine(layout.marginX, footerLineY, width - layout.marginX, footerLineY, footLinePaint)

        val footY = footerLineY + 42f * scale
        val footLeftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = typefaces.displayBold
            textSize = 15f * scale
            color = palette.title.toInt()
            textAlign = Paint.Align.LEFT
        }
        canvas.drawText("Cantiques EUJC", layout.marginX, footY, footLeftPaint)

        val host = Uri.parse(BuildConfig.PWA_BASE_URL).host ?: "cantiques-eujc.lnk-studio.com"
        val footRightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = typefaces.bodyBold
            textSize = 13f * scale
            color = palette.accent.toInt()
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(host, width - layout.marginX, footY, footRightPaint)

        bitmap
    }

    suspend fun saveBitmapToShareUri(
        context: Context,
        bitmap: Bitmap,
        hymn: Hymn,
        version: HymnVersion,
        formatId: String,
        themeId: String,
    ): Uri = withContext(Dispatchers.IO) {
        val shareDir = File(context.cacheDir, "share").apply { mkdirs() }
        shareDir.listFiles()?.forEach { it.delete() }
        val file = File(shareDir, getShareFilename(hymn, version, formatId, themeId))
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }
}
