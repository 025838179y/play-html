package il.filteredai.creator

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineGenerationPipelineTest {
    @Test
    fun approvedImageIsReturnedOnlyAfterApproval() {
        val bytes = byteArrayOf(1, 2, 3)
        var filterCalled = false
        val pipeline = OfflineGenerationPipeline(
            PromptTranslator { "translated: $it" },
            ImageGenerationEngine { prompt ->
                assertEquals("translated: ציור נוף", prompt)
                bytes
            },
            ImageSafetyFilter {
                filterCalled = true
                FilterGate.Decision(true, "approved")
            }
        )

        val result = pipeline.generate("ציור נוף")

        assertTrue(filterCalled)
        assertTrue(result is GenerationOutcome.Approved)
        assertArrayEquals(bytes, (result as GenerationOutcome.Approved).image)
    }

    @Test
    fun rejectedImageIsErasedAndNeverReturned() {
        val bytes = byteArrayOf(9, 8, 7)
        val pipeline = OfflineGenerationPipeline(
            PromptTranslator { it },
            ImageGenerationEngine { bytes },
            ImageSafetyFilter { FilterGate.Decision(false, "blocked") }
        )

        val result = pipeline.generate("תיאור")

        assertEquals(GenerationOutcome.Blocked("blocked"), result)
        assertArrayEquals(byteArrayOf(0, 0, 0), bytes)
    }

    @Test
    fun blankPromptDoesNotCallGenerator() {
        var generatorCalled = false
        val pipeline = OfflineGenerationPipeline(
            PromptTranslator { it },
            ImageGenerationEngine {
                generatorCalled = true
                byteArrayOf(1)
            },
            ImageSafetyFilter { FilterGate.Decision(true, "ok") }
        )

        val result = pipeline.generate("   ")

        assertTrue(result is GenerationOutcome.Failed)
        assertTrue(!generatorCalled)
    }

    @Test
    fun filterFailureDoesNotLeakGeneratedImage() {
        val bytes = byteArrayOf(4, 5)
        val pipeline = OfflineGenerationPipeline(
            PromptTranslator { it },
            ImageGenerationEngine { bytes },
            ImageSafetyFilter { throw IllegalStateException("model unavailable") }
        )

        val result = pipeline.generate("תיאור")

        assertTrue(result is GenerationOutcome.Failed)
        assertArrayEquals(byteArrayOf(0, 0), bytes)
    }
}
