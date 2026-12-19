// Shiori change (Kototoro devel fork): gate externally visible suggestion reads by vault_hidden via :showVault.
package org.skepsun.kototoro.suggestions.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.RoomRawQuery
import kotlinx.coroutines.flow.Flow
import org.skepsun.kototoro.core.db.MangaQueryBuilder
import org.skepsun.kototoro.core.db.entity.MangaWithTags
import org.skepsun.kototoro.core.db.entity.TagEntity
import org.skepsun.kototoro.core.db.ListFilterCriteria

@Dao
abstract class SuggestionDao : MangaQueryBuilder.ConditionCallback {

    @Transaction
    @Query(
        "SELECT * FROM suggestions " +
            "WHERE (:showVault = 1 OR (SELECT vault_hidden FROM manga WHERE manga_id = suggestions.manga_id) = 0) " +
            "ORDER BY relevance DESC",
    )
    abstract fun observeAll(showVault: Int = 1): Flow<List<SuggestionWithContent>>

    // Shiori change (Kototoro devel fork): showVault gate inlined into the raw SQL (no bind args on RawQuery),
    // same pattern as contentTypes below; the value comes from the in-process VaultSession, not user input.
    fun observeAll(
        limit: Int,
        filterOptions: Collection<ListFilterCriteria>,
        contentTypes: Collection<String>? = null,
        direction: String? = null,
        showVault: Int = 1,
    ): Flow<List<SuggestionWithContent>> = observeAllImpl(
        MangaQueryBuilder("suggestions", this)
            .where("($showVault = 1 OR (SELECT vault_hidden FROM manga WHERE manga.manga_id = suggestions.manga_id) = 0)")
            .filters(filterOptions)
            .let { builder ->
                if (direction == null) builder else builder.where(
                    if (direction == "TASTE") "direction IN ('', 'TASTE')" else "direction = ${sqlEscapeString(direction)}",
                )
            }
            .let { builder ->
                if (contentTypes.isNullOrEmpty()) {
                    builder
                } else {
                    builder.where(
                        "(SELECT content_type FROM manga WHERE manga.manga_id = suggestions.manga_id) IN (${
                            contentTypes.joinToString(",") { "'${it}'" }
                        })",
                    )
                }
            }
            .orderBy("relevance DESC")
            .limit(limit)
            .build(),
    )

    @Transaction
    @Query(
        "SELECT manga.* FROM suggestions LEFT JOIN manga ON manga.manga_id = suggestions.manga_id " +
            "WHERE (:showVault = 1 OR manga.vault_hidden = 0) " +
            "ORDER BY relevance DESC LIMIT :limit",
    )
    abstract suspend fun getTopContent(limit: Int, showVault: Int = 1): List<MangaWithTags>

    @Transaction
    open suspend fun getRandom(limit: Int, showVault: Int = 1): List<MangaWithTags> {
        val ids = getRandomIds(limit, showVault)
        return getByIds(ids)
    }

    @Query("SELECT COUNT(*) FROM suggestions")
    abstract suspend fun count(): Int

    @Query("SELECT * FROM suggestions")
    abstract suspend fun findAll(): List<SuggestionEntity>

    @Query("SELECT COUNT(*) FROM suggestions")
    abstract fun observeCount(): Flow<Int>

    @Query(
        "SELECT DISTINCT manga.title FROM suggestions LEFT JOIN manga ON suggestions.manga_id = manga.manga_id " +
            "WHERE manga.title LIKE :query AND (:showVault = 1 OR manga.vault_hidden = 0)",
    )
    abstract suspend fun getTitles(query: String, showVault: Int = 1): List<String>

    @Query(
        "SELECT tags.* FROM suggestions LEFT JOIN tags ON (tag_id IN (SELECT tag_id FROM manga_tags WHERE manga_tags.manga_id = suggestions.manga_id)) " +
            "WHERE (:showVault = 1 OR (SELECT vault_hidden FROM manga WHERE manga_id = suggestions.manga_id) = 0) " +
            "GROUP BY tag_id ORDER BY COUNT(tags.tag_id) DESC LIMIT :limit",
    )
    abstract suspend fun getTopTags(limit: Int, showVault: Int = 1): List<TagEntity>

    @Query(
        "SELECT manga.source AS count FROM suggestions LEFT JOIN manga ON manga.manga_id = suggestions.manga_id " +
            "WHERE (:showVault = 1 OR manga.vault_hidden = 0) " +
            "GROUP BY manga.source ORDER BY COUNT(manga.source) DESC LIMIT :limit",
    )
    abstract suspend fun getTopSources(limit: Int, showVault: Int = 1): List<String>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insert(entity: SuggestionEntity): Long

    @Update
    abstract suspend fun update(entity: SuggestionEntity): Int

    @Query("DELETE FROM suggestions")
    abstract suspend fun deleteAll()

    @Transaction
    open suspend fun upsert(entity: SuggestionEntity) {
        if (update(entity) == 0) {
            insert(entity)
        }
    }

    @Query("SELECT * FROM manga WHERE manga_id IN (:ids)")
    protected abstract suspend fun getByIds(ids: LongArray): List<MangaWithTags>

    @Query(
        "SELECT manga_id FROM suggestions " +
            "WHERE (:showVault = 1 OR (SELECT vault_hidden FROM manga WHERE manga_id = suggestions.manga_id) = 0) " +
            "ORDER BY RANDOM() LIMIT :limit",
    )
    protected abstract suspend fun getRandomIds(limit: Int, showVault: Int = 1): LongArray

    @Transaction
    @RawQuery(observedEntities = [SuggestionEntity::class])
    protected abstract fun observeAllImpl(query: RoomRawQuery): Flow<List<SuggestionWithContent>>

    override fun getCondition(option: ListFilterCriteria): String? = when (option) {
        ListFilterCriteria.Macro.NSFW -> "(SELECT nsfw FROM manga WHERE manga.manga_id = suggestions.manga_id) = 1"
        is ListFilterCriteria.Tag -> "EXISTS(SELECT * FROM manga_tags WHERE manga_tags.manga_id = suggestions.manga_id AND tag_id = ${option.tagId})"
        is ListFilterCriteria.Source -> "(SELECT source FROM manga WHERE manga.manga_id = suggestions.manga_id) = ${
            sqlEscapeString(
                option.mangaSource.name,
            )
        }"

        else -> null
    }
}

private fun sqlEscapeString(value: String): String = "'" + value.replace("'", "''") + "'"
