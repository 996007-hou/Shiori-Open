// Shiori change (Kototoro devel fork): vault category and denormalized hidden marker.
package org.skepsun.kototoro.core.db.migrations

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * Private "vault" favourites. The system vault category is hidden from every ordinary category picker
 * (`is_vault = 1`). `manga.vault_hidden` is a denormalized marker recomputed on every favourite mutation,
 * so library shelves, history, suggestions, bookmarks, stats and search can hide vault works with a cheap
 * indexed predicate instead of joining favourites on every read.
 */
open class Migration92To93 : Migration(92, 93) {

    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(ADD_IS_VAULT)
        connection.execSQL(ADD_VAULT_HIDDEN)
        connection.execSQL(ADD_VAULT_HIDDEN_INDEX)
        connection.execSQL(INSERT_VAULT_CATEGORY)
    }

    companion object {
        const val VAULT_CATEGORY_TITLE = "Vault"
        const val ADD_IS_VAULT =
            "ALTER TABLE `favourite_categories` ADD COLUMN `is_vault` INTEGER NOT NULL DEFAULT 0"
        const val ADD_VAULT_HIDDEN =
            "ALTER TABLE `manga` ADD COLUMN `vault_hidden` INTEGER NOT NULL DEFAULT 0"
        const val ADD_VAULT_HIDDEN_INDEX =
            "CREATE INDEX IF NOT EXISTS `index_manga_vault_hidden` ON `manga` (`vault_hidden`)"
        const val INSERT_VAULT_CATEGORY =
            "INSERT INTO `favourite_categories` " +
                "(`created_at`, `sort_key`, `title`, `order`, `track`, `show_in_lib`, `deleted_at`, `is_vault`) " +
                "SELECT 0, -1, '$VAULT_CATEGORY_TITLE', 'NEWEST', 0, 0, 0, 1 " +
                "WHERE NOT EXISTS (SELECT 1 FROM favourite_categories WHERE is_vault = 1 AND deleted_at = 0)"
    }
}
