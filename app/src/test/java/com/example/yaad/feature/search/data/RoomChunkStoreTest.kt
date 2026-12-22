package com.example.yaad.feature.search.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class RoomChunkStoreTest {

    @Test
    fun indexKeyFor_sameInput_givesSameKey() {
        val key1 = indexKeyFor("model.bin", "c600o100")
        val key2 = indexKeyFor("model.bin", "c600o100")
        assertEquals(key1, key2)
    }

    @Test
    fun indexKeyFor_differentModelOrChunkSize_givesDifferentKey() {
        val key1 = indexKeyFor("model.bin", "c600o100")
        val key2 = indexKeyFor("other_model.bin", "c600o100")
        val key3 = indexKeyFor("model.bin", "c1200o100")
        assertNotEquals(key1, key2)
        assertNotEquals(key1, key3)
    }
}
