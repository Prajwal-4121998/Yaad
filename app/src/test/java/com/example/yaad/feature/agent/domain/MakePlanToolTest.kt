package com.example.yaad.feature.agent.domain

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class MakePlanToolTest {

    @Test
    fun validPlanStepsSucceed() = runTest {
        val tool = MakePlanTool()
        val action = tool.action(mapOf("steps" to JsonPrimitive("Step 1\nStep 2\nStep 3")))
        assertTrue(action is ToolAction.ShowPlan)
        assertEquals(3, (action as ToolAction.ShowPlan).items.size)
    }

    @Test
    fun tooFewStepsThrowsToolError() = runTest {
        val tool = MakePlanTool()
        try {
            tool.action(mapOf("steps" to JsonPrimitive("Step 1")))
            fail("Expected ToolError")
        } catch (e: ToolError) {
            // expected
        }
    }

    @Test
    fun tooManyStepsThrowsToolError() = runTest {
        val tool = MakePlanTool()
        try {
            tool.action(mapOf("steps" to JsonPrimitive("1\n2\n3\n4\n5\n6")))
            fail("Expected ToolError")
        } catch (e: ToolError) {
            // expected
        }
    }
}
