package org.skepsun.kototoro.settings.sources.test

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SourceDiagnosticsTest {
    private val fail = StepResult(StepStatus.FAIL)
    private val pass = StepResult(StepStatus.PASS)

    @Test fun titleQueryAndFallbackRespectMinimumLength() {
        assertEquals(listOf("chapter", "one"), sourceTestQueries(listOf("a", "chapter")))
        assertEquals(listOf("one"), sourceTestQueries(emptyList()))
    }

    @Test fun inlineNovelsNeedContent() {
        assertTrue(hasInlineText("data:text/html;base64,SGVsbG8="))
        assertTrue(hasInlineText("data:text/plain,chapter"))
        assertFalse(hasInlineText("data:text/plain;base64,%%%"))
        assertFalse(hasInlineText("data:text/html,"))
        assertFalse(hasInlineText("data:image/png;base64,SGVsbG8="))
    }

    @Test fun searchFailureCannotDisableReadableSource() {
        val source = SourceTestResult("x", "x", mapOf(
            SourceTestStep.LIST to pass, SourceTestStep.SEARCH to fail, SourceTestStep.PAGES to pass,
        ))
        assertTrue(source.readable)
        assertEquals(StepStatus.FAIL, source.overall)
        assertFalse(source.disableCandidate)
    }

    @Test fun verificationAndTransientFailuresAreProtected() {
        val source = SourceTestResult("x", "x", mapOf(SourceTestStep.LIST to fail, SourceTestStep.SEARCH to fail))
        assertTrue(source.disableCandidate)
        for (status in listOf(fail.copy(temporary = true), StepResult(StepStatus.CLOUDFLARE), pass)) {
            assertFalse(source.copy(steps = source.steps + (SourceTestStep.SEARCH to status)).disableCandidate)
        }
        assertTrue(requiresUserAction("請在 WebView 中輸入驗證碼"))
        assertTrue(requiresUserAction("请登录并输入验证码"))
    }

    @Test fun aFailedChapterDoesNotDisableAWorkingList() {
        val source = SourceTestResult("x", "x", mapOf(SourceTestStep.LIST to pass, SourceTestStep.PAGES to fail))
        assertFalse(source.readable)
        assertFalse(source.disableCandidate)
    }
}
