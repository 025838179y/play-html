package il.filteredai.creator

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelPackManifestRulesTest {
    @Test
    fun acceptsSafeRelativePaths() {
        assertTrue(ModelPackManifestRules.isSafeRelativePath("generator/model.gguf"))
        assertTrue(ModelPackManifestRules.isSafeRelativePath("safety/preprocess.json"))
    }

    @Test
    fun rejectsAbsoluteAndTraversalPaths() {
        assertFalse(ModelPackManifestRules.isSafeRelativePath("/storage/emulated/0/model.gguf"))
        assertFalse(ModelPackManifestRules.isSafeRelativePath("../outside/model.gguf"))
        assertFalse(ModelPackManifestRules.isSafeRelativePath("safety/../../outside.onnx"))
        assertFalse(ModelPackManifestRules.isSafeRelativePath("generator\\\\model.gguf"))
    }

    @Test
    fun requiresBothGeneratorAndSafetyManifest() {
        val valid = listOf("generator/model.gguf", "safety/manifest.json")
        assertTrue(ModelPackManifestRules.hasMandatoryFiles(valid, "generator/model.gguf", "safety/manifest.json"))
        assertFalse(ModelPackManifestRules.hasMandatoryFiles(valid, "generator/model.gguf", "safety/missing.json"))
        assertFalse(ModelPackManifestRules.hasMandatoryFiles(valid, "safety/model.gguf", "generator/manifest.json"))
    }

    @Test
    fun enforcesTwentyGibibyteLimit() {
        assertTrue(ModelPackManifestRules.withinSizeLimit(20L * 1024L * 1024L * 1024L))
        assertFalse(ModelPackManifestRules.withinSizeLimit(20L * 1024L * 1024L * 1024L + 1L))
        assertFalse(ModelPackManifestRules.withinSizeLimit(-1L))
    }
}
