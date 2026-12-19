package org.skepsun.kototoro.settings.sources.unified

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import org.skepsun.kototoro.parsers.model.ContentSource
import org.skepsun.kototoro.parsers.model.ContentType

/**
 * 「设置 → 内容源」列表自动置顶规则：仅用户手动安装的外部扩展源（仓库 / JAR / APK / JSON 导入，
 * 模型上复用 `isInstalled = kind != NATIVE`）整体置顶；官方内置源（NATIVE）保持原有相对排序。
 * 自动置顶是新增的最外层布尔级，组内保持原排序（手动置顶 isPinned 优先、再按标题）；
 * 启用/停用开关不影响排序；末尾 id 决胜使比较器成为全序，同组顺序稳定不抖动。
 * 该 comparator 同时用于搜索/筛选后的可见列表（filterBy 在过滤后调用同一 comparator）。
 */
class UnifiedSourcesAutoPinOrderTest : FunSpec({

	test("user-installed external sources sort above built-in sources") {
		val builtInA = item(id = "native-a", kind = UnifiedSourceKind.NATIVE, title = "Aaa")
		val builtInB = item(id = "native-b", kind = UnifiedSourceKind.NATIVE, title = "Bbb")
		val installedMihon = item(id = "MIHON_1", kind = UnifiedSourceKind.MIHON, title = "Zzz")
		val installedJar = item(id = "JAR_2", kind = UnifiedSourceKind.JAR, title = "Mmm")

		val sorted = listOf(builtInA, installedMihon, builtInB, installedJar)
			.sortedWith(unifiedSourceListComparator)

		sorted shouldContainExactly listOf(installedJar, installedMihon, builtInA, builtInB)
	}

	test("auto-pin is the outer level; manual pin still orders within each group") {
		// A user-installed external source outranks even a manually pinned built-in, because
		// isInstalled is the first sort level ("组内保持原排序": manual pin only applies inside a group).
		val pinnedBuiltIn = item(id = "native-pin", kind = UnifiedSourceKind.NATIVE, title = "Aaa", isPinned = true)
		val plainBuiltIn = item(id = "native-plain", kind = UnifiedSourceKind.NATIVE, title = "Zzz", isPinned = false)
		val pinnedExternal = item(id = "MIHON_pin", kind = UnifiedSourceKind.MIHON, title = "Zzz", isPinned = true)
		val plainExternal = item(id = "MIHON_plain", kind = UnifiedSourceKind.MIHON, title = "Aaa", isPinned = false)

		val sorted = listOf(plainBuiltIn, plainExternal, pinnedBuiltIn, pinnedExternal)
			.sortedWith(unifiedSourceListComparator)

		// External group first (manual pin leads inside it), then built-in group (manual pin leads inside it).
		sorted.map { it.id } shouldContainExactly listOf(
			"MIHON_pin", "MIHON_plain", "native-pin", "native-plain",
		)
	}

	test("every non-NATIVE kind is auto-pinned, NATIVE built-ins are not") {
		val builtIn = item(id = "native", kind = UnifiedSourceKind.NATIVE, title = "Aaa")
		UnifiedSourceKind.entries.filter { it != UnifiedSourceKind.NATIVE }.forEach { kind ->
			val external = item(id = "ext-$kind", kind = kind, title = "Zzz")
			// The external source wins on the auto-pin level despite sorting later by title.
			listOf(builtIn, external).sortedWith(unifiedSourceListComparator)
				.map { it.id } shouldContainExactly listOf("ext-$kind", "native")
		}
	}

	test("enable/disable state does not affect ordering") {
		val enabled = item(id = "MIHON_1", kind = UnifiedSourceKind.MIHON, title = "Aaa", isEnabled = true)
		val disabled = item(id = "MIHON_2", kind = UnifiedSourceKind.MIHON, title = "Bbb", isEnabled = false)
		val builtIn = item(id = "native-a", kind = UnifiedSourceKind.NATIVE, title = "Aab", isEnabled = true)

		val sorted = listOf(builtIn, disabled, enabled).sortedWith(unifiedSourceListComparator)

		sorted shouldContainExactly listOf(enabled, disabled, builtIn)
		// Toggling the switch keeps every item at its position.
		val afterToggle = sorted.map { it.copy(isEnabled = !it.isEnabled) }
			.sortedWith(unifiedSourceListComparator)
		afterToggle.map { it.id } shouldBe sorted.map { it.id }
	}

	test("group order is total: shuffled input yields identical output (no jitter)") {
		val sources = listOf(
			item(id = "MIHON_1", kind = UnifiedSourceKind.MIHON, title = "Same"),
			item(id = "JAR_1", kind = UnifiedSourceKind.JAR, title = "Same"),
			item(id = "native-1", kind = UnifiedSourceKind.NATIVE, title = "Same"),
			item(id = "native-2", kind = UnifiedSourceKind.NATIVE, title = "Same"),
			item(id = "TSUNDOKU_1", kind = UnifiedSourceKind.TSUNDOKU, title = "Other"),
		)
		val expected = sources.sortedWith(unifiedSourceListComparator).map { it.id }

		// The id tie-breaker makes the comparator a total order, so even reversed or
		// rotated input (a new catalog emission with a different upstream order)
		// produces the exact same sequence.
		sources.reversed().sortedWith(unifiedSourceListComparator).map { it.id } shouldBe expected
		sources.sortedWith(unifiedSourceListComparator).map { it.id } shouldBe expected
		expected shouldContainExactly listOf(
			"TSUNDOKU_1", "JAR_1", "MIHON_1", "native-1", "native-2",
		)
	}

	test("filtered/search result subsets apply the same auto-pin order") {
		// filterBy() first filters (kind chips, query, language, enabled, ...) and then sorts
		// the survivors with unifiedSourceListComparator — so any subset keeps the same order.
		val all = listOf(
			item(id = "native-a", kind = UnifiedSourceKind.NATIVE, title = "Aaa built-in"),
			item(id = "MIHON_1", kind = UnifiedSourceKind.MIHON, title = "Zzz guazi"),
			item(id = "JAR_1", kind = UnifiedSourceKind.JAR, title = "Mmm manwa"),
			item(id = "MIHON_2", kind = UnifiedSourceKind.MIHON, title = "Bbb neosek"),
		)

		// Kind-chip filter branch: kinds = {NATIVE, MIHON} drops the JAR source.
		val kindFiltered = all
			.filter { it.kind in setOf(UnifiedSourceKind.NATIVE, UnifiedSourceKind.MIHON) }
			.sortedWith(unifiedSourceListComparator)
		kindFiltered.map { it.id } shouldContainExactly listOf("MIHON_2", "MIHON_1", "native-a")

		// Search-query branch: "b" matches "Aaa built-in" and "Bbb neosek".
		val searchResults = all
			.filter { it.title.contains("b", ignoreCase = true) }
			.sortedWith(unifiedSourceListComparator)
		searchResults.map { it.id } shouldContainExactly listOf("MIHON_2", "native-a")
	}

	test("installing a new external source moves it to the top; removing it restores the order") {
		val builtInA = item(id = "native-a", kind = UnifiedSourceKind.NATIVE, title = "Aaa")
		val builtInB = item(id = "native-b", kind = UnifiedSourceKind.NATIVE, title = "Bbb")
		val installed = item(id = "MIHON_9", kind = UnifiedSourceKind.MIHON, title = "Guazi")

		val beforeInstall = listOf(builtInA, builtInB).sortedWith(unifiedSourceListComparator)
		beforeInstall.map { it.id } shouldContainExactly listOf("native-a", "native-b")

		// A catalog rebuild after the install simply re-sorts the new list; the new
		// source lands on top without any restart or persisted order bookkeeping.
		val afterInstall = (beforeInstall + installed).sortedWith(unifiedSourceListComparator)
		afterInstall.map { it.id } shouldContainExactly listOf("MIHON_9", "native-a", "native-b")

		// After uninstall the source is gone from the catalog and the old order returns.
		val afterUninstall = afterInstall.filter { it.id != "MIHON_9" }
			.sortedWith(unifiedSourceListComparator)
		afterUninstall.map { it.id } shouldBe beforeInstall.map { it.id }
	}
})

private class PinOrderFakeSource(override val name: String) : ContentSource {
	override val locale: String = "en"
	override val contentType: ContentType = ContentType.MANGA
}

private fun item(
	id: String,
	kind: UnifiedSourceKind,
	title: String = id,
	isPinned: Boolean = false,
	isEnabled: Boolean = true,
): UnifiedSourceItem {
	return UnifiedSourceItem(
		id = id,
		kind = kind,
		source = PinOrderFakeSource(id),
		title = title,
		language = null,
		contentType = ContentType.MANGA,
		repositoryId = null,
		repositoryName = null,
		packageId = null,
		packageName = null,
		isEnabled = isEnabled,
		isPinned = isPinned,
		isAvailable = true,
		isInstalled = kind != UnifiedSourceKind.NATIVE,
		isNsfw = false,
		isBroken = false,
	)
}
