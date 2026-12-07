package com.termux

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class EmojiLintTest {
    private val emojiRegex = Regex(
        "[\\x{1F300}-\\x{1FAFF}\\x{2600}-\\x{26FF}\\x{2700}-\\x{27BF}]"
    )

    @Test
    fun zeroEmojisInSourceAndStringsAndFilenames() {
        val projectAppDir = locateAppMainDir()
        val kotlinDir = File(projectAppDir, "kotlin")
        val stringsFile = File(projectAppDir, "res/values/strings.xml")

        val violations = mutableListOf<String>()

        if (kotlinDir.exists()) {
            kotlinDir.walkTopDown().filter { it.isFile && it.extension == "kt" }.forEach { file ->
                if (emojiRegex.containsMatchIn(file.name)) {
                    violations += "Emoji in filename: ${file.name}"
                }
                val content = file.readText()
                if (emojiRegex.containsMatchIn(content)) {
                    violations += "Emoji in Kotlin source: ${file.relativeTo(projectAppDir)}"
                }
                val lineCount = content.lines().size
                if (lineCount > 300) {
                    violations += "File exceeds 300 lines ($lineCount): ${file.relativeTo(projectAppDir)}"
                }
            }
        }

        if (stringsFile.exists() && emojiRegex.containsMatchIn(stringsFile.readText())) {
            violations += "Emoji found in res/values/strings.xml"
        }

        assertTrue(violations.joinToString("\n"), violations.isEmpty())
    }

    private fun locateAppMainDir(): File {
        val direct = File("src/main")
        if (direct.exists()) return direct
        return File("app/src/main")
    }
}
