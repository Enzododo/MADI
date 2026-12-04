@file:OptIn(ExperimentalMaterial3Api::class)

package com.noteflow.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun FoldersScreen(vm: FoldersViewModel, onBack: () -> Unit, onOpenFolder: (Long) -> Unit) {
    val folders by vm.folders.collectAsStateWithLifecycle()
    var creating by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Manage folders") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Back") } })
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = { creating = true },
                icon = { Icon(Icons.Filled.Add, null) }, text = { Text("New folder") })
        }
    ) { padding ->
        if (folders.isEmpty()) EmptyState("No folders yet.\nCreate one to organize your notes.", Modifier.padding(padding))
        else LazyColumn(Modifier.padding(padding), contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(folders.withPaths(), key = { it.first.id }) { (f, path) ->
                FolderCard(f, path, onOpen = { onOpenFolder(f.id) },
                    onRename = { vm.rename(f.id, it) }, onDelete = { vm.delete(f.id) }, modifier = Modifier.animateItem())
            }
        }
    }

    if (creating) NameDialog("New folder", "", "Create",
        onConfirm = { vm.add(it); creating = false }, onDismiss = { creating = false })
}
