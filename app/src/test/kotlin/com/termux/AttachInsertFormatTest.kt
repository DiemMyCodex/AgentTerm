package com.termux

import com.termux.state.Agent
import com.termux.ui.attach.AttachInsertFormat
import org.junit.Assert.assertEquals
import org.junit.Test

class AttachInsertFormatTest {
    private val samplePath = "/data/data/com.aiterm/files/home/.cache/agent-attachments/1/shot.png"

    @Test
    fun rawPathFormatForAllAgents() {
        assertEquals("$samplePath ", AttachInsertFormat.format(Agent.OpenCode, samplePath, AttachInsertFormat.Mode.RawPath))
        assertEquals("$samplePath ", AttachInsertFormat.format(Agent.ClaudeCode, samplePath, AttachInsertFormat.Mode.RawPath))
        assertEquals("$samplePath ", AttachInsertFormat.format(Agent.Agy, samplePath, AttachInsertFormat.Mode.RawPath))
        assertEquals("$samplePath ", AttachInsertFormat.format(Agent.Codex, samplePath, AttachInsertFormat.Mode.RawPath))
        assertEquals("$samplePath ", AttachInsertFormat.format(Agent.Shell, samplePath, AttachInsertFormat.Mode.RawPath))
    }

    @Test
    fun agentAwareFormatForAllAgents() {
        assertEquals("@$samplePath ", AttachInsertFormat.format(Agent.OpenCode, samplePath, AttachInsertFormat.Mode.AgentAware))
        assertEquals("$samplePath ", AttachInsertFormat.format(Agent.ClaudeCode, samplePath, AttachInsertFormat.Mode.AgentAware))
        assertEquals("$samplePath ", AttachInsertFormat.format(Agent.Agy, samplePath, AttachInsertFormat.Mode.AgentAware))
        assertEquals("$samplePath ", AttachInsertFormat.format(Agent.Codex, samplePath, AttachInsertFormat.Mode.AgentAware))
        assertEquals("$samplePath ", AttachInsertFormat.format(Agent.Shell, samplePath, AttachInsertFormat.Mode.AgentAware))
    }
}
