package il.filteredai.creator

/**
 * Fail-closed gate. It deliberately rejects every image until the complete,
 * licensed Mehadrin Lens preprocessing + inference + postprocessing pipeline
 * has been integrated and validated on Android.
 */
class FilterGate {
    data class Decision(val approved: Boolean, val reason: String)

    fun inspect(bytes: ByteArray): Decision =
        Decision(false, "מנוע הסינון המאומת עדיין אינו מותקן. התמונה לא אושרה.")
}
