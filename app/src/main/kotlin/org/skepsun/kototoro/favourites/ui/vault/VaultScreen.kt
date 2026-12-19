// Shiori change (Kototoro devel fork): the private vault shelf screen.
package org.skepsun.kototoro.favourites.ui.vault

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.shape.RoundedCornerShape
import coil3.compose.AsyncImage
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.skepsun.kototoro.R
import org.skepsun.kototoro.list.ui.compose.KototoroContentCardGrid
import org.skepsun.kototoro.list.ui.model.ContentGridModel

/**
 * The private vault shelf: the vault category's works drawn with the same grid cards the
 * favourites pages use ([KototoroContentCardGrid]), each opening its details on tap; a long
 * press takes the work out of the vault (removes it from the vault category).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultScreen(
    viewModel: VaultViewModel,
    onNavigateUp: () -> Unit,
    onOpenContent: (ContentGridModel) -> Unit,
    modifier: Modifier = Modifier,
) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    val candidates by viewModel.candidates.collectAsStateWithLifecycle()
    var pickerOpen by remember { mutableStateOf(false) }
    val selectedIds = remember { mutableStateOf(setOf<Long>()) }
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.vault_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateUp) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {
                        selectedIds.value = emptySet()
                        viewModel.setPickerOpen(true)
                        pickerOpen = true
                    }) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = stringResource(R.string.vault_add),
                        )
                    }
                },
            )
        },
    ) { padding ->
        if (items.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.vault_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp),
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 110.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(items, key = { it.id }) { item ->
                    VaultWorkCell(
                        card = item,
                        onOpen = { onOpenContent(item) },
                        onRemoveFromVault = { viewModel.removeFromVault(listOf(item.id)) },
                    )
                }
            }
        }
    }
    if (pickerOpen) {
        AlertDialog(
            onDismissRequest = {
                pickerOpen = false
                viewModel.setPickerOpen(false)
            },
            title = { Text(stringResource(R.string.vault_add)) },
            text = {
                if (candidates.isEmpty()) {
                    Text(stringResource(R.string.vault_add_empty))
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                        lazyItems(candidates, key = { it.id }) { candidate ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedIds.value = if (candidate.id in selectedIds.value) {
                                            selectedIds.value - candidate.id
                                        } else {
                                            selectedIds.value + candidate.id
                                        }
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = candidate.id in selectedIds.value,
                                    onCheckedChange = { checked ->
                                        selectedIds.value = if (checked) {
                                            selectedIds.value + candidate.id
                                        } else {
                                            selectedIds.value - candidate.id
                                        }
                                    },
                                )
                                // Shiori change (Kototoro devel fork): cover thumbnail so works
                                // are recognizable in the picker, not just a bare title.
                                AsyncImage(
                                    model = candidate.coverUrl,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(width = 36.dp, height = 50.dp)
                                        .clip(RoundedCornerShape(6.dp)),
                                    contentScale = ContentScale.Crop,
                                )
                                Text(
                                    text = candidate.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 2,
                                    modifier = Modifier.padding(start = 10.dp),
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = selectedIds.value.isNotEmpty(),
                    onClick = {
                        viewModel.addToVault(selectedIds.value)
                        pickerOpen = false
                        viewModel.setPickerOpen(false)
                    },
                ) {
                    Text(stringResource(R.string.vault_add_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    pickerOpen = false
                    viewModel.setPickerOpen(false)
                }) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun VaultWorkCell(
    card: ContentGridModel,
    onOpen: () -> Unit,
    onRemoveFromVault: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Box {
        KototoroContentCardGrid(
            item = card,
            sharedTransitionEnabled = false,
            cellContentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp),
            onClick = { onOpen() },
            onLongClick = { menuOpen = true },
        )
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.vault_remove)) },
                onClick = {
                    menuOpen = false
                    onRemoveFromVault()
                },
            )
        }
    }
}
