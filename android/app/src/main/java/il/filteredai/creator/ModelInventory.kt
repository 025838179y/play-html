package il.filteredai.creator

import android.content.Context

data class ComponentStatus(val name: String, val installed: Boolean, val detail: String)

class ModelInventory(private val context: Context) {
    fun inspect(): List<ComponentStatus> = listOf(
        ComponentStatus(
            "ONNX Runtime Android",
            true,
            "ספריית ההרצה המקומית משולבת באפליקציה; טעינת מודלים עדיין דורשת קובצי ONNX תואמים."
        ),
        ComponentStatus(
            "מהדרין Lens — SCRFD",
            assetExists("safety/det_500m.onnx"),
            "מודל זיהוי הפנים det_500m.onnx שצוין בפרסום. נדרשים גם עיבוד תמונה ופענוח תיבות זיהוי תואמים."
        ),
        ComponentStatus(
            "מהדרין Lens — GenderAge",
            assetExists("safety/genderage.onnx"),
            "מודל הסיווג genderage.onnx שצוין בפרסום. נדרש לשחזר את חוזה הקלט/פלט ואת כללי ההחלטה המקוריים."
        ),
        ComponentStatus(
            "מודלי גרסה 6 — FairFace + YuNet",
            false,
            "הפרסום מציין את משפחות המודלים, אך שמות הקבצים, גרסאותיהם וחוזי הקלט/פלט לא אומתו."
        ),
        ComponentStatus(
            "מנוע יצירת תמונות",
            assetExists("generator/model.gguf"),
            "נדרש מודל diffusion מקומי ומנוע ARM64 משולב."
        ),
        ComponentStatus(
            "תרגום עברית",
            assetExists("translation/model.onnx"),
            "נדרש מודל תרגום מקומי לעברית."
        )
    )

    private fun assetExists(path: String): Boolean = try {
        context.assets.open(path).use { true }
    } catch (_: Exception) {
        false
    }
}
