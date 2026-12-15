package com.termux.state

import android.app.Application
import android.net.Uri
import com.termux.ui.attach.AttachmentCopier
import com.termux.ui.attach.CopyResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class AttachmentCoordinator(
    private val app: Application,
    private val homePath: String,
    private val scope: CoroutineScope,
    private val updateSession: (String, (SessionUi) -> SessionUi) -> Unit,
    private val onInsertPath: (sessionId: String, agent: Agent, path: String) -> Unit
) {

    fun cleanupExpired() {
        scope.launch(Dispatchers.IO) {
            AttachmentCopier.cleanupExpired(homePath)
        }
    }

    fun cleanupSession(sessionId: String) {
        scope.launch(Dispatchers.IO) {
            AttachmentCopier.cleanupSession(homePath, sessionId)
        }
    }

    fun attachUri(session: SessionUi, uri: Uri, kind: AttachKind) {
        val attachId = UUID.randomUUID().toString()
        scope.launch {
            val (displayName, _) = withContext(Dispatchers.IO) {
                AttachmentCopier.queryDisplayNameAndSize(app, uri)
            }
            val copying = AttachmentUi.Copying(
                id = attachId,
                displayName = displayName,
                progress = 0f,
                kind = kind
            )
            updateSession(session.id) { current ->
                current.copy(attachments = (current.attachments + copying).takeLast(MAX_CHIPS))
            }

            val result = AttachmentCopier.copyToCache(
                context = app,
                uri = uri,
                homeDirPath = homePath,
                sessionId = session.id,
                kind = kind,
                onProgress = { progress ->
                    replaceAttachment(session.id, attachId) {
                        if (it is AttachmentUi.Copying) it.copy(progress = progress) else it
                    }
                }
            )
            when (result) {
                is CopyResult.Success -> {
                    val ready = AttachmentUi.Ready(attachId, displayName, result.path, result.bytes, kind)
                    replaceAttachment(session.id, attachId) { ready }
                    onInsertPath(session.id, session.agent, result.path)
                }
                is CopyResult.TooLarge -> {
                    replaceAttachment(session.id, attachId) {
                        AttachmentUi.Failed(attachId, displayName, "Too large", uri.toString(), kind)
                    }
                }
                is CopyResult.Failure -> {
                    replaceAttachment(session.id, attachId) {
                        AttachmentUi.Failed(attachId, displayName, result.reason, uri.toString(), kind)
                    }
                }
            }
        }
    }

    fun removeAttachment(session: SessionUi, attachmentId: String) {
        val target = session.attachments.firstOrNull { it.id == attachmentId }
        if (target is AttachmentUi.Ready) {
            scope.launch(Dispatchers.IO) { File(target.path).delete() }
        }
        updateSession(session.id) { current ->
            current.copy(attachments = current.attachments.filterNot { it.id == attachmentId })
        }
    }

    private fun replaceAttachment(sessionId: String, attachId: String, transform: (AttachmentUi) -> AttachmentUi) {
        updateSession(sessionId) { session ->
            session.copy(attachments = session.attachments.map { if (it.id == attachId) transform(it) else it })
        }
    }

    companion object {
        private const val MAX_CHIPS = 5
    }
}
