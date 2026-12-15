package com.example.yaad.feature.snap.data

import org.junit.Assert.assertEquals
import org.junit.Test

class PhotoSizingTest {

    @Test
    fun fitWithin_landscape4000x3000_to1536x1152() {
        val result = fitWithin(4000, 3000, 1536)
        assertEquals(Pair(1536, 1152), result)
    }

    @Test
    fun fitWithin_portrait3000x4000_to1152x1536() {
        val result = fitWithin(3000, 4000, 1536)
        assertEquals(Pair(1152, 1536), result)
    }

    @Test
    fun fitWithin_smallerThanMax_unchanged() {
        val result = fitWithin(800, 600, 1536)
        assertEquals(Pair(800, 600), result)
    }

    @Test
    fun fitWithin_square2000_to1536x1536() {
        val result = fitWithin(2000, 2000, 1536)
        assertEquals(Pair(1536, 1536), result)
    }
}
