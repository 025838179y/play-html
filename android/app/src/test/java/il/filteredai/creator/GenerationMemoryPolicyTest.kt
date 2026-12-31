package il.filteredai.creator

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GenerationMemoryPolicyTest {
    @Test
    fun acceptsModelWithinLimitAndAvailableBudget() {
        val result = GenerationMemoryPolicy.check(
            estimatedPeakBytes = 1_500_000_000L,
            availableBytes = 3_000_000_000L
        )
        assertTrue(result.allowed)
    }

    @Test
    fun rejectsModelAboveConfiguredLimit() {
        val result = GenerationMemoryPolicy.check(
            estimatedPeakBytes = GenerationMemoryPolicy.MAX_AI_WORKING_SET_BYTES + 1,
            availableBytes = 8_000_000_000L
        )
        assertFalse(result.allowed)
    }

    @Test
    fun reservesMemoryForTheOperatingSystem() {
        val result = GenerationMemoryPolicy.check(
            estimatedPeakBytes = 1_000_000_000L,
            availableBytes = 1_200_000_000L
        )
        assertFalse(result.allowed)
    }

    @Test
    fun rejectsInvalidMemoryEstimates() {
        assertFalse(GenerationMemoryPolicy.check(0L, 2_000_000_000L).allowed)
        assertFalse(GenerationMemoryPolicy.check(100L, 0L).allowed)
    }
}
