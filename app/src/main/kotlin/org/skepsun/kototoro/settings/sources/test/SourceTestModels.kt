package org.skepsun.kototoro.settings.sources.test

internal const val SOURCE_TEST_STEP_TIMEOUT_MS = 20_000L
internal const val SOURCE_TEST_SOURCE_TIMEOUT_MS = 90_000L
internal const val SOURCE_TEST_MAX_PARALLELISM = 4
internal const val SOURCE_TEST_COVER_SAMPLE = 3
internal const val SOURCE_TEST_DETAILS_SAMPLE = 3
internal fun sourceTestQueries(titles: List<String>): List<String> {
    val sample = titles.asSequence().map { it.trim().take(24) }
        .firstOrNull { it.length >= 3 && it.none(Char::isISOControl) }
    return listOfNotNull(sample, "one").distinct()
}

internal fun hasInlineText(url: String): Boolean {
    val comma = url.indexOf(',')
    if (comma !in 5..256 || !url.startsWith("data:", true)) return false
    val meta = url.substring(5, comma).lowercase()
    if (meta.substringBefore(';') !in setOf("", "text/html", "text/plain", "application/xhtml+xml")) return false
    if (url.length - comma > 4 * 1024 * 1024) return false
    val body = url.substring(comma + 1)
    if (";base64" !in meta) return body.isNotBlank()
    return try {
        val decoded = java.util.Base64.getDecoder().decode(body.filterNot { it.isWhitespace() })
        decoded.toString(Charsets.UTF_8).isNotBlank()
    } catch (_: IllegalArgumentException) {
        false
    }
}

internal fun requiresUserAction(message: String): Boolean =
    listOf("验证码", "驗證碼", "captcha", "未登录", "未登入", "InteractiveActionRequiredException")
        .any { message.contains(it, ignoreCase = true) }

internal val SourceTestResult.readable: Boolean
    get() = steps[SourceTestStep.PAGES]?.status == StepStatus.PASS

// A cover, search, or a single chapter failure must not disable an otherwise reachable source.
internal val SourceTestResult.disableCandidate: Boolean
    get() = overall == StepStatus.FAIL && !readable &&
        steps[SourceTestStep.LIST]?.status == StepStatus.FAIL &&
        steps[SourceTestStep.SEARCH]?.status != StepStatus.PASS &&
        steps.values.none { it.status == StepStatus.CLOUDFLARE || it.temporary }


enum class SourceTestStep {
	LIST,
	COVERS,
	DETAILS,
	CHAPTERS,
	PAGES,
	RANDOM,
	SEARCH,
}

enum class StepStatus {
	PASS,
	FAIL,
	SKIP,
	CLOUDFLARE,
}

data class StepResult(
	val status: StepStatus,
	val message: String = "",
	val durationMs: Long = 0L,
	val temporary: Boolean = false,
)

/**
 * Overall verdict for a source: a single failed step fails the source,
 * while PASS and SKIP steps together pass it.
 */
internal fun overallStatusOf(steps: Map<SourceTestStep, StepResult>): StepStatus =
	when {
		steps.values.any { it.status == StepStatus.FAIL } -> StepStatus.FAIL
		steps.values.any { it.status == StepStatus.CLOUDFLARE } -> StepStatus.CLOUDFLARE
		else -> StepStatus.PASS
	}

data class SourceTestResult(
	val sourceKey: String,
	val title: String,
	val steps: Map<SourceTestStep, StepResult>,
	val overall: StepStatus = overallStatusOf(steps),
	val durationMs: Long = 0L,
)

/** Live state of a "test all" run. */
data class TestProgress(
	val done: Int = 0,
	val total: Int = 0,
	val running: Set<String> = emptySet(),
	val results: List<SourceTestResult> = emptyList(),
	val disabledKeys: Set<String> = emptySet(),
	val finished: Boolean = false,
	val cancelled: Boolean = false,
	val errorMessage: String? = null,
)
