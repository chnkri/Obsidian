package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.engine.IconThemeEngine
import com.example.model.IconShape
import com.example.model.IconStyleConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ThemedAppIcon(
    engine: IconThemeEngine,
    packageName: String,
    contentDescription: String?,
    config: IconStyleConfig,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    renderSizePx: Int = 192,
    keepOriginal: Boolean = false,
) {
    val cacheKey = config.cacheKey(packageName, renderSizePx, keepOriginal)
    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = cacheKey) {
        value = withContext(Dispatchers.Default) {
            engine.getThemedIcon(
                packageName = packageName,
                config = config,
                sizePx = renderSizePx,
                keepOriginal = keepOriginal,
            )
        }
    }

    Box(modifier = modifier.size(size)) {
        val bmp = bitmap
        if (bmp != null && !bmp.isRecycled) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(size * 0.28f))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            )
        }
    }
}

@Composable
fun OriginalAppIcon(
    engine: IconThemeEngine,
    packageName: String,
    contentDescription: String?,
    shape: IconShape,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    renderSizePx: Int = 192,
) {
    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = "$packageName|${shape.id}|$renderSizePx") {
        value = withContext(Dispatchers.Default) {
            engine.getOriginalIcon(
                packageName = packageName,
                shape = shape,
                sizePx = renderSizePx,
            )
        }
    }

    Box(modifier = modifier.size(size)) {
        val bmp = bitmap
        if (bmp != null && !bmp.isRecycled) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(size * 0.28f))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            )
        }
    }
}

@Composable
fun GlassFolderIcon(
    engine: IconThemeEngine,
    packageNames: List<String>,
    contentDescription: String?,
    config: IconStyleConfig,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    renderSizePx: Int = 192,
) {
    val joinedKey = packageNames.take(6).joinToString(",")
    val cacheKey = "folder|$joinedKey|${config.theme.id}|${config.shape.id}|${config.showRim}|" +
        "${(config.monochromeStrength * 100).toInt()}|${(config.iconScale * 100).toInt()}|" +
        "${(config.glowIntensity * 100).toInt()}|$renderSizePx"
    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = cacheKey) {
        value = withContext(Dispatchers.Default) {
            engine.getFolderIcon(
                packageNames = packageNames,
                config = config,
                sizePx = renderSizePx,
            )
        }
    }

    Box(modifier = modifier.size(size)) {
        val bmp = bitmap
        if (bmp != null && !bmp.isRecycled) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(size * 0.28f))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            )
        }
    }
}
