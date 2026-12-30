package org.skepsun.kototoro.download.ui.worker

import java.io.File
import java.io.IOException
import java.net.SocketTimeoutException
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class DownloadIntegrityTest {
    @TempDir lateinit var dir: File

    private fun checkContainer(bytes: ByteArray): Boolean {
        val file = File(dir, "page.tmp")
        file.writeBytes(bytes)
        return pageContainerIntact(file)
    }

    private fun hex(s: String) = s.chunked(2).map { it.toInt(16).toByte() }.toByteArray()

    @Test fun jpegEndMarker() {
        val jpeg = hex("ffd8ffe0") + ByteArray(5000)
        assertFalse(checkContainer(jpeg))
        assertTrue(checkContainer(jpeg + hex("ffd9")))
    }

    @Test fun pngEndChunk() {
        val png = hex("89504e470d0a1a0a") + ByteArray(50)
        assertFalse(checkContainer(png))
        assertTrue(checkContainer(png + hex("0000000049454e44ae426082")))
    }

    @Test fun webpDeclaredLength() {
        val riff = hex("524946461400000057454250")
        assertFalse(checkContainer(riff))
        assertTrue(checkContainer(riff + ByteArray(16)))
    }

    @Test fun gifTrailerAndEmptyFiles() {
        val gif = "GIF89a".toByteArray() + ByteArray(20)
        assertFalse(checkContainer(ByteArray(0)))
        assertFalse(checkContainer(gif))
        assertTrue(checkContainer(gif + 0x3b.toByte()))
    }

    @Test fun incompleteChaptersFail() {
        assertThrows(EmptyChapter::class.java) { checkChapterCount(0, 0) }
        assertThrows(MissingPages::class.java) { checkChapterCount(9, 10) }
        assertThrows(MissingPages::class.java) { checkChapterCount(0, 10) }
        checkChapterCount(10, 10)
    }

    @Test fun stageIdentityIncludesPositionAndSize() {
        val key = stagedPageKey(1, 20L, 10)
        assertNotEquals(key, stagedPageKey(2, 20L, 10))
        assertNotEquals(key, stagedPageKey(1, 21L, 10))
        assertNotEquals(key, stagedPageKey(1, 20L, 11))
    }

    @Test fun diskFullIsNotNetworkLoss() {
        val cause = IOException(IOException("ENOSPC"))
        assertTrue(cause.storageFull())
        assertFalse(cause.isTransportInterruption())
    }

    @Test fun distinguishNetworkAndInvalidFiles() {
        assertTrue(IOException(SocketTimeoutException()).isTransportInterruption())
        assertTrue(java.net.UnknownHostException().isTransportInterruption())
        assertFalse(InvalidPage().isTransportInterruption())
        assertFalse(InvalidPage().storageFull())
        assertFalse(IOException().backgroundRestricted())
    }
}
