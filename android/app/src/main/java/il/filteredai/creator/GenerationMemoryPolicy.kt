package il.filteredai.creator

/**
 * Admission control for model runtimes.
 *
 * The 2.5 GiB limit is a configured ceiling for AI working memory, not a claim
 * that Android can enforce a hard process-RSS limit. Runtime adapters must
 * report a conservative peak-memory estimate before loading a model.
 */
object GenerationMemoryPolicy {
    const val MAX_AI_WORKING_SET_BYTES: Long = 2_684_354_560L // 2.5 GiB
    const val SYSTEM_RESERVE_BYTES: Long = 402_653_184L // 384 MiB

    data class Decision(val allowed: Boolean, val reason: String)

    fun check(estimatedPeakBytes: Long, availableBytes: Long): Decision {
        if (estimatedPeakBytes <= 0L || availableBytes <= 0L) {
            return Decision(false, "נתוני הזיכרון של המודל או המכשיר אינם תקינים.")
        }
        if (estimatedPeakBytes > MAX_AI_WORKING_SET_BYTES) {
            return Decision(false, "המודל חורג ממגבלת 2.5GB לזיכרון AI.")
        }
        if (estimatedPeakBytes > availableBytes - SYSTEM_RESERVE_BYTES) {
            return Decision(false, "אין מספיק זיכרון פנוי תוך שמירת מקום למערכת.")
        }
        return Decision(true, "המודל עומד בתקציב הזיכרון המוגדר.")
    }
}
