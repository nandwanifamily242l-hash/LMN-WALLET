package com.example.ui.ai

import com.example.data.model.AreaPhoto
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoLensAiEngineTest {

    private val samplePhoto = AreaPhoto(
        id = "p1",
        area = "Kitchen",
        category = "Appliances & Specs",
        caption = "Dishwasher model tag and filter",
        notes = "Clean filter every 3 months"
    )

    @Test
    fun testIdentifyQueryReturnsVisualAnalysis() {
        val answer = PhotoLensAiEngine.generatePhotoAnalysis("Identify and analyze content in photo", samplePhoto)
        assertTrue(answer.contains("Visual Identification", ignoreCase = true) || answer.contains("Identification", ignoreCase = true))
        assertTrue(answer.contains("Kitchen", ignoreCase = true))
    }

    @Test
    fun testManualsQueryReturnsSpecificationsFinder() {
        val answer = PhotoLensAiEngine.generatePhotoAnalysis("Where can I find the user manual and specs?", samplePhoto)
        assertTrue(answer.contains("Manual", ignoreCase = true))
        assertTrue(answer.contains("Model Number", ignoreCase = true) || answer.contains("Model", ignoreCase = true))
    }

    @Test
    fun testTroubleshootingQueryReturnsMaintenanceSteps() {
        val answer = PhotoLensAiEngine.generatePhotoAnalysis("How do I fix or repair a leak?", samplePhoto)
        assertTrue(answer.contains("Troubleshooting", ignoreCase = true))
        assertTrue(answer.contains("Safety", ignoreCase = true))
    }

    @Test
    fun testCleaningQueryReturnsCareGuide() {
        val answer = PhotoLensAiEngine.generatePhotoAnalysis("What cleaning supplies can I use?", samplePhoto)
        assertTrue(answer.contains("Cleaning", ignoreCase = true) || answer.contains("Care", ignoreCase = true))
    }

    @Test
    fun testGeneralQueryReturnsStructuredAdvice() {
        val answer = PhotoLensAiEngine.generatePhotoAnalysis("What is the best way to maintain this appliance?", samplePhoto)
        assertFalse(answer.isBlank())
    }
}
