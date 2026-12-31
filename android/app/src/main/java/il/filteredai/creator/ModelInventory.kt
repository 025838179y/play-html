package il.filteredai.creator

import android.content.Context

data class ComponentStatus(val name: String, val installed: Boolean, val detail: String)

class ModelInventory(private val context: Context) {
    fun inspect(): List<ComponentStatus> {
        val assets = context.assets.list("")?.toSet().orEmpty()
        return listOf(
            ComponentStatus("מנוע יצירת תמונות", "image-generation" in assets,
                "נדרש מודל diffusion מותאם ARM64 ורכיבי runtime."),
            ComponentStatus("מהדרין Lens v15", "v15_mbv3L_224_dualhead_cal_fp32.onnx" in assets,
                "קובץ המודל לבדו אינו כולל preprocessing ו-postprocessing."),
            ComponentStatus("מהדרין Lens v12", "v12_mbv3L_192_cal_fp32.onnx" in assets,
                "נדרש אימות ממשק הקלט/פלט ודיוק הסינון."),
            ComponentStatus("מהדרין Lens body_clip", "body_clip_visual.onnx" in assets,
                "נדרשים גם prompts, tokenizer ותהליך עיבוד תואם."),
            ComponentStatus("תרגום עברית", "hebrew-translation" in assets,
                "לא משולב עדיין מודל תרגום מקומי.")
        )
    }
}
