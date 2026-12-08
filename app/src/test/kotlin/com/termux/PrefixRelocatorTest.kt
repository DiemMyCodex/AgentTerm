package com.termux

import com.termux.state.PrefixRelocator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class PrefixRelocatorTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun installsHookAndRelocatorInsidePrefix() {
        val prefix = tempFolder.newFolder("usr")
        File(prefix, "bin").mkdirs()

        PrefixRelocator.ensureInstalled(
            prefixPath = prefix.absolutePath,
            cacheBasePath = "${tempFolder.root.absolutePath}/cache"
        )

        val hook = File(prefix, "etc/apt/apt.conf.d/99agentterm-relocate")
        val script = File(prefix, "libexec/agentterm/relocate-debs")
        val marker = File(prefix, "libexec/agentterm/.relocator_v2")
        assertTrue(hook.isFile)
        assertTrue(script.isFile)
        assertTrue(marker.isFile)
        assertTrue(script.canExecute())
        assertTrue(hook.readText().contains("DPkg::Pre-Install-Pkgs"))
        assertTrue(script.readText().contains("NEW='com.aiterm'"))
        assertTrue(script.readText().contains("dpkg-deb --nocheck --root-owner-group"))
        assertEquals("com.termux".length, "com.aiterm".length)
    }
}
