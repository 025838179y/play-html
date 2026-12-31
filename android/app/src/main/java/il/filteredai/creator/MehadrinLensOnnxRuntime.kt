package il.filteredai.creator

import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import java.io.File

/**
 * Structural ONNX compatibility probe.
 *
 * This opens the model with the Android ONNX Runtime CPU provider and reports
 * tensor contracts. It intentionally does not make image-safety decisions.
 */
data class OnnxModelInspection(
    val loaded: Boolean,
    val fileName: String,
    val inputs: List<String> = emptyList(),
    val outputs: List<String> = emptyList(),
    val detail: String
)

class MehadrinLensOnnxRuntime {
    fun inspect(modelFile: File): OnnxModelInspection {
        if (!modelFile.isFile || modelFile.length() <= 0L) {
            return OnnxModelInspection(false, modelFile.name, detail = "קובץ ONNX חסר או ריק.")
        }

        val options = OrtSession.SessionOptions()
        return try {
            // Conservative CPU settings for low-memory Android devices.
            options.setIntraOpNumThreads(2)
            options.setInterOpNumThreads(1)
            val environment = OrtEnvironment.getEnvironment()
            val session = environment.createSession(modelFile.absolutePath, options)
            try {
                val inputs = session.inputInfo.map { (name, node) -> "$name: ${node.info}" }
                val outputs = session.outputInfo.map { (name, node) -> "$name: ${node.info}" }
                OnnxModelInspection(
                    loaded = inputs.isNotEmpty() && outputs.isNotEmpty(),
                    fileName = modelFile.name,
                    inputs = inputs,
                    outputs = outputs,
                    detail = if (inputs.isNotEmpty() && outputs.isNotEmpty()) {
                        "נטען בהצלחה. נחשפו חוזי הקלט והפלט; עדיין לא בוצעה הרצת תמונה או בדיקת דיוק."
                    } else {
                        "המודל נפתח אך לא נמצאו קלטים או פלטים."
                    }
                )
            } finally {
                session.close()
            }
        } catch (error: Exception) {
            OnnxModelInspection(
                loaded = false,
                fileName = modelFile.name,
                detail = "טעינת ONNX נכשלה: ${error.javaClass.simpleName}: ${error.message.orEmpty().take(160)}"
            )
        } finally {
            options.close()
        }
    }

    fun inspectDocumentedPair(files: Map<String, File>): List<OnnxModelInspection> =
        documentedLegacyModelFiles.map { name ->
            val file = files[name]
            if (file == null) {
                OnnxModelInspection(false, name, detail = "הקובץ לא הוכן לבדיקה.")
            } else {
                inspect(file)
            }
        }

    companion object {
        val documentedLegacyModelFiles = listOf("det_500m.onnx", "genderage.onnx")
    }
}
