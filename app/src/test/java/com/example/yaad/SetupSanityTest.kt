package com.example.yaad

import app.cash.turbine.test
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

@Serializable
data class SanityModel(val a: Int)

class SetupSanityTest {

    @Test
    fun testFlowWithTurbine() = runTest {
        flowOf(1, 2).test {
            assertEquals(1, awaitItem())
            assertEquals(2, awaitItem())
            awaitComplete()
        }
    }

    @Test
    fun testJsonDeserialization() {
        val jsonString = "{\"a\":1}"
        val decoded = Json.decodeFromString<SanityModel>(jsonString)
        assertEquals(1, decoded.a)
    }
}
