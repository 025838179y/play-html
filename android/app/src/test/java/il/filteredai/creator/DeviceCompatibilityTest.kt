package il.filteredai.creator

import org.junit.Assert.assertEquals
import org.junit.Test

class DeviceCompatibilityTest {
    private fun snapshot(abis: List<String>, ramMb: Long) = DeviceSnapshot(
        manufacturer = "Test",
        model = "Device",
        soc = "Test SoC",
        androidVersion = "15",
        supportedAbis = abis,
        totalRamMb = ramMb,
        availableRamMb = 1024,
        appMemoryClassMb = 256,
        cpuCores = 8
    )

    @Test
    fun arm64WithEnoughRamStillRequiresRealModelValidation() {
        val device = snapshot(listOf("arm64-v8a"), 6144)
        assertEquals(true, device.hasArm64)
        assertEquals(
            "זוהתה סביבת ARM64. אפשר להמשיך לבדיקת מנוע CPU, אך התאמה ומהירות ייקבעו רק לאחר הרצה עם מודל אמיתי.",
            DeviceCompatibility.cpuEngineNote(device)
        )
    }

    @Test
    fun nonArm64DeviceIsRejectedForCandidateEngine() {
        val device = snapshot(listOf("armeabi-v7a"), 6144)
        assertEquals(false, device.hasArm64)
        assertEquals(
            "לא זוהתה תמיכת ARM64. מנוע ה-CPU שנבחן אינו מתאים למכשיר זה.",
            DeviceCompatibility.cpuEngineNote(device)
        )
    }

    @Test
    fun lowMemoryArm64DeviceGetsConservativeWarning() {
        val device = snapshot(listOf("arm64-v8a"), 3072)
        assertEquals(
            "זוהתה סביבת ARM64, אך זיכרון המכשיר נמוך מהיעד הראשוני. נדרשת בחירת מודל קטן במיוחד ובדיקת עומס.",
            DeviceCompatibility.cpuEngineNote(device)
        )
    }
}
