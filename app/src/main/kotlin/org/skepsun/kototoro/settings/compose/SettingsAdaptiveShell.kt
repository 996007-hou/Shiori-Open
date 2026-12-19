// Shiori fork (Apache-2.0 §4 notice): file modified from upstream Kototoro devel — the settings
// shell gained an optional forceRail mode that keeps the NavigationRail-style two-pane layout at
// every window size (including phone portrait), with a clamped narrow rail. See NOTICE.
package org.skepsun.kototoro.settings.compose

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.skepsun.kototoro.settings.SettingsDestination
import org.skepsun.kototoro.core.ui.adaptive.LocalUiPresentationConfig
import org.skepsun.kototoro.core.ui.adaptive.tvTakeFocusWhenEmpty

private val SettingsListPaneWidth = 360.dp

/** Narrower list pane for the forced rail (phone / compact width) so the detail side stays usable. */
private val SettingsCompactRailWidth = 288.dp

/** Lower clamp for the rail width, so even a very narrow window keeps a usable icon column. */
private val SettingsRailMinWidth = 120.dp

/**
 * Maximum share of the window the forced rail may take at a compact width. The rail never falls back
 * to a single pane (the feature requires two columns at EVERY size), so instead it shrinks with the
 * window and leaves the detail page the majority of the width on a narrow phone portrait.
 */
private const val SettingsCompactRailMaxWidthFraction = 0.45f

/**
 * Two-pane list/detail decision, kept as pure logic for tests.
 *
 * @param forceRail settings always render the NavigationRail-style two-column layout, even at a
 * compact window width class; the TV search/root exceptions still win.
 */
internal fun resolveSettingsTwoPane(
    isTwoPane: Boolean,
    forceRail: Boolean,
    isTvPresentation: Boolean,
    searchActive: Boolean,
    atRoot: Boolean,
): Boolean = (isTwoPane || forceRail) && !(isTvPresentation && (searchActive || atRoot))

/**
 * List-pane width for the two-pane shell, kept as pure logic for tests. The forced compact rail
 * shrinks with the window (at most [SettingsCompactRailMaxWidthFraction] of it) but never collapses
 * below [SettingsRailMinWidth] and never grows past [SettingsCompactRailWidth]; the regular
 * (tablet / desktop) list pane keeps its fixed [SettingsListPaneWidth].
 */
internal fun resolveSettingsRailWidth(screenWidthDp: Int, compactRail: Boolean): Dp {
    if (!compactRail) {
        return SettingsListPaneWidth
    }
    return (screenWidthDp * SettingsCompactRailMaxWidthFraction).dp
        .coerceAtMost(SettingsCompactRailWidth)
        .coerceAtLeast(SettingsRailMinWidth)
}

/**
 * Bumped every time the two-pane shell falls back to the root destination on TV, so the list can put
 * the focus back on the row that opened the page (see [SettingsRootScreen]).
 */
internal val LocalSettingsListReturnToken = compositionLocalOf { 0 }

/**
 * True while the list pane renders the forced narrow rail (compact width). Root rows consume it to
 * drop summaries and chevrons, matching the NavigationRail-style look at phone sizes.
 */
internal val LocalSettingsCompactRail = compositionLocalOf { false }

@Composable
fun SettingsAdaptiveShell(
    isTwoPane: Boolean,
    destination: SettingsDestination?,
    destinationKey: (SettingsDestination) -> String,
    modifier: Modifier = Modifier,
    searchActive: Boolean = false,
    forceRail: Boolean = false,
    rootContent: @Composable (Modifier) -> Unit,
    destinationContent: @Composable (SettingsDestination) -> Unit,
) {
    // Settings search results are a single list: on a TV the two-pane split would squeeze them
    // into the 360dp list column and leave the detail pane empty, so search switches to one pane.
    // The root destination has the same problem - nothing is selected yet, so the detail pane stays
    // empty, half of a 1080p screen goes dark, and the remote can walk RIGHT into that void.
    val isTvPresentation = LocalUiPresentationConfig.current.isTv
    val atRoot = destination == null || destination == SettingsDestination.Root
    val useTwoPane = resolveSettingsTwoPane(
        isTwoPane = isTwoPane,
        forceRail = forceRail,
        isTvPresentation = isTvPresentation,
        searchActive = searchActive,
        atRoot = atRoot,
    )
    if (useTwoPane) {
        SettingsTwoPaneShell(
            destination = destination ?: SettingsDestination.Root,
            compactRail = forceRail && !isTwoPane,
            modifier = modifier,
            rootContent = rootContent,
            destinationContent = destinationContent,
        )
    } else {
        SettingsSinglePaneShell(
            destination = destination ?: SettingsDestination.Root,
            destinationKey = destinationKey,
            modifier = modifier,
            destinationContent = destinationContent,
        )
    }
}

@Composable
private fun SettingsSinglePaneShell(
    destination: SettingsDestination?,
    destinationKey: (SettingsDestination) -> String,
    modifier: Modifier = Modifier,
    destinationContent: @Composable (SettingsDestination) -> Unit,
) {
    val isTvPresentation = LocalUiPresentationConfig.current.isTv
    val saveableStateHolder = rememberSaveableStateHolder()
    AnimatedContent(
        targetState = destination,
        modifier = modifier,
        transitionSpec = {
            if (isTvPresentation) {
                EnterTransition.None togetherWith ExitTransition.None
            } else {
                // Settings pages are parent-child surfaces: a light FadeThrough so
                // sub-page open/close never snaps (matches the app motion system).
                (fadeIn(animationSpec = tween(220)) + scaleIn(
                    initialScale = 0.99f,
                    animationSpec = tween(280),
                )) togetherWith
                    (fadeOut(animationSpec = tween(180)) + scaleOut(
                        targetScale = 0.985f,
                        animationSpec = tween(240),
                    ))
            }
        },
        label = "settings_page",
    ) { targetDestination ->
        if (targetDestination != null) {
            SettingsSinglePaneContent(
                destination = targetDestination,
                destinationKey = destinationKey,
                modifier = Modifier.fillMaxSize(),
                saveableStateHolder = saveableStateHolder,
                destinationContent = destinationContent,
            )
        }
    }
}

@Composable
private fun SettingsSinglePaneContent(
    destination: SettingsDestination,
    destinationKey: (SettingsDestination) -> String,
    modifier: Modifier,
    saveableStateHolder: androidx.compose.runtime.saveable.SaveableStateHolder,
    destinationContent: @Composable (SettingsDestination) -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
            ),
    ) {
        saveableStateHolder.SaveableStateProvider(destinationKey(destination)) {
            destinationContent(destination)
        }
    }
}

@Composable
private fun SettingsTwoPaneShell(
    destination: SettingsDestination,
    compactRail: Boolean,
    modifier: Modifier = Modifier,
    rootContent: @Composable (Modifier) -> Unit,
    destinationContent: @Composable (SettingsDestination) -> Unit,
) {
    val isTvPresentation = LocalUiPresentationConfig.current.isTv
    var hasOpenedPage by remember { mutableStateOf(false) }
    var returnToken by remember { mutableStateOf(0) }
    // The forced rail never drops back to a single pane, so instead of a fixed width it is clamped to
    // a share of the window: a phone portrait keeps ~45% for the list and the majority for the page.
    val railWidth = resolveSettingsRailWidth(LocalConfiguration.current.screenWidthDp, compactRail)
    if (isTvPresentation) {
        LaunchedEffect(destination) {
            if (destination != SettingsDestination.Root) {
                hasOpenedPage = true
                return@LaunchedEffect
            }
            // 从子页 BACK 回来时右栏已经被清空，焦点停在顶栏返回键上，而在没有候选的右栏方向按
            // RIGHT 只会被光束搜索吞掉。这里只负责发一个"回来了"的信号，由列表把焦点还给当初
            // 打开子页的那一行；冷启动时 hasOpenedPage 还是 false，交给列表自己的首行焦点请求。
            if (!hasOpenedPage) return@LaunchedEffect
            withFrameNanos { }
            returnToken++
        }
    }
    Row(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(railWidth)
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Bottom),
                ),
        ) {
            CompositionLocalProvider(
                LocalSettingsListReturnToken provides returnToken,
                LocalSettingsCompactRail provides compactRail,
            ) {
                rootContent(Modifier.fillMaxSize())
            }
        }
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(1.dp)
                .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.36f)),
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                // 双栏在电视上等价于"左分类 / 右详情"：打开一页后焦点要落进右侧，否则用户还得再按
                // 一次 RIGHT 才能操作刚打开的页面。用"没焦点就一直要"的写法而不是一次 moveFocus：
                // 右侧内容比状态变化晚几帧才组合出来，一次请求会落空，页面就以"没有环"的样子打开。
                .then(
                    if (isTvPresentation) {
                        Modifier.tvTakeFocusWhenEmpty(destination)
                    } else {
                        Modifier
                    },
                )
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.End + WindowInsetsSides.Bottom),
                ),
        ) {
            if (destination == SettingsDestination.Root) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                )
            } else {
                destinationContent(destination)
            }
        }
    }
}
