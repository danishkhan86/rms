package com.example.restaurantreviews

import com.example.restaurantreviews.data.share.MapsShare
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MapsShareTest {
    @Test
    fun nameAndShortLinkFromSharedText() {
        val shared = MapsShare.parse("Craft\nhttps://maps.app.goo.gl/AbC123xyz")
        assertEquals("Craft", shared.name)
        assertEquals("https://maps.app.goo.gl/AbC123xyz", shared.url)
    }

    @Test
    fun nameBeforeDot() {
        assertEquals("Craft", MapsShare.parse("Craft · 4.5★ · Cafe https://maps.app.goo.gl/x").name)
    }

    @Test
    fun placePinIsPreferredOverMapCentre() {
        val url = "https://www.google.com/maps/place/Craft/@31.4600,74.2600,17z/data=!3m1!4b1!4m6!3m5!1s0x0:0x0!8m2!3d31.4697!4d74.2728!16s"
        assertEquals(31.4697 to 74.2728, MapsShare.coordinatesFromUrl(url))
        assertEquals("Craft", MapsShare.nameFromUrl(url))
    }

    @Test
    fun queryAndCentreCoordinates() {
        assertEquals(31.5 to 74.3, MapsShare.coordinatesFromUrl("https://maps.google.com/?q=31.5,74.3"))
        assertEquals(31.5 to 74.3, MapsShare.coordinatesFromUrl("https://www.google.com/maps/@31.5,74.3,15z"))
        assertNull(MapsShare.coordinatesFromUrl("https://maps.app.goo.gl/AbC123xyz"))
    }

    @Test
    fun nameFromUrlWhenTextHasOnlyALink() {
        val shared = MapsShare.parse("https://www.google.com/maps/place/Butt+Karahi/@31.5,74.3,17z")
        assertEquals("Butt Karahi", shared.name)
    }
}
