package org.skepsun.kototoro.download.ui.worker

import java.io.File
import java.io.IOException
import java.io.RandomAccessFile

internal class NetworkInterrupted(cause: Throwable) : IOException("Network unavailable", cause)

internal fun Throwable.isTransportInterruption(): Boolean =
    generateSequence(this) { it.cause?.takeUnless { c -> c === it } }.take(12).any {
        it is java.net.SocketException || it is java.net.SocketTimeoutException ||
            it is java.net.UnknownHostException || it is java.io.EOFException
    }

internal fun stagedPageKey(index: Int, pageId: Long, count: Int): String = "${index}_${pageId}_$count"

internal class InvalidPage : IOException("Invalid or truncated page")
internal class MissingPages(val received: Int, val expected: Int) : IOException("Incomplete chapter")
internal class EmptyChapter : IOException("Empty chapter")

internal fun checkChapterCount(received: Int, expected: Int) {
    if (expected == 0) throw EmptyChapter()
    if (received != expected) throw MissingPages(received, expected)
}

// The decoder checks format support. Check common truncation markers without decoding a whole bitmap.
internal fun pageContainerIntact(file: File): Boolean {
    if (!file.isFile || file.length() < 12L) return false
    return RandomAccessFile(file, "r").use { input ->
        val size = input.length()
        val signature = input.readInt()
        when {
            signature ushr 8 == 0xffd8ff -> {
                input.seek(size - minOf(size, 4096L))
                val tail = ByteArray(minOf(size, 4096L).toInt())
                input.readFully(tail)
                (1 until tail.size).any { tail[it - 1] == 0xff.toByte() && tail[it] == 0xd9.toByte() }
            }
            signature == 0x89504e47.toInt() -> {
                if (size < 45L || input.readInt() != 0x0d0a1a0a) return@use false
                input.seek(size - 12)
                input.readInt() == 0 && input.readInt() == 0x49454e44 && input.readInt() == 0xae426082.toInt()
            }
            signature == 0x52494646 -> {
                val declared = Integer.reverseBytes(input.readInt()).toLong() and 0xffffffffL
                input.readInt() == 0x57454250 && declared >= 12 && declared + 8 <= size
            }
            signature == 0x47494638 -> {
                input.seek(size - 1)
                input.read() == 0x3b
            }
            else -> true
        }
    }
}

internal fun Throwable.storageFull(): Boolean = generateSequence(this) { it.cause?.takeUnless { c -> c === it } }
    .take(12).any { it.message.orEmpty().contains("ENOSPC") || it.message.orEmpty().contains("No space left", true) }

internal fun Throwable.backgroundRestricted(): Boolean = generateSequence(this) { it.cause?.takeUnless { c -> c === it } }
    .take(12).any { it.javaClass.name == "android.app.ForegroundServiceStartNotAllowedException" }
