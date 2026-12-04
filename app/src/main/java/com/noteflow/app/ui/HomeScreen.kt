@file:OptIn(ExperimentalMaterial3Api::class)

package com.noteflow.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.noteflow.app.data.Note
import kotlinx.coroutines.launch

private val NewFolderIcon = ImageVector.Builder("NewFolder", 24.dp, 24.dp, 24f, 24f)
    .addPath(
        PathParser().parsePathString(
            "M20,6h-8l-2,-2H4C2.9,4 2.01,4.9 2.01,6L2,18c0,1.1 0.9,2 2,2h16c1.1,0 2,-0.9 2,-2V8C22,6.9 21.1,6 20,6zM19,14h-3v3h-2v-3h-3v-2h3V9h2v3h3V14z"
        ).toNodes(),
        fill = SolidColor(Color.Black)
    ).build()

@Composable
fun HomeScreen(
    vm: HomeViewModel,
    onOpenNote: (noteId: Long, folderId: Long) -> Unit,
    onManageFolders: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val notes by vm.notes.collectAsStateWithLifecycle()
    val folders by vm.folders.collectAsStateWithLifecycle()
    val filter by vm.filter.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var creatingFolder by remember { mutableStateOf(false) }

    fun closeThen(action: () -> Unit) = scope.launch { drawerState.close(); action() }

    val title = when (val f = filter) {
        NoteFilter.All -> "All Notes"
        NoteFilter.Pinned -> "Pinned Notes"
        is NoteFilter.InFolder -> folders.find { it.id == f.id }?.name ?: "Folder"
    }
    val openFolderId = (filter as? NoteFilter.InFolder)?.id
    val subFolders = if (query.isBlank() && filter != NoteFilter.Pinned) folders.filter { it.parentId == openFolderId } else emptyList()

    BackHandler(enabled = openFolderId != null) { vm.goUp() }

    @Composable
    fun card(n: Note, modifier: Modifier) = NoteCard(
        note = n, modifier = modifier,
        onClick = { onOpenNote(n.id, n.folderId ?: 0L) },
        onTogglePin = { vm.togglePin(n) },
        onDelete = {
            vm.delete(n)
            scope.launch {
                val r = snackbar.showSnackbar("Moved to Recently Deleted", "Undo", duration = SnackbarDuration.Short)
                if (r == SnackbarResult.ActionPerformed) vm.restore(n.id)
            }
        }
    )

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(12.dp)) {
                    Text("NoteFlow", style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(16.dp))
                    NavigationDrawerItem(label = { Text("All Notes") }, icon = { Icon(Icons.Filled.Home, null) },
                        selected = filter == NoteFilter.All, onClick = { closeThen { vm.setFilter(NoteFilter.All) } })
                    NavigationDrawerItem(label = { Text("Pinned Notes") }, icon = { Icon(Icons.Filled.Star, null) },
                        selected = filter == NoteFilter.Pinned, onClick = { closeThen { vm.setFilter(NoteFilter.Pinned) } })

                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    NavigationDrawerItem(label = { Text("Manage folders") }, icon = { Icon(Icons.Filled.Edit, null) },
                        selected = false, onClick = { closeThen(onManageFolders) })

                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    NavigationDrawerItem(label = { Text("Recently Deleted") }, icon = { Icon(Icons.Filled.Delete, null) },
                        selected = false, onClick = { closeThen(onOpenTrash) })
                    NavigationDrawerItem(label = { Text("Settings") }, icon = { Icon(Icons.Filled.Settings, null) },
                        selected = false, onClick = { closeThen(onOpenSettings) })
                }
            }
        }
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbar) },
            topBar = {
                TopAppBar(
                    title = { Text(title) },
                    navigationIcon = {
                        if (openFolderId != null) IconButton(onClick = vm::goUp) { Icon(Icons.Filled.ArrowBack, "Back") }
                        else IconButton(onClick = { scope.launch { drawerState.open() } }) { Icon(Icons.Filled.Menu, "Open menu") }
                    }
                )
            },
            bottomBar = {
                BottomAppBar {
                    IconButton(onClick = { creatingFolder = true }) { Icon(NewFolderIcon, "New folder") }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { onOpenNote(0L, openFolderId ?: 0L) }) { Icon(Icons.Filled.Edit, "New note") }
                }
            }
        ) { padding ->
            Column(Modifier.padding(padding)) {
                OutlinedTextField(
                    value = query, onValueChange = vm::setQuery,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    singleLine = true, shape = RoundedCornerShape(28.dp),
                    placeholder = { Text("Search notes") },
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) IconButton(onClick = { vm.setQuery("") }) { Icon(Icons.Filled.Close, "Clear search") }
                    }
                )
                if (notes.isEmpty() && subFolders.isEmpty()) {
                    EmptyState(if (query.isNotBlank()) "No notes match your search." else "No notes here yet.\nTap the pencil icon to write one.")
                } else {
                    val pinned = notes.filter { it.isPinned }
                    val others = notes.filter { !it.isPinned }
                    LazyColumn(contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (subFolders.isNotEmpty()) {
                            item { SectionHeader("Folders") }
                            items(subFolders, key = { "folder${it.id}" }) { f ->
                                FolderCard(f, f.name, onOpen = { vm.setFilter(NoteFilter.InFolder(f.id)) },
                                    onRename = { vm.renameFolder(f.id, it) }, onDelete = { vm.deleteFolder(f.id) },
                                    modifier = Modifier.animateItem())
                            }
                        }
                        if (pinned.isNotEmpty() && filter != NoteFilter.Pinned) item { SectionHeader("Pinned") }
                        items(pinned, key = { it.id }) { n -> card(n, Modifier.animateItem()) }
                        if (others.isNotEmpty() && (pinned.isNotEmpty() || subFolders.isNotEmpty())) item { SectionHeader("Notes") }
                        items(others, key = { it.id }) { n -> card(n, Modifier.animateItem()) }
                    }
                }
            }
        }
    }

    if (creatingFolder) NameDialog(if (openFolderId != null) "New folder in $title" else "New folder", "", "Create",
        onConfirm = { vm.addFolder(it); creatingFolder = false }, onDismiss = { creatingFolder = false })
}
