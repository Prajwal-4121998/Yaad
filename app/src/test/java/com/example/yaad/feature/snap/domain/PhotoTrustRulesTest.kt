package com.example.yaad.feature.snap.domain

import com.example.yaad.feature.notes.domain.NoteKind
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class PhotoTrustRulesTest {

    @Test
    fun readableFalse_isUnreadable() {
        val reading = RawPhotoReading(
            readable = false,
            kind = "BILL",
            title = "Test",
            text = "Some text",
            date = null,
            amount = null,
            todos = emptyList(),
            unsure = emptyList()
        )
        val result = reading.toPhotoResult(null)
        assertTrue(result is PhotoResult.Unreadable)
    }

    @Test
    fun readableTrueButBlankText_isUnreadable() {
        val reading = RawPhotoReading(
            readable = true,
            kind = "BILL",
            title = "Test",
            text = "   ",
            date = null,
            amount = null,
            todos = emptyList(),
            unsure = emptyList()
        )
        val result = reading.toPhotoResult(null)
        assertTrue(result is PhotoResult.Unreadable)
    }

    @Test
    fun whitespaceOnlyText_isUnreadable() {
        val reading = RawPhotoReading(
            readable = true,
            kind = "BILL",
            title = "Test",
            text = "\n \t ",
            date = null,
            amount = null,
            todos = emptyList(),
            unsure = emptyList()
        )
        val result = reading.toPhotoResult(null)
        assertTrue(result is PhotoResult.Unreadable)
    }

    @Test
    fun date_2026_12_18_isKept() {
        val reading = RawPhotoReading(
            readable = true,
            kind = "BILL",
            title = "Test",
            text = "Text",
            date = "2026-12-18",
            amount = null,
            todos = emptyList(),
            unsure = emptyList()
        )
        val result = reading.toPhotoResult(null) as PhotoResult.Read
        assertEquals(LocalDate.of(2026, 12, 18), result.draft.date)
    }

    @Test
    fun date_2026_02_30_becomesNull() {
        val reading = RawPhotoReading(
            readable = true,
            kind = "BILL",
            title = "Test",
            text = "Text",
            date = "2026-02-30",
            amount = null,
            todos = emptyList(),
            unsure = emptyList()
        )
        val result = reading.toPhotoResult(null) as PhotoResult.Read
        assertNull(result.draft.date)
    }

    @Test
    fun date_tomorrow_becomesNull() {
        val reading = RawPhotoReading(
            readable = true,
            kind = "BILL",
            title = "Test",
            text = "Text",
            date = "tomorrow",
            amount = null,
            todos = emptyList(),
            unsure = emptyList()
        )
        val result = reading.toPhotoResult(null) as PhotoResult.Read
        assertNull(result.draft.date)
    }

    @Test
    fun dateEmptyString_becomesNull() {
        val reading = RawPhotoReading(
            readable = true,
            kind = "BILL",
            title = "Test",
            text = "Text",
            date = "",
            amount = null,
            todos = emptyList(),
            unsure = emptyList()
        )
        val result = reading.toPhotoResult(null) as PhotoResult.Read
        assertNull(result.draft.date)
    }

    @Test
    fun dateNull_staysNull() {
        val reading = RawPhotoReading(
            readable = true,
            kind = "BILL",
            title = "Test",
            text = "Text",
            date = null,
            amount = null,
            todos = emptyList(),
            unsure = emptyList()
        )
        val result = reading.toPhotoResult(null) as PhotoResult.Read
        assertNull(result.draft.date)
    }

    @Test
    fun amount_1840_isKept() {
        val reading = RawPhotoReading(
            readable = true,
            kind = "BILL",
            title = "Test",
            text = "Text",
            date = null,
            amount = 1840.0,
            todos = emptyList(),
            unsure = emptyList()
        )
        val result = reading.toPhotoResult(null) as PhotoResult.Read
        assertEquals(1840.0, result.draft.amount!!, 0.0001)
    }

    @Test
    fun amount_0_becomesNull() {
        val reading = RawPhotoReading(
            readable = true,
            kind = "BILL",
            title = "Test",
            text = "Text",
            date = null,
            amount = 0.0,
            todos = emptyList(),
            unsure = emptyList()
        )
        val result = reading.toPhotoResult(null) as PhotoResult.Read
        assertNull(result.draft.amount)
    }

    @Test
    fun amount_minus5_becomesNull() {
        val reading = RawPhotoReading(
            readable = true,
            kind = "BILL",
            title = "Test",
            text = "Text",
            date = null,
            amount = -5.0,
            todos = emptyList(),
            unsure = emptyList()
        )
        val result = reading.toPhotoResult(null) as PhotoResult.Read
        assertNull(result.draft.amount)
    }

    @Test
    fun amountNaN_becomesNull() {
        val reading = RawPhotoReading(
            readable = true,
            kind = "BILL",
            title = "Test",
            text = "Text",
            date = null,
            amount = Double.NaN,
            todos = emptyList(),
            unsure = emptyList()
        )
        val result = reading.toPhotoResult(null) as PhotoResult.Read
        assertNull(result.draft.amount)
    }

    @Test
    fun amountNull_staysNull() {
        val reading = RawPhotoReading(
            readable = true,
            kind = "BILL",
            title = "Test",
            text = "Text",
            date = null,
            amount = null,
            todos = emptyList(),
            unsure = emptyList()
        )
        val result = reading.toPhotoResult(null) as PhotoResult.Read
        assertNull(result.draft.amount)
    }

    @Test
    fun blankTitle_becomesUntitled() {
        val reading = RawPhotoReading(
            readable = true,
            kind = "BILL",
            title = "   ",
            text = "Text",
            date = null,
            amount = null,
            todos = emptyList(),
            unsure = emptyList()
        )
        val result = reading.toPhotoResult(null) as PhotoResult.Read
        assertEquals("Untitled", result.draft.title)
    }

    @Test
    fun unknownKind_receipt_becomesOther() {
        val reading = RawPhotoReading(
            readable = true,
            kind = "receipt",
            title = "Test",
            text = "Text",
            date = null,
            amount = null,
            todos = emptyList(),
            unsure = emptyList()
        )
        val result = reading.toPhotoResult(null) as PhotoResult.Read
        assertEquals(NoteKind.OTHER, result.draft.kind)
    }

    @Test
    fun todos_blanksRemovedAndTrimmed() {
        val reading = RawPhotoReading(
            readable = true,
            kind = "BILL",
            title = "Test",
            text = "Text",
            date = null,
            amount = null,
            todos = listOf("  Buy milk  ", "", "   ", "Call mom"),
            unsure = emptyList()
        )
        val result = reading.toPhotoResult(null) as PhotoResult.Read
        assertEquals(listOf("Buy milk", "Call mom"), result.draft.todos)
    }

    @Test
    fun unsure_blanksRemovedAndTrimmed() {
        val reading = RawPhotoReading(
            readable = true,
            kind = "BILL",
            title = "Test",
            text = "Text",
            date = null,
            amount = null,
            todos = emptyList(),
            unsure = listOf("  unclear date  ", "", "   ", "bad amount")
        )
        val result = reading.toPhotoResult(null) as PhotoResult.Read
        assertEquals(listOf("unclear date", "bad amount"), result.unsure)
    }

    @Test
    fun photoPath_isPassedThrough() {
        val reading = RawPhotoReading(
            readable = true,
            kind = "BILL",
            title = "Test",
            text = "Text",
            date = null,
            amount = null,
            todos = emptyList(),
            unsure = emptyList()
        )
        val result = reading.toPhotoResult("photos/test.jpg") as PhotoResult.Read
        assertEquals("photos/test.jpg", result.draft.photoPath)
    }

    @Test
    fun toNote_setsCreatedAt() {
        val draft = NoteDraft(
            kind = NoteKind.BILL,
            title = "Title",
            text = "Text",
            date = null,
            amount = null,
            todos = emptyList(),
            photoPath = null
        )
        val instant = Instant.parse("2026-12-18T10:15:30Z")
        val note = draft.toNote(instant)
        assertEquals(instant, note.createdAt)
        assertEquals(NoteKind.BILL, note.kind)
        assertEquals("Title", note.title)
    }

    @Test
    fun promptText_containsTodayDate_2026_12_15() {
        val date = LocalDate.of(2026, 12, 15)
        val text = PhotoPrompt.userText(date)
        assertEquals("Today is 2026-12-15. Turn this photo into a note.", text)
    }
}
