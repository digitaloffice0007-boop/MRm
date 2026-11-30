package com.example

import com.example.util.WallpaperStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class WallpaperStyleUnitTest {

    @Test
    fun fromKey_resolvesExpectedWallpaperStyles() {
        assertEquals(WallpaperStyle.FOX_MASCOT, WallpaperStyle.fromKey("fox_mascot"))
        assertEquals(WallpaperStyle.TECH_ASCENT, WallpaperStyle.fromKey("tech_ascent"))
        assertEquals(WallpaperStyle.CLEAN_SOLID, WallpaperStyle.fromKey("clean_solid"))
    }

    @Test
    fun fromKey_defaultsToFoxMascotForNullOrUnknown() {
        assertEquals(WallpaperStyle.FOX_MASCOT, WallpaperStyle.fromKey(null))
        assertEquals(WallpaperStyle.FOX_MASCOT, WallpaperStyle.fromKey("unknown_theme"))
    }

    @Test
    fun imageWallpapers_provideDrawableResourcesAndCleanSolidIsNull() {
        assertNotNull(WallpaperStyle.FOX_MASCOT.drawableResId)
        assertNotNull(WallpaperStyle.TECH_ASCENT.drawableResId)
        assertNull(WallpaperStyle.CLEAN_SOLID.drawableResId)
    }
}
