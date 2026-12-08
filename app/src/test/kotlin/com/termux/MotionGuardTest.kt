package com.termux

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class MotionGuardTest {
    private val forbiddenMotionTokens = listOf(
        "animateContentSize",
        "AnimatedVisibility",
        "Lottie",
        "Modifier.shadow",
        ".shadow("
    )

    private val rawColorRegex = Regex("""Color\(\s*0x[0-9A-Fa-f]+\s*\)""")

    @Test
    fun noForbiddenMotionApisAndNoRawColorsOutsideTokens() {
        val kotlinDir = File(locateAppMainDir(), "kotlin")
        val violations = mutableListOf<String>()

        kotlinDir.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .forEach { file ->
                val rel = file.relativeTo(kotlinDir).path
                val text = file.readText()
                forbiddenMotionTokens
                    .filter { text.contains(it) }
                    .forEach { violations += "Forbidden motion/shadow API '$it' in $rel" }
                if (file.name != "Tokens.kt" && rawColorRegex.containsMatchIn(text)) {
                    violations += "Raw Color(0x...) outside Tokens.kt in $rel"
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
