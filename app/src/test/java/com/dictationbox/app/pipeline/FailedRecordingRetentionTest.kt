package com.dictationbox.app.pipeline

import com.dictationbox.app.data.local.FailedRecording
import org.junit.Assert.assertEquals
import org.junit.Test

class FailedRecordingRetentionTest {

    private val now = 100L * FailedRecordingRetention.MAX_AGE_MS
    private fun rec(id: Long, ageMs: Long) =
        FailedRecording(id = id, fileName = "f$id.m4a", language = "en", timestamp = now - ageMs, lastError = "x")

    @Test fun `recent recordings are kept`() =
        assertEquals(emptyList<Long>(), FailedRecordingRetention.idsToDrop(listOf(rec(1, 1000), rec(2, 5000)), now))

    @Test fun `recordings older than 14 days are dropped`() =
        assertEquals(listOf(2L), FailedRecordingRetention.idsToDrop(
            listOf(rec(1, 1000), rec(2, FailedRecordingRetention.MAX_AGE_MS + 1)), now))

    @Test fun `only the newest 25 are kept`() {
        val items = (1L..27L).map { rec(it, it * 1000) } // id 1 newest ... id 27 oldest
        assertEquals(setOf(26L, 27L), FailedRecordingRetention.idsToDrop(items, now).toSet())
    }
}
