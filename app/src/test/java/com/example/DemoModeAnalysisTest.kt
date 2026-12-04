package com.example

import com.example.ui.screens.analyzeDemo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DemoModeAnalysisTest {
    @Test
    fun `notes create food collection and extract ingredients`() {
        val result = analyzeDemo(
            "https://www.instagram.com/reel/demo",
            "Ingredients: paneer, tomato, cumin\nSteps: cook"
        )

        assertEquals("Food & Recipes", result.collection)
        assertEquals(listOf("paneer", "tomato", "cumin"), result.ingredients)
        assertEquals("ANALYZED", result.status)
    }

    @Test
    fun `url without notes is limited instead of fabricated`() {
        val result = analyzeDemo("https://www.instagram.com/p/demo", "")

        assertEquals("LIMITED_ACCESS", result.status)
        assertTrue(result.ingredients.isEmpty())
    }
}
