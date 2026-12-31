package il.filteredai.creator

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import org.json.JSONObject
import java.io.File

data class OnnxModelFilesResult(
    val files: Map<String, File>,
    val detail: String
)

data class ModelPackInspection(
    val valid: Boolean,
    val title: String,
    val detail: String,
    val modelBytes: Long = 0L,
    val requiredFilesFound: Int = 0,
    val requiredFilesTotal: Int = 0
)

class LocalModelPackRepository(private val context: Context) {
    private val preferences = context.getSharedPreferences("local_model_pack", Context.MODE_PRIVATE)

    fun saveTree(uri: Uri) {
        preferences.edit().putString(KEY_TREE_URI, uri.toString()).apply()
    }

    fun inspectSaved(): ModelPackInspection {
        val value = preferences.getString(KEY_TREE_URI, null)
            ?: return ModelPackInspection(false, "לא נבחרה חבילת מודלים", "בחר תיקייה מקומית שמכילה model-pack.json.")
        return inspect(Uri.parse(value))
    }


    /**
     * Stages only the two documented Lens model filenames into private cache.
     * A successful copy is not proof of model correctness or filter accuracy.
     */
    fun stageDocumentedLensModels(): OnnxModelFilesResult {
        val value = preferences.getString(KEY_TREE_URI, null)
            ?: return OnnxModelFilesResult(emptyMap(), "לא נבחרה תיקיית מודלים.")
        val root = DocumentFile.fromTreeUri(context, Uri.parse(value))
            ?: return OnnxModelFilesResult(emptyMap(), "לא ניתן לפתוח את תיקיית המודלים.")
        val safety = root.findFile("safety")?.takeIf { it.isDirectory }
            ?: return OnnxModelFilesResult(emptyMap(), "לא נמצאה תיקיית safety בחבילה.")

        val staged = linkedMapOf<String, File>()
        for (name in listOf("det_500m.onnx", "genderage.onnx")) {
            val source = safety.findFile(name)
                ?: return OnnxModelFilesResult(emptyMap(), "הקובץ $name חסר בתיקיית safety.")
            if (!source.isFile || source.length() !in 1..MAX_ONNX_FILE_BYTES) {
                return OnnxModelFilesResult(emptyMap(), "הקובץ $name ריק או חורג ממגבלת הגודל.")
            }
            val target = File(File(context.cacheDir, "lens-onnx"), name)
            try {
                target.parentFile?.mkdirs()
                val input = context.contentResolver.openInputStream(source.uri)
                    ?: return OnnxModelFilesResult(emptyMap(), "לא ניתן לקרוא את הקובץ $name.")
                input.use { stream ->
                    target.outputStream().buffered().use { output ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        var total = 0L
                        while (true) {
                            val count = stream.read(buffer)
                            if (count < 0) break
                            total += count
                            if (total > MAX_ONNX_FILE_BYTES) {
                                target.delete()
                                return OnnxModelFilesResult(emptyMap(), "הקובץ $name גדול מהמותר.")
                            }
                            output.write(buffer, 0, count)
                        }
                    }
                }
                if (!target.isFile || target.length() <= 0L) {
                    target.delete()
                    return OnnxModelFilesResult(emptyMap(), "העתקת $name נכשלה.")
                }
                staged[name] = target
            } catch (_: Exception) {
                target.delete()
                return OnnxModelFilesResult(emptyMap(), "שגיאה בהעתקת $name.")
            }
        }
        return OnnxModelFilesResult(staged, "שני הקבצים הועתקו לאחסון הפרטי. ניתן לבדוק טעינה מבנית.")
    }


    /**
     * Copies the published legacy Mehadrin Lens ONNX files from APK assets.
     * Expected asset paths: models/safety/<filename>.
     */
    fun stageBundledLensModels(): OnnxModelFilesResult {
        val staged = linkedMapOf<String, File>()
        val names = listOf("det_500m.onnx", "genderage.onnx")
        return try {
            val assetNames = context.assets.list("models/safety")?.toSet().orEmpty()
            for (name in names) {
                if (name !in assetNames) {
                    return OnnxModelFilesResult(emptyMap(), "המודל $name עדיין לא נארז בתוך ה-APK.")
                }
                val target = File(File(context.cacheDir, "lens-onnx"), name)
                target.parentFile?.mkdirs()
                context.assets.open("models/safety/$name").use { input ->
                    target.outputStream().buffered().use { output ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        var total = 0L
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            total += count
                            if (total > MAX_ONNX_FILE_BYTES) {
                                target.delete()
                                return OnnxModelFilesResult(emptyMap(), "המודל $name חורג ממגבלת הגודל.")
                            }
                            output.write(buffer, 0, count)
                        }
                    }
                }
                if (!target.isFile || target.length() <= 0L) {
                    target.delete()
                    return OnnxModelFilesResult(emptyMap(), "המודל $name ריק או שלא הועתק.")
                }
                staged[name] = target
            }
            OnnxModelFilesResult(staged, "מודלי ONNX הועתקו מתוך ה-APK לאחסון הפרטי.")
        } catch (error: Exception) {
            OnnxModelFilesResult(emptyMap(), "לא ניתן לקרוא את המודלים המובנים: ${error.message ?: "שגיאה לא ידועה"}.")
        }
    }

    fun inspect(treeUri: Uri): ModelPackInspection {
        val root = DocumentFile.fromTreeUri(context, treeUri)
            ?: return invalid("לא ניתן לפתוח את התיקייה שנבחרה.")
        if (!root.isDirectory) return invalid("הפריט שנבחר אינו תיקייה.")

        val manifestFile = root.findFile("model-pack.json")
            ?: return invalid("לא נמצא model-pack.json בתיקייה.")
        if (!manifestFile.isFile || manifestFile.length() !in 1..MAX_MANIFEST_BYTES) {
            return invalid("קובץ manifest חסר או גדול מהגודל המותר.")
        }

        return try {
            val json = context.contentResolver.openInputStream(manifestFile.uri)?.bufferedReader()?.use { it.readText() }
                ?: return invalid("לא ניתן לקרוא את קובץ manifest.")
            val manifest = JSONObject(json)
            if (manifest.optInt("schema_version", -1) != 1) {
                return invalid("גרסת מבנה החבילה אינה נתמכת.")
            }

            val title = manifest.optString("display_name", "חבילת מודלים מקומית")
            val modelPath = manifest.optString("generator_model", "")
            val safetyPath = manifest.optString("safety_manifest", "")
            val required = manifest.optJSONArray("required_files")
                ?: return invalid("חסרה רשימת required_files.")

            if (!modelPath.startsWith("generator/") || !safetyPath.startsWith("safety/")) {
                return invalid("נתיבי מנוע היצירה והסינון אינם תקינים.")
            }

            val requiredPaths = (0 until required.length()).map { required.optString(it, "") }
            if (requiredPaths.any { !ModelPackManifestRules.isSafeRelativePath(it) } ||
                !ModelPackManifestRules.hasMandatoryFiles(requiredPaths, modelPath, safetyPath)) {
                return invalid("רשימת הקבצים מכילה נתיב לא תקין או חסרים בה רכיבי חובה.")
            }

            var totalBytes = 0L
            var found = 0
            for (path in requiredPaths.distinct()) {
                val file = findRelativeFile(root, path) ?: continue
                if (!file.isFile || file.length() <= 0L) continue
                totalBytes += file.length()
                found++
            }

            if (found != requiredPaths.distinct().size) {
                return ModelPackInspection(
                    false, title, "נמצאו $found מתוך ${requiredPaths.distinct().size} קבצים נדרשים. החבילה לא אושרה.",
                    totalBytes, found, requiredPaths.distinct().size
                )
            }
            if (!ModelPackManifestRules.withinSizeLimit(totalBytes)) {
                return invalid("החבילה חורגת ממגבלת 20 GiB.", title)
            }

            ModelPackInspection(
                true, title,
                "מבנה החבילה תקין ונמצאו כל הקבצים. זהו אימות מבני בלבד — המודלים עדיין לא נטענים ולא נבדקה איכות הסינון.",
                totalBytes, found, requiredPaths.distinct().size
            )
        } catch (_: Exception) {
            invalid("קובץ manifest פגום או שאינו בפורמט הנתמך.")
        }
    }

    private fun findRelativeFile(root: DocumentFile, path: String): DocumentFile? {
        var current = root
        val parts = path.split('/')
        for ((index, part) in parts.withIndex()) {
            current = current.findFile(part) ?: return null
            if (index < parts.lastIndex && !current.isDirectory) return null
        }
        return current
    }


    private fun invalid(message: String, title: String = "חבילת מודלים לא תקינה") =
        ModelPackInspection(false, title, message)

    companion object {
        private const val KEY_TREE_URI = "tree_uri"
        private const val MAX_MANIFEST_BYTES = 256L * 1024L
        private const val MAX_ONNX_FILE_BYTES = 512L * 1024L * 1024L
    }
}

internal object ModelPackManifestRules {
    private const val MAX_PACK_BYTES = 20L * 1024L * 1024L * 1024L

    fun isSafeRelativePath(path: String): Boolean {
        if (path.isBlank() || path.startsWith("/") || '\\' in path) return false
        val parts = path.split('/')
        return parts.all { it.isNotBlank() && it != "." && it != ".." }
    }

    fun hasMandatoryFiles(paths: List<String>, modelPath: String, safetyPath: String): Boolean =
        modelPath.startsWith("generator/") &&
            safetyPath.startsWith("safety/") &&
            modelPath in paths && safetyPath in paths

    fun withinSizeLimit(totalBytes: Long): Boolean =
        totalBytes >= 0L && totalBytes <= MAX_PACK_BYTES
}
