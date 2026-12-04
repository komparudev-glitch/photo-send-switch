package app.photosendswitch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RulesTest {
    private fun at(time: String) = Rules.timeFromName("20261204_$time.jpg")!!

    @Test
    fun onlyPhotosTakenWhileOnAreSent() {
        val spans = listOf(
            Rules.Span(at("100000"), at("110000")),
            Rules.Span(at("120000"), null),
        )
        assertTrue(Rules.takenWhileOn(at("103000"), spans))
        assertFalse(Rules.takenWhileOn(at("113000"), spans))
        assertTrue(Rules.takenWhileOn(at("123000"), spans))
        assertFalse(Rules.takenWhileOn(at("095959"), spans))
        assertFalse(Rules.takenWhileOn(at("103000"), emptyList()))
    }

    @Test
    fun exifTimeUsesItsOffset() {
        val tokyo = Rules.timeFromExif("2026:12:04 15:30:12", "+09:00")!!
        val utc = Rules.timeFromExif("2026:12:04 06:30:12", "+00:00")!!
        assertEquals(utc, tokyo)
        assertNull(Rules.timeFromExif(null, "+09:00"))
        assertNull(Rules.timeFromExif("0000:00:00 00:00:00", null))
    }

    @Test
    fun readsNameAndRejectsOthers() {
        assertEquals(at("153012"), Rules.timeFromName("20261204_153012(1).jpg"))
        assertNull(Rules.timeFromName("IMG_0001.jpg"))
        assertTrue(Rules.isPhoto("a.HEIC"))
        assertFalse(Rules.isPhoto("a.mp4"))
        assertFalse(Rules.isPhoto(".pending-1.jpg"))
    }

    @Test
    fun copiesAreKeptUnlessRetentionIsChosen() {
        val start = 1_000L
        assertFalse(Rules.expired(start, start + 100 * Rules.DAY_MILLIS, 0))
        assertFalse(Rules.expired(0L, 100 * Rules.DAY_MILLIS, 1))
        assertFalse(Rules.expired(start, start + Rules.DAY_MILLIS - 1, 1))
        assertTrue(Rules.expired(start, start + Rules.DAY_MILLIS, 1))
        assertFalse(Rules.expired(start, start + Rules.DAY_MILLIS, 7))
    }
}
