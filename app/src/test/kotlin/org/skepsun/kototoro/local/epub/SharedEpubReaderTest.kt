package org.skepsun.kototoro.local.epub

import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class SharedEpubReaderTest {
    @TempDir
    lateinit var temporaryDirectory: Path

    @Test
    fun `reads metadata and XHTML in spine order`() = runTest {
        val file = temporaryDirectory.resolve("demo.epub").toFile()
        ZipOutputStream(file.outputStream()).use { zip ->
            fun entry(path: String, text: String) {
                zip.putNextEntry(ZipEntry(path))
                zip.write(text.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            entry("META-INF/container.xml", """<container><rootfiles><rootfile full-path="OPS/book.opf"/></rootfiles></container>""")
            entry("OPS/book.opf", """
                <package xmlns:dc="http://purl.org/dc/elements/1.1/">
                  <metadata><dc:title>Demo Library</dc:title><dc:creator>Example Author</dc:creator></metadata>
                  <manifest>
                    <item id="one" href="Text/one.xhtml" media-type="application/xhtml+xml"/>
                    <item id="two" href="Text/two.xhtml" media-type="application/xhtml+xml"/>
                  </manifest>
                  <spine><itemref idref="two"/><itemref idref="one"/></spine>
                </package>
            """.trimIndent())
            entry("OPS/Text/one.xhtml", "<html><body><h1>First file</h1><p>Content one.</p></body></html>")
            entry("OPS/Text/two.xhtml", "<html><body><h1>Second file</h1><p>Content two.</p></body></html>")
        }
        val book = checkNotNull(EpubReaderImpl().readEpub(file))
        assertEquals("Demo Library", book.title)
        assertEquals("Example Author", book.author)
        assertEquals(listOf("Second file", "First file"), book.chapters.map { it.title })
        assertEquals(listOf("OPS/Text/two.xhtml", "OPS/Text/one.xhtml"), book.chapters.map { it.href })
        assertTrue(book.chapters.first().content.contains("Content two."))
    }
}
