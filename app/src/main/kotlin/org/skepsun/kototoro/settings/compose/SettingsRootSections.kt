// Shiori fork (Apache-2.0 §4 notice): file modified from upstream Kototoro devel — every root item
// now carries its SettingsDestination so the forced compact rail can highlight the open page.
// See NOTICE.
package org.skepsun.kototoro.settings.compose

import android.content.Context
import org.skepsun.kototoro.BuildConfig
import org.skepsun.kototoro.R
import org.skepsun.kototoro.settings.SettingsDestination

fun buildSettingsRootSections(
    context: Context,
    onOpenDestination: (SettingsDestination) -> Unit,
): List<SettingsRootSection> {
    // Source counts live in extension management, which can filter them; this page only holds preferences.
    val sourcePreferencesSummary = context.getString(R.string.source_preferences_summary)
    val extensionManagementSummary = context.getString(R.string.extension_management_summary)

    val readingInterfaceSection = SettingsRootSection(
        title = context.getString(R.string.settings_section_reading_interface),
        items = listOf(
            settingsRootItem(
                key = "appearance",
                destination = SettingsDestination.AppearanceSettings,
                iconRes = R.drawable.ic_appearance,
                iosIconColor = SettingsRootIconColor.BLUE,
                title = context.getString(R.string.appearance),
                summary = context.summaryOf(R.string.theme, R.string.list_mode, R.string.language),
                onOpenDestination = onOpenDestination,
            ),
            settingsRootItem(
                key = "reader",
                destination = SettingsDestination.ReaderSettings,
                iconRes = R.drawable.ic_book_page,
                iosIconColor = SettingsRootIconColor.ORANGE,
                title = context.getString(R.string.reader_settings),
                summary = context.summaryOf(R.string.read_mode, R.string.scale_mode, R.string.switch_pages),
                onOpenDestination = onOpenDestination,
            ),
            settingsRootItem(
                key = "ai",
                destination = SettingsDestination.AISettings,
                iconRes = R.drawable.ic_auto_fix,
                iosIconColor = SettingsRootIconColor.PURPLE,
                title = context.getString(R.string.ai_settings),
                summary = context.getString(R.string.ai_settings_entry_summary),
                onOpenDestination = onOpenDestination,
            ),
            settingsRootItem(
                key = "playback",
                destination = SettingsDestination.PlaybackSettings,
                iconRes = R.drawable.ic_play,
                iosIconColor = SettingsRootIconColor.RED,
                title = context.getString(R.string.playback_settings),
                summary = context.summaryOf(R.string.video_decoder_mode, R.string.video_cache_size),
                onOpenDestination = onOpenDestination,
            ),
        ),
    )

    val contentSourcesSection = SettingsRootSection(
        title = context.getString(R.string.settings_section_content_sources),
        items = listOf(
            settingsRootItem(
                key = "remote_sources",
                destination = SettingsDestination.SourcesSettings,
                iconRes = R.drawable.ic_manga_source,
                iosIconColor = SettingsRootIconColor.GREEN,
                title = context.getString(R.string.source_preferences),
                summary = sourcePreferencesSummary,
                onOpenDestination = onOpenDestination,
            ),
            settingsRootItem(
                key = "extension_management",
                destination = SettingsDestination.UnifiedSources(),
                iconRes = R.drawable.ic_extension,
                iosIconColor = SettingsRootIconColor.INDIGO,
                title = context.getString(R.string.extension_management),
                summary = extensionManagementSummary,
                onOpenDestination = onOpenDestination,
            ),
            settingsRootItem(
                key = "downloads",
                destination = SettingsDestination.DownloadsSettings,
                iconRes = R.drawable.ic_download,
                iosIconColor = SettingsRootIconColor.BLUE,
                title = context.getString(R.string.downloads),
                summary = context.summaryOf(R.string.local_content_directories, R.string.download_over_cellular),
                onOpenDestination = onOpenDestination,
            ),
        ),
    )

    val accountsDataSection = SettingsRootSection(
        title = context.getString(R.string.settings_section_accounts_data),
        items = listOf(
            settingsRootItem(
                key = "spaces",
                destination = SettingsDestination.SpacesSettings,
                iconRes = R.drawable.ic_list_group,
                iosIconColor = SettingsRootIconColor.ORANGE,
                title = context.getString(R.string.spaces),
                summary = context.getString(R.string.spaces_settings_summary),
                onOpenDestination = onOpenDestination,
            ),
            settingsRootItem(
                key = "tracking_accounts",
                destination = SettingsDestination.UsersSettings,
                iconRes = R.drawable.ic_user,
                iosIconColor = SettingsRootIconColor.CYAN,
                title = context.getString(R.string.tracking_accounts),
                summary = context.summaryOf(R.string.tracking, R.string.preferred_tracking_site),
                onOpenDestination = onOpenDestination,
            ),
            settingsRootItem(
                key = "sync",
                destination = SettingsDestination.SyncSettings,
                iconRes = R.drawable.ic_sync,
                iosIconColor = SettingsRootIconColor.GREEN,
                title = context.getString(R.string.sync_settings),
                summary = context.getString(R.string.sync_settings_summary),
                onOpenDestination = onOpenDestination,
            ),
            settingsRootItem(
                key = "backups_settings",
                destination = SettingsDestination.BackupsSettings,
                iconRes = R.drawable.ic_backup_restore,
                iosIconColor = SettingsRootIconColor.TEAL,
                title = context.getString(R.string.backup_restore),
                summary = context.summaryOf(R.string.create_backup, R.string.restore_backup, R.string.webdav_integration),
                onOpenDestination = onOpenDestination,
            ),
        ),
    )

    val systemServicesSection = SettingsRootSection(
        title = context.getString(R.string.settings_section_system_services),
        items = listOf(
            settingsRootItem(
                key = "network",
                destination = SettingsDestination.StorageAndNetworkSettings,
                iconRes = R.drawable.ic_usage,
                iosIconColor = SettingsRootIconColor.GRAY,
                title = context.getString(R.string.storage_and_network),
                summary = context.summaryOf(R.string.storage_usage, R.string.proxy, R.string.prefetch_content),
                onOpenDestination = onOpenDestination,
            ),
            settingsRootItem(
                key = "tracker",
                destination = SettingsDestination.TrackerSettings,
                iconRes = R.drawable.ic_feed,
                iosIconColor = SettingsRootIconColor.RED,
                title = context.getString(R.string.check_for_new_chapters),
                summary = context.summaryOf(R.string.track_sources, R.string.notifications_settings),
                onOpenDestination = onOpenDestination,
            ),
            settingsRootItem(
                key = "services",
                destination = SettingsDestination.ServicesSettings,
                iconRes = R.drawable.ic_services,
                iosIconColor = SettingsRootIconColor.PURPLE,
                title = context.getString(R.string.services),
                summary = context.summaryOf(R.string.suggestions, R.string.reading_stats),
                onOpenDestination = onOpenDestination,
            ),
        ),
    )

    val helpFeedbackSection = SettingsRootSection(
        title = "",
        items = listOf(
            settingsRootItem(
                key = "help_feedback",
                destination = SettingsDestination.AboutSettings,
                iconRes = R.drawable.ic_info_outline,
                iosIconColor = SettingsRootIconColor.BLUE,
                title = context.getString(R.string.help_and_feedback),
                summary = context.getString(R.string.app_version, BuildConfig.VERSION_NAME),
                onOpenDestination = onOpenDestination,
            ),
        ),
    )

    return listOf(readingInterfaceSection, contentSourcesSection, accountsDataSection, systemServicesSection, helpFeedbackSection)
}

private fun settingsRootItem(
    key: String,
    destination: SettingsDestination,
    iconRes: Int,
    iosIconColor: SettingsRootIconColor,
    title: String,
    summary: String,
    onOpenDestination: (SettingsDestination) -> Unit,
): SettingsRootItem {
    return SettingsRootItem(
        key = key,
        destination = destination,
        iconRes = iconRes,
        iosIconColor = iosIconColor,
        title = title,
        summary = summary,
        onClick = { onOpenDestination(destination) },
    )
}

private fun Context.summaryOf(vararg items: Int): String {
    return items.joinToString { getString(it) }
}
