package com.eterocell.rhythhaus.onboarding

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Asserts that the onboarding feature owns its catalog in both locales.
 *
 * The catalog is located from the repository root (found by walking up to
 * `settings.gradle.kts`) rather than from the process working directory, which
 * is not guaranteed to be this module.
 */
class OnboardingResourceOwnershipJvmTest {
    @Test
    fun englishAndChineseResourcesAreOwnedByOnboarding() {
        val english = resourceCatalog("values/strings.xml")
        val chinese = resourceCatalog("values-zh/strings.xml")
        val englishNames = stringNames(english)
        val chineseNames = stringNames(chinese)
        assertTrue(
            englishNames.isNotEmpty(),
            "onboarding EN catalog declares no strings: ${english.absolutePath}")
        assertTrue(
            chineseNames.isNotEmpty(),
            "onboarding ZH catalog declares no strings: ${chinese.absolutePath}")
        assertEquals(
            englishNames,
            chineseNames,
            "onboarding EN/ZH catalogs must declare the same string names " +
                "(${english.absolutePath} vs ${chinese.absolutePath})")
    }

    private fun stringNames(catalog: File): Set<String> =
        Regex("""<string\s+name="([^"]+)"""")
            .findAll(catalog.readText())
            .map { it.groupValues[1] }
            .toSet()

    private fun resourceCatalog(relativePath: String): File {
        var dir: File? = File(System.getProperty("user.dir")).absoluteFile
        while (dir != null && !File(dir, "settings.gradle.kts").exists()) {
            dir = dir.parentFile
        }
        val root = checkNotNull(dir) { "repository root not found" }
        return File(
                root,
                "feature/onboarding/src/commonMain/composeResources/$relativePath",
            )
            .also {
                assertTrue(
                    it.isFile,
                    "missing onboarding resource catalog: ${it.absolutePath}")
            }
    }
}
