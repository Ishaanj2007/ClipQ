package com.ishaan.clipq.domain.timer

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context

sealed class ClipboardWriteResult {
    data object Success : ClipboardWriteResult()
    data class Failure(val reason: String) : ClipboardWriteResult()
}

fun interface ClipboardWriter {
    fun copy(text: String): ClipboardWriteResult
}

/**
 * Native Android ClipboardManager writer.
 * Never logs clipboard values or reads unrelated clipboard content.
 */
class AndroidClipboardWriter(context: Context) : ClipboardWriter {

    private val clipboardManager =
        context.applicationContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager

    override fun copy(text: String): ClipboardWriteResult {
        val manager = clipboardManager
            ?: return ClipboardWriteResult.Failure("System clipboard service is unavailable.")
        return try {
            val clip = ClipData.newPlainText(CLIP_LABEL, text)
            manager.setPrimaryClip(clip)
            ClipboardWriteResult.Success
        } catch (securityException: SecurityException) {
            ClipboardWriteResult.Failure(
                securityException.message ?: "System denied background clipboard access."
            )
        } catch (runtimeException: RuntimeException) {
            ClipboardWriteResult.Failure(
                runtimeException.message ?: "Failed to update system clipboard."
            )
        }
    }

    companion object {
        private const val CLIP_LABEL = "ClipQ"
    }
}
