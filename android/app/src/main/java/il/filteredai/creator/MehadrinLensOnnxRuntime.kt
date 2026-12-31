package il.filteredai.creator

import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import java.io.File

/**
 * Loads ONNX files with the same native ONNX Runtime used by Android.
 *
 * This is deliberately a compatibility probe, not a content decision engine:
 * successful session creation does not prove that model preprocessing,
 * postprocessing, thresholds, or policy match Mehadrin Lens.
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
            return OnnxModelInspection(
                loaded = false,
                fileName = modelFile.name,
                detail = "קובץ ONNX חסר או ריק."
            )
        }

        return try {
            val environment = OrtEnvironment.getEnvironment()
            val options = OrtSession.SessionOptions()
            val session = environment.createSession(modelFile.absolutePath, options)
            try {
                val inputs = session.inputInfo.map { (name, node) ->
                    "$name: ${node.info}"
                }
                val outputs = session.outputInfo.map { (name, node) ->
                    "$name: ${node.info}"
                }
                OnnxModelInspection(
                    loaded = inputs.isNotEmpty() && outputs.isNotEmpty(),
                    fileName = modelFile.name,
                    inputs = inputs,
                    outputs = outputs,
                    detail = if (inputs.isNotEmpty() && outputs.isNotEmpty()) {
                        "המודל נטען ב-ONNX Runtime. נדרש עדיין לחבר preprocessing ו-postprocessing תואמים ולבדוק תוצאות."
                    } else {
                        "המודל נטען אך לא נמצאו קלטים או פלטים תקינים."
                    }
                )
            } finally {
                session.close()
                options.close()
            }
        } catch (error: Exception) {
            OnnxModelInspection(
                loaded = false,
                fileName = modelFile.name,
                detail = "טעינת ONNX נכשלה: ${error.javaClass.simpleName}"
            )
        }
    }

    companion object {
        /**
         * Model names documented in the public Mehadrin Lens thread.
         * The v6.0.0 post describes a newer FairFace + YuNet model pair;
         * their exact Android-ready filenames and tensor contracts must
         * be confirmed from the published package before enabling them.
         */
        val documentedLegacyModelFiles = listOf("det_500m.onnx", "genderage.onnx")
    }
}
