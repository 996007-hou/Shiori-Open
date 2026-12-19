// Shiori change (Kototoro devel fork): view model for the private vault shelf.
package org.skepsun.kototoro.favourites.ui.vault

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.plus
import org.skepsun.kototoro.core.db.MangaDatabase
import org.skepsun.kototoro.core.db.TABLE_FAVOURITE_CATEGORIES
import org.skepsun.kototoro.core.db.TABLE_FAVOURITES
import org.skepsun.kototoro.core.db.TABLE_MANGA
import org.skepsun.kototoro.core.db.TABLE_MANGA_TAGS
import org.skepsun.kototoro.core.db.TABLE_TAGS
import org.skepsun.kototoro.core.db.entity.toContent
import org.skepsun.kototoro.core.prefs.ListMode
import org.skepsun.kototoro.core.ui.BaseViewModel
import org.skepsun.kototoro.favourites.domain.FavouritesRepository
import org.skepsun.kototoro.list.domain.ContentListMapper
import org.skepsun.kototoro.list.ui.model.ContentGridModel
import javax.inject.Inject

/**
 * The vault shelf: the works of the system vault category (`is_vault = 1`) mapped onto the
 * same grid cards the favourites pages draw, so the vault reads as another library shelf.
 *
 * The list is Room-invalidation driven (the tables the favourites content query listens to)
 * plus the shared display-change feed, so moving a work out refreshes the shelf on its own.
 */
@HiltViewModel
class VaultViewModel @Inject constructor(
    private val db: MangaDatabase,
    private val favouritesRepository: FavouritesRepository,
    private val contentListMapper: ContentListMapper,
) : BaseViewModel() {

    private var vaultCategoryId: Long? = null

    /** Works offered by the "add works" picker: favourites and read history outside the vault. */
    data class VaultCandidate(val id: Long, val title: String, val coverUrl: String)

    private val pickerOpen = kotlinx.coroutines.flow.MutableStateFlow(false)

    fun setPickerOpen(open: Boolean) {
        pickerOpen.value = open
    }

    val candidates: StateFlow<List<VaultCandidate>> = pickerOpen
        .flatMapLatest { open ->
            if (!open) {
                kotlinx.coroutines.flow.flowOf(emptyList())
            } else {
                merge(
                    db.invalidationTracker.createFlow(
                        TABLE_FAVOURITES,
                        TABLE_FAVOURITE_CATEGORIES,
                        TABLE_MANGA,
                        emitInitialState = true,
                    ).map { Unit },
                    contentListMapper.observeDisplayChanges(),
                ).mapLatest { buildCandidates() }
            }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope + Dispatchers.Default, SharingStarted.WhileSubscribed(5_000), emptyList())

    val items: StateFlow<List<ContentGridModel>> = merge(
        db.invalidationTracker.createFlow(
            TABLE_FAVOURITES,
            TABLE_FAVOURITE_CATEGORIES,
            TABLE_MANGA,
            TABLE_TAGS,
            TABLE_MANGA_TAGS,
            emitInitialState = true,
        ).map { Unit },
        contentListMapper.observeDisplayChanges(),
    ).mapLatest {
        buildCards()
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope + Dispatchers.Default, SharingStarted.WhileSubscribed(5_000), emptyList())

    /**
     * Takes the works out of the vault: their favourite entry in the vault category is removed
     * (the data layer recomputes `manga.vault_hidden`), which is exactly the "remove from
     * category" write path the favourites pages use.
     */
    fun removeFromVault(mangaIds: Collection<Long>) {
        launchJob(Dispatchers.Default) {
            val categoryId = vaultCategoryId
                ?: db.getFavouriteCategoriesDao().findVaultCategory()?.categoryId?.toLong()
                ?: return@launchJob
            favouritesRepository.removeFromCategory(categoryId, mangaIds)
        }
    }

    /**
     * Stores already-favourited works into the vault category. The favourite write path
     * recomputes `manga.vault_hidden`, so the works disappear from every external surface at once.
     */
    fun addToVault(mangaIds: Collection<Long>) {
        launchJob(Dispatchers.Default) {
            val categoryId = vaultCategoryId
                ?: db.getFavouriteCategoriesDao().findVaultCategory()?.categoryId?.toLong()
                ?: return@launchJob
            val contents = db.getMangaDao().findWithTagsByIds(mangaIds).map { it.toContent() }
            if (contents.isEmpty()) return@launchJob
            favouritesRepository.addToCategory(categoryId, contents)
        }
    }

    private suspend fun buildCandidates(): List<VaultCandidate> {
        val vaultId = db.getFavouriteCategoriesDao().findVaultCategory()?.categoryId?.toLong()
        val vaultIds = vaultId
            ?.let { db.getFavouritesDao().findActive(it).mapTo(HashSet()) { e -> e.mangaId } }
            ?: emptySet()
        // Favourites first, then anything with reading history: a work never opened or
        // favourited has no local row to hide, so it cannot enter the vault anyway.
        val ids = (
            db.getFavouritesDao().findAllActiveEntries().map { it.mangaId } +
                db.getHistoryDao().findActiveMangaIds()
            ).distinct().filter { it !in vaultIds }
        if (ids.isEmpty()) return emptyList()
        return db.getMangaDao().findEntitiesByIds(ids)
            .sortedBy { it.title.lowercase() }
            .map { VaultCandidate(it.id, it.title, it.coverUrl) }
    }

    private suspend fun buildCards(): List<ContentGridModel> {
        val category = db.getFavouriteCategoriesDao().findVaultCategory() ?: return emptyList()
        vaultCategoryId = category.categoryId.toLong()
        val entries = db.getFavouritesDao().findActive(category.categoryId.toLong())
        if (entries.isEmpty()) {
            return emptyList()
        }
        val mangaIds = entries.map { it.mangaId }.distinct()
        val contentsById = db.getMangaDao().findWithTagsByIds(mangaIds)
            .associate { it.manga.id to it.toContent() }
        val manga = mangaIds.mapNotNull { contentsById[it] }
        // Every card in the vault is a favourite, so the heart badge would carry no information
        // (the same deviation the favourites card mapper documents for its own shelf).
        return contentListMapper.toListModelList(
            manga = manga,
            mode = ListMode.GRID,
            flags = ContentListMapper.NO_FAVORITE,
        ).filterIsInstance<ContentGridModel>()
    }
}
