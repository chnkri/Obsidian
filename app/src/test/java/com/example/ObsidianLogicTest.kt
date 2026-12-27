package com.example

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Color
import android.content.res.XmlResourceParser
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

    @Test
    fun `theme park appfilter mappings and dark smoked glass overlays are valid`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val res = context.resources

        val referencedDrawables = mutableSetOf<String>()
        val parser: XmlResourceParser = res.getXml(R.xml.appfilter)
        var event = parser.eventType
        while (event != XmlResourceParser.END_DOCUMENT) {
            if (event == XmlResourceParser.START_TAG) {
                when (parser.name) {
                    "iconback", "iconmask", "iconupon" ->
                        parser.getAttributeValue(null, "img1")?.let(referencedDrawables::add)
                    "item" ->
                        parser.getAttributeValue(null, "drawable")?.let(referencedDrawables::add)
                }
            }
            event = parser.next()
        }
        parser.close()

        assertTrue("Expected core dark icon mappings in appfilter.xml", referencedDrawables.size >= 20)
        referencedDrawables.forEach { name ->
            val id = res.getIdentifier(name, "drawable", context.packageName)
            assertTrue("Missing drawable referenced by appfilter.xml: $name", id != 0)
            if (name != "ic_glass_mask") {
                val bmp = BitmapFactory.decodeResource(res, id)
                assertTrue("Failed to decode $name", bmp != null)
                assertEquals("Outer corner of $name should be transparent", 0, Color.alpha(bmp.getPixel(2, 2)))
            }
        }

        val uponBmp = BitmapFactory.decodeResource(res, R.drawable.ic_glass_upon)
        val centerPixel = uponBmp.getPixel(uponBmp.width / 2, uponBmp.height / 2)
        assertTrue("ic_glass_upon center alpha should be dark smoked (>=150)", Color.alpha(centerPixel) >= 150)
        assertTrue("ic_glass_upon center luminance should be dark (<=0.30)", Color.luminance(centerPixel) <= 0.30f)

        val maskBmp = BitmapFactory.decodeResource(res, R.drawable.ic_glass_mask)
        assertEquals("ic_glass_mask center should be transparent", 0, Color.alpha(maskBmp.getPixel(maskBmp.width / 2, maskBmp.height / 2)))
        assertEquals("ic_glass_mask corner should be opaque", 255, Color.alpha(maskBmp.getPixel(2, 2)))
    }
}
