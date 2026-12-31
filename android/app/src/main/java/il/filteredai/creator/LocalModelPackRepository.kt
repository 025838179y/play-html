package il.filteredai.creator

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import org.json.JSONObject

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
