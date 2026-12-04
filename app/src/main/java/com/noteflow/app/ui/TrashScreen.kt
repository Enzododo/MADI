@file:OptIn(ExperimentalMaterial3Api::class)

package com.noteflow.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.noteflow.app.data.Note

@Composable
fun TrashScreen(vm: TrashViewModel, onBack: () -> Unit) {
    val notes by vm.notes.collectAsStateWithLifecycle()
    var confirmEmpty by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf<Note?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Recently Deleted") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Back") } },
                actions = {
                    TextButton(onClick = { confirmEmpty = true }, enabled = notes.isNotEmpty()) { Text("Empty trash") }
                }
            )
        }
    ) { padding ->
        if (notes.isEmpty()) EmptyState("Nothing here.\nDeleted notes will appear in this list.", Modifier.padding(padding))
        else LazyColumn(Modifier.padding(padding), contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(notes, key = { it.id }) { n ->
                Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))) {
                    Row(Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(n.title.ifBlank { "Untitled" }, style = MaterialTheme.typography.titleMedium,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(n.content.ifBlank { "No content" }, style = MaterialTheme.typography.bodyMedium, maxLines = 2,
                                overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            n.deletedAt?.let { Text("Deleted ${formatDate(it)}", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline) }
                        }
                        IconButton(onClick = { vm.restore(n.id) }) { Icon(Icons.Filled.Refresh, "Restore") }
                        IconButton(onClick = { confirmDelete = n }) { Icon(Icons.Filled.Delete, "Delete permanently") }
                    }
                }
            }
        }
    }

    if (confirmEmpty) ConfirmDialog("Empty trash?", "All ${notes.size} notes will be permanently deleted. This cannot be undone.",
        "Empty trash", onConfirm = { vm.emptyTrash(); confirmEmpty = false }, onDismiss = { confirmEmpty = false })
    confirmDelete?.let { n -> ConfirmDialog("Delete permanently?", "This note will be gone for good.",
        "Delete", onConfirm = { vm.deleteForever(n.id); confirmDelete = null }, onDismiss = { confirmDelete = null }) }
}
