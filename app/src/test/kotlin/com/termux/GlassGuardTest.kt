package com.termux

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class GlassGuardTest {
    private val forbiddenComposeTokens = listOf(
        "Modifier.blur",
        ".blur(",
        "RenderEffect",
        "RuntimeShader",
        "AGSL"
    )

    private val windowBlurTokens = listOf(
        "setBackgroundBlurRadius",
        "blurBehindRadius"
    )

    private val windowBlurAllowlist = setOf("GlassWindowBlur.kt")

    @Test
    fun noForbiddenBlurOrShaderTokensOutsideAllowlist() {
        val kotlinDir = File(locateAppMainDir(), "kotlin")
        val violations = mutableListOf<String>()

        kotlinDir.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .forEach { file -> collectViolations(file, file.relativeTo(kotlinDir).path, violations) }

        assertTrue(violations.joinToString("\n"), violations.isEmpty())
    }

    private fun collectViolations(file: File, rel: String, violations: MutableList<String>) {
        val text = file.readText()
        forbiddenComposeTokens
            .filter { text.contains(it) }
            .forEach { violations += "Forbidden glass token '$it' in $rel" }

        if (file.name !in windowBlurAllowlist) {
            windowBlurTokens
                .filter { text.contains(it) }
                .forEach { violations += "Window blur token '$it' outside allowlist in $rel" }
        }
    }

    private fun locateAppMainDir(): File {
        val direct = File("src/main")
        if (direct.exists()) return direct
        return File("app/src/main")
    }
}
