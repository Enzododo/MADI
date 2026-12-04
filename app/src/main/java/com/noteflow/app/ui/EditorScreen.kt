@file:OptIn(ExperimentalMaterial3Api::class)

package com.noteflow.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun EditorScreen(vm: EditorViewModel, onBack: () -> Unit) {
    val folders by vm.folders.collectAsStateWithLifecycle()
    var menuOpen by remember { mutableStateOf(false) }

    fun leave() { vm.flush(); onBack() }
    BackHandler { leave() }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { vm.flush() }

    val transparent = TextFieldDefaults.colors(
        focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
        focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(when (vm.status) { SaveStatus.Saving -> "Saving…"; SaveStatus.Saved -> "Saved"; SaveStatus.Idle -> "" },
                        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.outline)
                },
                navigationIcon = { IconButton(onClick = ::leave) { Icon(Icons.Filled.ArrowBack, "Back") } },
                actions = {
                    IconButton(onClick = vm::togglePin) {
                        Icon(Icons.Filled.Star, if (vm.isPinned) "Unpin" else "Pin",
                            tint = if (vm.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
                    }
                    Box {
                        IconButton(onClick = { menuOpen = true }) { Icon(Icons.Filled.MoreVert, "More options") }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            Text("Move to folder", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
                            DropdownMenuItem(text = { Text("No folder") },
                                trailingIcon = { if (vm.folderId == null) Icon(Icons.Filled.Check, null) },
                                onClick = { vm.moveToFolder(null); menuOpen = false })
                            folders.withPaths().forEach { (f, path) ->
                                DropdownMenuItem(text = { Text(path) },
                                    trailingIcon = { if (vm.folderId == f.id) Icon(Icons.Filled.Check, null) },
                                    onClick = { vm.moveToFolder(f.id); menuOpen = false })
                            }
                            HorizontalDivider()
                            DropdownMenuItem(text = { Text("Delete note") }, leadingIcon = { Icon(Icons.Filled.Delete, null) },
                                onClick = { menuOpen = false; vm.deleteNote(onBack) })
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (!vm.loaded) return@Scaffold
        Column(Modifier.padding(padding).fillMaxSize().imePadding()) {
            TextField(
                value = vm.title, onValueChange = vm::onTitleChange, colors = transparent,
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                placeholder = { Text("Title", fontSize = 24.sp, fontWeight = FontWeight.Bold) },
                textStyle = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
            )
            if (vm.createdAt > 0) {
                Text("Created ${formatDate(vm.createdAt)}",
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.padding(horizontal = 16.dp))
            }
            TextField(
                value = vm.content, onValueChange = vm::onContentChange,
                colors = transparent,
                modifier = Modifier.fillMaxWidth().weight(1f),
                placeholder = { Text("Start writing…") },
                textStyle = MaterialTheme.typography.bodyLarge
            )
        }
    }
}
