package com.example.yaad.feature.notes.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class NoteKindTest {

    @Test
    fun fromWire_isCaseInsensitive() {
        assertEquals(NoteKind.BILL, NoteKind.fromWire("Bill"))
        assertEquals(NoteKind.BILL, NoteKind.fromWire("bill"))
        assertEquals(NoteKind.BILL, NoteKind.fromWire("BILL"))
        assertEquals(NoteKind.INVITE, NoteKind.fromWire("invite"))
    }

    @Test
    fun fromWire_unknown_isOther() {
        assertEquals(NoteKind.OTHER, NoteKind.fromWire("receipt"))
        assertEquals(NoteKind.OTHER, NoteKind.fromWire("unknown"))
        assertEquals(NoteKind.OTHER, NoteKind.fromWire(""))
    }
}
