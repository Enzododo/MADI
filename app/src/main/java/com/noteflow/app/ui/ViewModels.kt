package com.noteflow.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.noteflow.app.data.Note
import com.noteflow.app.data.NoteRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

sealed interface NoteFilter {
    data object All : NoteFilter
    data object Pinned : NoteFilter
    data class InFolder(val id: Long) : NoteFilter
}

class HomeViewModel(private val repo: NoteRepository) : ViewModel() {
    val filter = MutableStateFlow<NoteFilter>(NoteFilter.All)
    val query = MutableStateFlow("")

    @OptIn(ExperimentalCoroutinesApi::class)
    val notes = combine(filter, query) { f, q -> f to q }
        .flatMapLatest { (f, q) -> repo.observeNotes(q.trim(), (f as? NoteFilter.InFolder)?.id, f is NoteFilter.Pinned) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val folders = repo.folders.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            combine(repo.folders, filter) { fs, f -> fs to f }.collect { (fs, f) ->
                if (f is NoteFilter.InFolder && fs.none { it.id == f.id }) filter.value = NoteFilter.All
            }
        }
    }

    fun setFilter(f: NoteFilter) { filter.value = f }
    fun setQuery(q: String) { query.value = q }
    fun addFolder(name: String) = viewModelScope.launch { repo.addFolder(name, (filter.value as? NoteFilter.InFolder)?.id) }
    fun goUp() {
        val f = filter.value as? NoteFilter.InFolder ?: return
        filter.value = folders.value.find { it.id == f.id }?.parentId?.let { NoteFilter.InFolder(it) } ?: NoteFilter.All
    }

    fun renameFolder(id: Long, name: String) = viewModelScope.launch { repo.renameFolder(id, name) }
    fun deleteFolder(id: Long) = viewModelScope.launch { repo.deleteFolder(id) }
    fun togglePin(n: Note) = viewModelScope.launch { repo.setPinned(n.id, !n.isPinned) }
    fun delete(n: Note) = viewModelScope.launch { repo.softDelete(n.id) }
    fun restore(id: Long) = viewModelScope.launch { repo.restore(id) }
}

enum class SaveStatus { Idle, Saving, Saved }

@OptIn(FlowPreview::class)
class EditorViewModel(
    private val repo: NoteRepository,
    noteId: Long,
    initialFolderId: Long?
) : ViewModel() {
    var title by mutableStateOf(""); private set
    var content by mutableStateOf(""); private set
    var folderId by mutableStateOf(initialFolderId); private set
    var isPinned by mutableStateOf(false); private set
    var createdAt by mutableLongStateOf(0L); private set
    var status by mutableStateOf(SaveStatus.Idle); private set
    var loaded by mutableStateOf(noteId == 0L); private set

    val folders = repo.folders.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var id = noteId
    private var discarded = false
    private val mutex = Mutex()
    private val edits = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    init {
        edits.debounce(500).onEach { persist() }.launchIn(viewModelScope)
        if (noteId != 0L) viewModelScope.launch {
            repo.getNote(noteId)?.let { n ->
                title = n.title; content = n.content; folderId = n.folderId
                isPinned = n.isPinned; createdAt = n.createdAt
            }
            loaded = true
        }
    }

    fun onTitleChange(v: String) { title = v; markDirty() }

    fun onContentChange(v: String) { content = v; markDirty() }
    fun togglePin() { isPinned = !isPinned; markDirty() }
    fun moveToFolder(f: Long?) { folderId = f; markDirty() }

    private fun markDirty() { status = SaveStatus.Saving; edits.tryEmit(Unit) }
    fun flush() { repo.appScope.launch { persist() } }

    private suspend fun persist() {
        mutex.withLock {
            if (discarded) return@withLock
            val now = System.currentTimeMillis()
            val text = content
            if (id == 0L) {
                if (title.isBlank() && text.isBlank()) { status = SaveStatus.Idle; return@withLock }
                id = repo.addNote(Note(title = title, content = text, folderId = folderId, isPinned = isPinned, createdAt = now, updatedAt = now))
                createdAt = now
            } else {
                repo.saveNote(id, title, text, folderId, isPinned, now)
            }
            status = SaveStatus.Saved
        }
    }

    fun deleteNote(onDone: () -> Unit) {
        viewModelScope.launch {
            persist()
            mutex.withLock {
                discarded = true
                if (id != 0L) repo.softDelete(id)
            }
            onDone()
        }
    }
}

class FoldersViewModel(private val repo: NoteRepository) : ViewModel() {
    val folders = repo.folders.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    fun add(name: String) = viewModelScope.launch { repo.addFolder(name) }
    fun rename(id: Long, name: String) = viewModelScope.launch { repo.renameFolder(id, name) }
    fun delete(id: Long) = viewModelScope.launch { repo.deleteFolder(id) }
}

class TrashViewModel(private val repo: NoteRepository) : ViewModel() {
    val notes = repo.deleted.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    fun restore(id: Long) = viewModelScope.launch { repo.restore(id) }
    fun deleteForever(id: Long) = viewModelScope.launch { repo.deleteForever(id) }
    fun emptyTrash() = viewModelScope.launch { repo.emptyTrash() }
}
