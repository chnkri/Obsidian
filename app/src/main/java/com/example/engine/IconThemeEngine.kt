package com.example.engine

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import androidx.core.graphics.createBitmap
import com.example.model.DarkIconTheme
import com.example.model.IconShape
import com.example.model.IconStyleConfig
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

class IconThemeEngine(private val context: Context) {

    private val packageManager: PackageManager = context.packageManager

    private val maxCacheKb = (Runtime.getRuntime().maxMemory() / 1024L / 8L).toInt().coerceIn(8 * 1024, 32 * 1024)
    private val bitmapCache = object : LruCache<String, Bitmap>(maxCacheKb) {
        override fun sizeOf(key: String, value: Bitmap): Int =
            (value.byteCount / 1024).coerceAtLeast(1)
    }

    private val iconCacheDir: File by lazy {
        File(context.filesDir, "themed_icons").apply { if (!exists()) mkdirs() }
    }

    fun clearMemoryCache() {
        bitmapCache.evictAll()
    }

    fun getThemedIcon(
        packageName: String,
        config: IconStyleConfig,
        sizePx: Int = 192,
        keepOriginal: Boolean = false,
    ): Bitmap {
        val key = config.cacheKey(packageName, sizePx, keepOriginal)
        bitmapCache.get(key)?.let { if (!it.isRecycled) return it }

        val drawable = loadAppIconDrawable(packageName)
        val bitmap = if (keepOriginal) {
            renderOriginalIcon(drawable, config.shape, sizePx)
        } else {
            renderDarkIcon(drawable, config, sizePx)
        }
        bitmapCache.put(key, bitmap)
        return bitmap
    }

    fun getOriginalIcon(
        packageName: String,
        shape: IconShape,
        sizePx: Int = 192,
    ): Bitmap {
        val key = "orig|$packageName|${shape.id}|$sizePx"
        bitmapCache.get(key)?.let { if (!it.isRecycled) return it }

        val drawable = loadAppIconDrawable(packageName)
        val bitmap = renderOriginalIcon(drawable, shape, sizePx)
        bitmapCache.put(key, bitmap)
        return bitmap
    }

    fun getFolderIcon(
        packageNames: List<String>,
        config: IconStyleConfig,
        sizePx: Int = 192,
    ): Bitmap {
        val joined = packageNames.take(6).joinToString(",")
        val key = "folder|$joined|${config.theme.id}|${config.shape.id}|${config.showRim}|" +
            "${(config.monochromeStrength * 100).toInt()}|${(config.iconScale * 100).toInt()}|" +
            "${(config.glowIntensity * 100).toInt()}|$sizePx"
        bitmapCache.get(key)?.let { if (!it.isRecycled) return it }

        val bitmap = createBitmap(sizePx, sizePx)
        val canvas = Canvas(bitmap)
        val theme = config.theme
        val inset = sizePx * 0.035f
        val tileRect = RectF(inset, inset, sizePx - inset, sizePx - inset)
        val shapePath = buildShapePath(tileRect, config.shape)

        val save = canvas.save()
        canvas.clipPath(shapePath)
        drawTileBackground(canvas, tileRect, config, sizePx)

        // Draw mini 3x2 grid of monochrome glyphs inside the frosted folder tile
        val miniApps = packageNames.take(6)
        val cols = 3
        val rows = 2
        val innerPad = sizePx * 0.17f
        val gap = sizePx * 0.055f
        val cellW = (sizePx - innerPad * 2f - gap * (cols - 1)) / cols
        val cellH = (sizePx - innerPad * 2f - gap * (rows - 1)) / rows
        val miniSize = minOf(cellW, cellH).toInt().coerceAtLeast(16)
        val totalGridH = rows * miniSize + (rows - 1) * gap
        val startY = (sizePx - totalGridH) / 2f
        val totalGridW = cols * miniSize + (cols - 1) * gap
        val startX = (sizePx - totalGridW) / 2f

        val miniConfig = config.copy(showRim = true, glowIntensity = config.glowIntensity * 0.5f)
        miniApps.forEachIndexed { index, pkg ->
            val col = index % cols
            val row = index / cols
            val left = startX + col * (miniSize + gap)
            val top = startY + row * (miniSize + gap)
            val miniBmp = getThemedIcon(pkg, miniConfig, sizePx = (miniSize * 1.6f).toInt().coerceAtLeast(32))
            canvas.drawBitmap(miniBmp, null, RectF(left, top, left + miniSize, top + miniSize), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        }

        drawTileSurfaceSheen(canvas, tileRect, theme, config.shape, sizePx)
        canvas.restoreToCount(save)

        if (config.showRim) {
            drawTileRim(canvas, tileRect, config, sizePx)
        }

        bitmapCache.put(key, bitmap)
        return bitmap
    }

    fun persistThemedIconToCache(
        packageName: String,
        config: IconStyleConfig,
        sizePx: Int = 256,
    ): File? {
        return try {
            val bitmap = getThemedIcon(packageName, config, sizePx = sizePx, keepOriginal = false)
            val file = File(iconCacheDir, "${safeFileName(packageName)}_${config.theme.id}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            file
        } catch (_: Exception) {
            null
        }
    }

    fun loadAppIconDrawable(packageName: String): Drawable? {
        return try {
            packageManager.getApplicationIcon(packageName)
        } catch (_: PackageManager.NameNotFoundException) {
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun renderOriginalIcon(
        drawable: Drawable?,
        shape: IconShape,
        sizePx: Int,
    ): Bitmap {
        val bitmap = createBitmap(sizePx, sizePx)
        val canvas = Canvas(bitmap)
        val rect = RectF(sizePx * 0.03f, sizePx * 0.03f, sizePx * 0.97f, sizePx * 0.97f)
        val clipPath = buildShapePath(rect, shape)

        val save = canvas.save()
        canvas.clipPath(clipPath)
        canvas.drawColor(Color.parseColor("#1A1D24"))
        if (drawable != null) {
            val copy = drawable.constantState?.newDrawable(context.resources)?.mutate() ?: drawable.mutate()
            copy.setBounds(0, 0, sizePx, sizePx)
            copy.draw(canvas)
        }
        canvas.restoreToCount(save)
        return bitmap
    }

    fun renderDarkIcon(
        drawable: Drawable?,
        config: IconStyleConfig,
        sizePx: Int,
    ): Bitmap {
        val bitmap = createBitmap(sizePx, sizePx)
        val canvas = Canvas(bitmap)
        val theme = config.theme
        val inset = sizePx * 0.035f
        val tileRect = RectF(inset, inset, sizePx - inset, sizePx - inset)
        val shapePath = buildShapePath(tileRect, config.shape)

        val save = canvas.save()
        canvas.clipPath(shapePath)

        // 1–3. Base glass/OLED gradient fill + optional weave + internal ambient glow
        drawTileBackground(canvas, tileRect, config, sizePx)

        // 4. Foreground glyph rendering
        if (drawable != null) {
            drawStyledGlyph(canvas, drawable, config, sizePx)
        } else {
            drawFallbackMark(canvas, theme, sizePx)
        }

        // 5. Specular meniscus top reflection & subtle bottom glass bounce
        drawTileSurfaceSheen(canvas, tileRect, theme, config.shape, sizePx)

        canvas.restoreToCount(save)

        // 6. Optical liquid-glass sweep rim OR razor-sharp metallic rim
        if (config.showRim) {
            drawTileRim(canvas, tileRect, config, sizePx)
        }

        return bitmap
    }

    private fun drawTileBackground(
        canvas: Canvas,
        tileRect: RectF,
        config: IconStyleConfig,
        sizePx: Int,
    ) {
        val theme = config.theme
        val topColor = if (theme.isGlassFinish) {
            withAlpha(theme.tileTopArgb, (theme.tileAlpha * 1.05f).coerceIn(0.18f, 0.92f))
        } else {
            theme.tileTopArgb
        }
        val bottomColor = if (theme.isGlassFinish) {
            withAlpha(theme.tileBottomArgb, (theme.tileAlpha * 1.24f).coerceIn(0.24f, 0.95f))
        } else {
            theme.tileBottomArgb
        }

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                tileRect.left,
                tileRect.top,
                tileRect.right,
                tileRect.bottom,
                topColor,
                bottomColor,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(tileRect, bgPaint)

        if (theme.isGlassFinish) {
            // Subtle frosted mid-body luminance haze so glass reads thick & translucent
            val hazePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    sizePx * 0.28f,
                    sizePx * 0.22f,
                    sizePx * 0.78f,
                    Color.argb(46, 255, 255, 255),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(tileRect, hazePaint)

            val bottomRefractionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    sizePx * 0.78f,
                    sizePx * 0.86f,
                    sizePx * 0.6f,
                    Color.argb(30, 235, 245, 255),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(tileRect, bottomRefractionPaint)
        }

        if (theme.hasCarbonWeave) {
            drawCarbonWeave(canvas, tileRect)
        }

        if (config.glowIntensity > 0.01f) {
            val glowAlpha = if (theme.isGlassFinish) {
                (config.glowIntensity * 42f).toInt().coerceIn(0, 56)
            } else {
                (config.glowIntensity * 68f).toInt().coerceIn(0, 90)
            }
            val glowColor = Color.argb(
                glowAlpha,
                Color.red(theme.accentArgb),
                Color.green(theme.accentArgb),
                Color.blue(theme.accentArgb),
            )
            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    sizePx * 0.5f,
                    sizePx * 0.22f,
                    sizePx * 0.64f,
                    glowColor,
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(tileRect, glowPaint)
        }
    }

    private fun drawTileSurfaceSheen(
        canvas: Canvas,
        tileRect: RectF,
        theme: DarkIconTheme,
        shape: IconShape,
        sizePx: Int,
    ) {
        val topAlpha = if (theme.isGlassFinish) 64 else 26
        val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                tileRect.top,
                0f,
                tileRect.top + tileRect.height() * (if (theme.isGlassFinish) 0.42f else 0.35f),
                Color.argb(topAlpha, 255, 255, 255),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(tileRect, sheenPaint)

        if (theme.isGlassFinish) {
            val bottomLipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f,
                    tileRect.bottom,
                    0f,
                    tileRect.bottom - tileRect.height() * 0.22f,
                    Color.argb(34, 255, 255, 255),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(tileRect, bottomLipPaint)
            // Soft inner darkening vignette to accentuate crisp outer silver bevel
            val edgeShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = sizePx * 0.032f
                color = Color.argb(36, 10, 14, 18)
            }
            canvas.drawPath(buildShapePath(tileRect, shape), edgeShadowPaint)
        }
    }

    private fun drawTileRim(
        canvas: Canvas,
        tileRect: RectF,
        config: IconStyleConfig,
        sizePx: Int,
    ) {
        val theme = config.theme
        if (theme.isGlassFinish) {
            val strokeWidth = (sizePx * 0.024f).coerceAtLeast(2.0f)
            val rimRect = RectF(
                tileRect.left + strokeWidth * 0.5f,
                tileRect.top + strokeWidth * 0.5f,
                tileRect.right - strokeWidth * 0.5f,
                tileRect.bottom - strokeWidth * 0.5f,
            )
            val rimPath = buildShapePath(rimRect, config.shape)
            val bright = withAlpha(theme.rimHighlightArgb, 0.90f)
            val soft = withAlpha(theme.rimArgb, 0.24f)
            val mid = withAlpha(theme.rimHighlightArgb, 0.58f)

            // Dual-diagonal specular sweep catchlight (signature Liquid Glass rim)
            val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                this.strokeWidth = strokeWidth
                shader = SweepGradient(
                    rimRect.centerX(),
                    rimRect.centerY(),
                    intArrayOf(soft, mid, bright, soft, soft, bright, mid, soft),
                    floatArrayOf(0f, 0.08f, 0.14f, 0.28f, 0.52f, 0.64f, 0.72f, 1f),
                )
            }
            canvas.drawPath(rimPath, rimPaint)

            // Razor-thin secondary inner reflection ring
            val innerInset = strokeWidth * 1.15f
            val innerRect = RectF(
                tileRect.left + innerInset,
                tileRect.top + innerInset,
                tileRect.right - innerInset,
                tileRect.bottom - innerInset,
            )
            val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                this.strokeWidth = (sizePx * 0.008f).coerceAtLeast(0.8f)
                shader = LinearGradient(
                    innerRect.left,
                    innerRect.top,
                    innerRect.right,
                    innerRect.bottom,
                    Color.argb(62, 255, 255, 255),
                    Color.argb(26, 255, 255, 255),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawPath(buildShapePath(innerRect, config.shape), innerPaint)
        } else {
            val strokeWidth = (sizePx * 0.018f).coerceAtLeast(1.5f)
            val rimRect = RectF(
                tileRect.left + strokeWidth * 0.5f,
                tileRect.top + strokeWidth * 0.5f,
                tileRect.right - strokeWidth * 0.5f,
                tileRect.bottom - strokeWidth * 0.5f,
            )
            val rimPath = buildShapePath(rimRect, config.shape)
            val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                this.strokeWidth = strokeWidth
                shader = LinearGradient(
                    rimRect.left,
                    rimRect.top,
                    rimRect.right,
                    rimRect.bottom,
                    brighten(theme.rimArgb, 1.35f),
                    darken(theme.rimArgb, 0.72f),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawPath(rimPath, rimPaint)
        }
    }

    private fun drawStyledGlyph(
        canvas: Canvas,
        drawable: Drawable,
        config: IconStyleConfig,
        sizePx: Int,
    ) {
        val theme = config.theme
        val copy = drawable.constantState?.newDrawable(context.resources)?.mutate() ?: drawable.mutate()

        val monoLayer: Drawable? =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && copy is AdaptiveIconDrawable) {
                copy.monochrome?.constantState?.newDrawable(context.resources)?.mutate() ?: copy.monochrome?.mutate()
            } else {
                null
            }

        val targetDrawable: Drawable?
        val isTrueMonochrome: Boolean
        val isAdaptiveForeground: Boolean

        when {
            monoLayer != null && config.monochromeStrength >= 0.45f -> {
                targetDrawable = monoLayer
                isTrueMonochrome = true
                isAdaptiveForeground = true
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && copy is AdaptiveIconDrawable -> {
                targetDrawable = copy.foreground?.constantState?.newDrawable(context.resources)?.mutate()
                    ?: copy.foreground?.mutate()
                    ?: copy
                isTrueMonochrome = false
                isAdaptiveForeground = true
            }
            else -> {
                targetDrawable = copy
                isTrueMonochrome = false
                isAdaptiveForeground = false
            }
        }

        if (targetDrawable == null) {
            drawFallbackMark(canvas, theme, sizePx)
            return
        }

        // Render foreground into an offscreen bitmap so we can safely filter & tint without artifacts
        val fgSize = (sizePx * (if (isAdaptiveForeground) 1.08f else 0.72f) * (config.iconScale / 0.68f))
            .toInt()
            .coerceIn((sizePx * 0.45f).toInt(), (sizePx * 1.35f).toInt())

        val fgBitmap = createBitmap(fgSize, fgSize)
        val fgCanvas = Canvas(fgBitmap)
        targetDrawable.setBounds(0, 0, fgSize, fgSize)
        if (isTrueMonochrome) {
            val glyphTint = if (theme.isGlassFinish) withAlpha(theme.glyphArgb, 0.94f) else theme.glyphArgb
            targetDrawable.colorFilter = PorterDuffColorFilter(glyphTint, PorterDuff.Mode.SRC_IN)
        }
        targetDrawable.draw(fgCanvas)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        if (!isTrueMonochrome) {
            paint.colorFilter = ColorMatrixColorFilter(
                buildDarkGlyphMatrix(
                    theme = theme,
                    monochromeStrength = config.monochromeStrength,
                    isLegacyFullIcon = !isAdaptiveForeground,
                ),
            )
        }
        if (theme.isGlassFinish && !isAdaptiveForeground) {
            paint.alpha = 228
        }

        val left = (sizePx - fgSize) / 2f
        val top = (sizePx - fgSize) / 2f

        if (theme.isGlassFinish) {
            // Subtle inner dark drop shadow so monochrome glyph feels carved inside the glass
            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = PorterDuffColorFilter(Color.argb(85, 0, 0, 0), PorterDuff.Mode.SRC_IN)
                alpha = 96
            }
            val dy = sizePx * 0.018f
            if (!isAdaptiveForeground) {
                val innerScale = 0.60f * (config.iconScale / 0.68f)
                val innerHalf = (sizePx * innerScale) / 2f
                val center = sizePx / 2f
                val shadowRect = RectF(center - innerHalf, center - innerHalf + dy, center + innerHalf, center + innerHalf + dy)
                val saveShadow = canvas.save()
                canvas.clipPath(buildShapePath(shadowRect, config.shape))
                canvas.drawBitmap(fgBitmap, null, shadowRect, shadowPaint)
                canvas.restoreToCount(saveShadow)
            } else {
                canvas.drawBitmap(fgBitmap, left, top + dy, shadowPaint)
            }
        }

        if (!isAdaptiveForeground) {
            // Clip legacy full-bleed icons gently to match tile aesthetic
            val innerScale = (if (theme.isGlassFinish) 0.60f else 0.62f) * (config.iconScale / 0.68f)
            val innerHalf = (sizePx * innerScale) / 2f
            val center = sizePx / 2f
            val innerRect = RectF(center - innerHalf, center - innerHalf, center + innerHalf, center + innerHalf)
            val save = canvas.save()
            canvas.clipPath(buildShapePath(innerRect, config.shape))
            canvas.drawBitmap(fgBitmap, null, innerRect, paint)
            canvas.restoreToCount(save)
        } else {
            canvas.drawBitmap(fgBitmap, left, top, paint)
        }

        fgBitmap.recycle()
    }

    private fun buildDarkGlyphMatrix(
        theme: DarkIconTheme,
        monochromeStrength: Float,
        isLegacyFullIcon: Boolean,
    ): ColorMatrix {
        val m = monochromeStrength.coerceIn(0f, 1f)
        val satMatrix = ColorMatrix().apply {
            setSaturation(1f - m * (if (theme.isGlassFinish) 0.98f else 0.92f))
        }

        val tr = Color.red(theme.glyphArgb) / 255f
        val tg = Color.green(theme.glyphArgb) / 255f
        val tb = Color.blue(theme.glyphArgb) / 255f

        val contrast = when {
            theme.isGlassFinish && isLegacyFullIcon -> 1.16f
            theme.isGlassFinish -> 1.32f
            isLegacyFullIcon -> 1.08f
            else -> 1.24f
        }
        val offset = when {
            theme.isGlassFinish && isLegacyFullIcon -> 12f
            theme.isGlassFinish -> 28f
            isLegacyFullIcon -> -10f
            else -> 14f
        }
        val rScale = (1f - m) + m * (tr * contrast * 1.12f)
        val gScale = (1f - m) + m * (tg * contrast * 1.12f)
        val bScale = (1f - m) + m * (tb * contrast * 1.12f)

        val tintMatrix = ColorMatrix(
            floatArrayOf(
                rScale, 0f, 0f, 0f, offset * tr,
                0f, gScale, 0f, 0f, offset * tg,
                0f, 0f, bScale, 0f, offset * tb,
                0f, 0f, 0f, 1f, 0f,
            ),
        )

        satMatrix.postConcat(tintMatrix)
        return satMatrix
    }

    private fun withAlpha(argb: Int, alpha: Float): Int =
        Color.argb(
            (alpha.coerceIn(0f, 1f) * 255f).toInt(),
            Color.red(argb),
            Color.green(argb),
            Color.blue(argb),
        )

    private fun drawCarbonWeave(canvas: Canvas, rect: RectF) {
        val step = (rect.width() / 16f).coerceAtLeast(6f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(18, 255, 255, 255)
            strokeWidth = step * 0.28f
        }
        var x = rect.left - rect.height()
        while (x < rect.right + rect.height()) {
            canvas.drawLine(x, rect.top, x + rect.height(), rect.bottom, paint)
            x += step
        }
    }

    private fun drawFallbackMark(canvas: Canvas, theme: DarkIconTheme, sizePx: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.glyphArgb
            style = Paint.Style.STROKE
            strokeWidth = sizePx * 0.06f
        }
        canvas.drawCircle(sizePx * 0.5f, sizePx * 0.5f, sizePx * 0.2f, paint)
    }

    fun buildShapePath(rect: RectF, shape: IconShape): Path {
        val path = Path()
        when (shape) {
            IconShape.CIRCLE -> {
                path.addOval(rect, Path.Direction.CW)
            }
            IconShape.ROUNDED -> {
                val r = rect.width() * 0.24f
                path.addRoundRect(rect, r, r, Path.Direction.CW)
            }
            IconShape.TEARDROP -> {
                val big = rect.width() * 0.5f
                val small = rect.width() * 0.14f
                val radii = floatArrayOf(
                    big, big,
                    big, big,
                    small, small,
                    big, big,
                )
                path.addRoundRect(rect, radii, Path.Direction.CW)
            }
            IconShape.SQUIRCLE -> {
                // Samsung One UI inspired superellipse squircle (n = 3.2)
                val cx = rect.centerX()
                val cy = rect.centerY()
                val rx = rect.width() / 2f
                val ry = rect.height() / 2f
                val n = 3.25
                val steps = 64
                for (i in 0..steps) {
                    val theta = (2.0 * Math.PI * i) / steps
                    val ct = cos(theta)
                    val st = sin(theta)
                    val x = cx + (rx * sign(ct) * abs(ct).pow(2.0 / n)).toFloat()
                    val y = cy + (ry * sign(st) * abs(st).pow(2.0 / n)).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
            }
        }
        return path
    }

    private fun brighten(color: Int, factor: Float): Int {
        val r = (Color.red(color) * factor).toInt().coerceIn(0, 255)
        val g = (Color.green(color) * factor).toInt().coerceIn(0, 255)
        val b = (Color.blue(color) * factor).toInt().coerceIn(0, 255)
        return Color.argb(Color.alpha(color), r, g, b)
    }

    private fun darken(color: Int, factor: Float): Int = brighten(color, factor)

    private fun safeFileName(packageName: String): String =
        packageName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
}
