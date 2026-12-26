package com.example

import android.content.Context
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.example.engine.IconThemeEngine
import com.example.model.DarkIconTheme
import com.example.model.IconShape
import com.example.model.IconStyleConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ObsidianLogicTest {

    @Test
    fun `theme fallback defaults to smoked glass`() {
        assertEquals(DarkIconTheme.SMOKED_GLASS, DarkIconTheme.fromId(null))
        assertEquals(DarkIconTheme.SMOKED_GLASS, DarkIconTheme.fromId("unknown"))
        assertEquals(DarkIconTheme.OBSIDIAN, DarkIconTheme.fromId("obsidian"))
    }

    @Test
    fun `style cacheKey reflects visual adjustments`() {
        val base = IconStyleConfig(theme = DarkIconTheme.SMOKED_GLASS, shape = IconShape.SQUIRCLE)
        val mono = base.copy(monochromeStrength = 0.5f)
        val glow = base.copy(glowIntensity = 0.9f)
        val scale = base.copy(iconScale = 0.8f)

        assertNotEquals(base.cacheKey("pkg.a", 128, false), mono.cacheKey("pkg.a", 128, false))
        assertNotEquals(base.cacheKey("pkg.a", 128, false), glow.cacheKey("pkg.a", 128, false))
        assertNotEquals(base.cacheKey("pkg.a", 128, false), scale.cacheKey("pkg.a", 128, false))
    }

    @Test
    fun `glass icon renders translucent center pixel and obsidian renders opaque`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = IconThemeEngine(context)

        val glassBmp = engine.renderDarkIcon(
            drawable = null,
            config = IconStyleConfig(theme = DarkIconTheme.SMOKED_GLASS, shape = IconShape.SQUIRCLE),
            sizePx = 96,
        )
        val obsidianBmp = engine.renderDarkIcon(
            drawable = null,
            config = IconStyleConfig(theme = DarkIconTheme.OBSIDIAN, shape = IconShape.SQUIRCLE),
            sizePx = 96,
        )

        val glassCenterAlpha = Color.alpha(glassBmp.getPixel(24, 24))
        val obsidianCenterAlpha = Color.alpha(obsidianBmp.getPixel(24, 24))

        assertTrue("Expected translucent glass tile pixel (alpha < 250), got $glassCenterAlpha", glassCenterAlpha in 40..249)
        assertEquals("Expected opaque obsidian tile pixel", 255, obsidianCenterAlpha)
    }

    @Test
    fun `folder icon renders cleanly for all shapes`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = IconThemeEngine(context)

        IconShape.entries.forEach { shape ->
            val bmp = engine.getFolderIcon(
                packageNames = listOf(context.packageName, context.packageName),
                config = IconStyleConfig(theme = DarkIconTheme.SMOKED_GLASS, shape = shape),
                sizePx = 96,
            )
            assertEquals(96, bmp.width)
            assertEquals(96, bmp.height)
        }
    }

    @Test
    fun `multi app notification plural formats correctly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val one = context.resources.getQuantityString(R.plurals.notif_multi_apps_title, 1, 1)
        val three = context.resources.getQuantityString(R.plurals.notif_multi_apps_title, 3, 3)

        assertEquals("1 new app themed", one)
        assertEquals("3 new apps themed", three)
    }
}
