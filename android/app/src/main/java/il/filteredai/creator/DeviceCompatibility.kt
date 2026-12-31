package il.filteredai.creator

import android.app.ActivityManager
import android.content.Context
import android.os.Build

data class DeviceSnapshot(
    val manufacturer: String,
    val model: String,
    val soc: String,
    val androidVersion: String,
    val supportedAbis: List<String>,
    val totalRamMb: Long,
    val availableRamMb: Long,
    val appMemoryClassMb: Int,
    val cpuCores: Int
) {
    val hasArm64: Boolean get() = supportedAbis.any { it == "arm64-v8a" }
}

object DeviceCompatibility {
    fun read(context: Context): DeviceSnapshot {
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memory = ActivityManager.MemoryInfo()
        manager.getMemoryInfo(memory)
        val soc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            listOfNotNull(Build.SOC_MANUFACTURER, Build.SOC_MODEL)
                .filter { it.isNotBlank() }.distinct().joinToString(" ")
        } else {
            Build.HARDWARE
        }
        return DeviceSnapshot(
            manufacturer = Build.MANUFACTURER.orEmpty(),
            model = Build.MODEL.orEmpty(),
            soc = soc.ifBlank { "לא זוהה" },
            androidVersion = Build.VERSION.RELEASE.orEmpty(),
            supportedAbis = Build.SUPPORTED_ABIS.toList(),
            totalRamMb = memory.totalMem / (1024L * 1024L),
            availableRamMb = memory.availMem / (1024L * 1024L),
            appMemoryClassMb = manager.memoryClass,
            cpuCores = Runtime.getRuntime().availableProcessors()
        )
    }

    fun cpuEngineNote(device: DeviceSnapshot): String = when {
        !device.hasArm64 ->
            "לא זוהתה תמיכת ARM64. מנוע ה-CPU שנבחן אינו מתאים למכשיר זה."
        device.totalRamMb < 4_000L ->
            "זוהתה סביבת ARM64, אך זיכרון המכשיר נמוך מהיעד הראשוני. נדרשת בחירת מודל קטן במיוחד ובדיקת עומס."
        else ->
            "זוהתה סביבת ARM64. אפשר להמשיך לבדיקת מנוע CPU, אך התאמה ומהירות ייקבעו רק לאחר הרצה עם מודל אמיתי."
    }
}
