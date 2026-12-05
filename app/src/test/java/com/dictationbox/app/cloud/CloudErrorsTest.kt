package com.dictationbox.app.cloud

import org.junit.Assert.assertEquals
import org.junit.Test

class CloudErrorsTest {

    @Test fun `gemini invalid key is a rejected key`() =
        assertEquals(CloudFailure.KEY_REJECTED, CloudErrors.classifyGemini(400, """{"error":{"status":"INVALID_ARGUMENT","details":[{"reason":"API_KEY_INVALID"}]}}"""))

    @Test fun `gemini 403 is a rejected key`() =
        assertEquals(CloudFailure.KEY_REJECTED, CloudErrors.classifyGemini(403, "PERMISSION_DENIED"))

    @Test fun `gemini other 400 is not blamed on the key`() =
        assertEquals(CloudFailure.OTHER, CloudErrors.classifyGemini(400, """{"error":{"message":"Request payload size exceeds the limit"}}"""))

    @Test fun `gemini 429 is quota`() =
        assertEquals(CloudFailure.QUOTA, CloudErrors.classifyGemini(429, ""))
}
