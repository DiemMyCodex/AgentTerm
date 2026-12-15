package com.termux

import com.termux.state.VaultRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VaultPolicyTest {

    @Test
    fun validatesHttpAndHttpsUrlsOnly() {
        assertTrue(VaultRepository.isValidHttpUrl("https://api.openai.com"))
        assertTrue(VaultRepository.isValidHttpUrl("http://127.0.0.1:20128/v1"))
        assertFalse(VaultRepository.isValidHttpUrl("ftp://example.com"))
        assertFalse(VaultRepository.isValidHttpUrl("file:///etc/passwd"))
        assertFalse(VaultRepository.isValidHttpUrl("not a url"))
        assertFalse(VaultRepository.isValidHttpUrl(""))
    }

    @Test
    fun detectsLocalEndpointsSafely() {
        assertTrue(VaultRepository.isLocalEndpoint("http://localhost:8080"))
        assertTrue(VaultRepository.isLocalEndpoint("http://127.0.0.1:20128/v1"))
        assertTrue(VaultRepository.isLocalEndpoint("http://192.168.1.50:3000"))
        assertTrue(VaultRepository.isLocalEndpoint("http://10.0.2.2:11434"))
        assertTrue(VaultRepository.isLocalEndpoint("http://172.16.0.10:8000"))
        assertFalse(VaultRepository.isLocalEndpoint("https://api.openai.com"))
        assertFalse(VaultRepository.isLocalEndpoint("https://172.32.0.1"))
    }

    @Test
    fun buildsModelsTestTargetAndRejectsInvalidSchemes() {
        assertEquals(
            "https://api.openai.com/v1/models",
            VaultRepository.buildTestTarget("https://api.openai.com/")
        )
        assertEquals(
            "http://127.0.0.1:20128/v1/models",
            VaultRepository.buildTestTarget("http://127.0.0.1:20128/v1")
        )
        assertNull(VaultRepository.buildTestTarget("ftp://example.com"))
    }

    @Test
    fun masksKeysAndLeavesEmptyKeyBlank() {
        assertEquals("", VaultRepository.maskKey(""))
        assertEquals("", VaultRepository.maskKey("   "))
        assertEquals("••••", VaultRepository.maskKey("short"))
        assertEquals("sk-••••6789", VaultRepository.maskKey("sk-123456789"))
    }
}
