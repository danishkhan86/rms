package com.example.restaurantreviews

import com.example.restaurantreviews.ui.restaurants.letterOf
import org.junit.Assert.assertEquals
import org.junit.Test

class LetterGroupTest {
    @Test
    fun latinNamesUseTheirFirstLetter() {
        assertEquals("C", letterOf("cafe Aylanto"))
        assertEquals("B", letterOf("  Butt Karahi"))
    }

    @Test
    fun otherNamesGoUnderHash() {
        assertEquals("#", letterOf("123 Burgers"))
        assertEquals("#", letterOf("لاہور کھابے"))
        assertEquals("#", letterOf(""))
    }
}
