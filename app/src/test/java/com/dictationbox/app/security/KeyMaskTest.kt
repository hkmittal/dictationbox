package com.dictationbox.app.security

import org.junit.Assert.assertEquals
import org.junit.Test

class KeyMaskTest {

    @Test fun `long key shows first 3 and last 4 with length`() =
        assertEquals("AQ.…WXYZ · 20 chars", KeyMask.mask("AQ.abcdefghijklmWXYZ"))

    @Test fun `short key is fully hidden`() =
        assertEquals("•••• · 6 chars", KeyMask.mask("abc123"))
}
