package com.noteflow.app.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class NoteRepository(db: AppDatabase) {
    private val notes = db.noteDao()
    private val folderDao = db.folderDao()
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val folders = folderDao.observeAll()
    val deleted = notes.observeDeleted()

    fun observeNotes(query: String, folderId: Long?, pinnedOnly: Boolean) =
        notes.observeNotes(query, folderId, pinnedOnly)

    suspend fun getNote(id: Long) = notes.getById(id)
    suspend fun addNote(note: Note) = notes.insert(note)
    suspend fun saveNote(id: Long, title: String, content: String, folderId: Long?, pinned: Boolean, now: Long) =
        notes.save(id, title, content, folderId, pinned, now)

    suspend fun setPinned(id: Long, pinned: Boolean) = notes.setPinned(id, pinned)
    suspend fun softDelete(id: Long) = notes.softDelete(id, System.currentTimeMillis())
    suspend fun restore(id: Long) = notes.restore(id)
    suspend fun deleteForever(id: Long) = notes.deleteForever(id)
    suspend fun emptyTrash() = notes.emptyTrash()

    suspend fun addFolder(name: String, parentId: Long? = null) = folderDao.insert(Folder(name = name.trim(), parentId = parentId))
    suspend fun renameFolder(id: Long, name: String) = folderDao.rename(id, name.trim())
    suspend fun deleteFolder(id: Long) = folderDao.delete(id)
}
