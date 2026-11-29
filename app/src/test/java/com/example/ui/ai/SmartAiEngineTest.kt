package com.example.ui.ai

import com.example.data.model.HouseholdTask
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartAiEngineTest {

    private val sampleTask = HouseholdTask(
        id = "t1",
        title = "Clean refrigerator coils and shelves",
        area = "Kitchen",
        description = "Check for expired food items",
        priority = "Normal"
    )

    @Test
    fun testSuppliesQueryReturnsSuppliesGuidance() {
        val answer = SmartAiEngine.generateAnswer("What supplies or tools do I need?", sampleTask)
        assertTrue(answer.contains("Supplies & Materials", ignoreCase = true))
        assertTrue(answer.contains("Microfiber", ignoreCase = true) || answer.contains("cleaner", ignoreCase = true))
    }

    @Test
    fun testSafetyQueryReturnsWarningsAndPrecautions() {
        val answer = SmartAiEngine.generateAnswer("Are there any safety precautions or hazards?", sampleTask)
        assertTrue(answer.contains("Safety Precautions", ignoreCase = true))
        assertTrue(answer.contains("bleach", ignoreCase = true))
    }

    @Test
    fun testStepsQueryReturnsStepByStepPlan() {
        val answer = SmartAiEngine.generateAnswer("How do I do this step by step?", sampleTask)
        assertTrue(answer.contains("Step-by-Step", ignoreCase = true))
        assertTrue(answer.contains("Phase 1", ignoreCase = true))
        assertTrue(answer.contains("Phase 2", ignoreCase = true))
    }

    @Test
    fun testGeneralQueryReturnsPracticalAdvice() {
        val answer = SmartAiEngine.generateAnswer("What is the best way to keep kitchen clean daily?", sampleTask)
        assertFalse(answer.isBlank())
        assertTrue(answer.contains("AI Assistant Response", ignoreCase = true) || answer.contains("Step-by-Step", ignoreCase = true))
    }
}
