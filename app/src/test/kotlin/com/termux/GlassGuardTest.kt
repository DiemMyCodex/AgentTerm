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
            .forEach { file ->
                val text = file.readText()
                val rel = file.relativeTo(kotlinDir).path
                forbiddenComposeTokens.forEach { token ->
                    if (text.contains(token)) {
                        violations += "Forbidden glass token '$token' in $rel"
                    }
                }
                if (file.name !in windowBlurAllowlist) {
                    windowBlurTokens.forEach { token ->
                        if (text.contains(token)) {
                            violations += "Window blur token '$token' outside allowlist in $rel"
                        }
                    }
                }
            }

        assertTrue(violations.joinToString("\n"), violations.isEmpty())
    }

    private fun locateAppMainDir(): File {
        val direct = File("src/main")
        if (direct.exists()) return direct
        return File("app/src/main")
    }
}
