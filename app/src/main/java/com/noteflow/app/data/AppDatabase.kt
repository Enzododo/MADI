package com.noteflow.app.data

import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {
    @Query(
        """SELECT * FROM notes
           WHERE isDeleted = 0
             AND (:folderId IS NULL OR folderId = :folderId)
             AND (:pinnedOnly = 0 OR isPinned = 1)
             AND (title LIKE '%' || :query || '%' OR content LIKE '%' || :query || '%')
           ORDER BY isPinned DESC, updatedAt DESC"""
    )
    fun observeNotes(query: String, folderId: Long?, pinnedOnly: Boolean): Flow<List<Note>>

    @Query("SELECT * FROM notes WHERE isDeleted = 1 ORDER BY deletedAt DESC")
    fun observeDeleted(): Flow<List<Note>>

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun getById(id: Long): Note?

    @Insert suspend fun insert(note: Note): Long

    @Query("UPDATE notes SET title=:title, content=:content, folderId=:folderId, isPinned=:pinned, updatedAt=:now WHERE id=:id")
    suspend fun save(id: Long, title: String, content: String, folderId: Long?, pinned: Boolean, now: Long)

    @Query("UPDATE notes SET isPinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean)

    @Query("UPDATE notes SET isDeleted = 1, deletedAt = :now WHERE id = :id")
    suspend fun softDelete(id: Long, now: Long)

    @Query("UPDATE notes SET isDeleted = 0, deletedAt = NULL WHERE id = :id")
    suspend fun restore(id: Long)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteForever(id: Long)

    @Query("DELETE FROM notes WHERE isDeleted = 1")
    suspend fun emptyTrash()
}

@Dao
interface FolderDao {
    @Query("SELECT * FROM folders ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<Folder>>

    @Insert suspend fun insert(folder: Folder): Long

    @Query("UPDATE folders SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)

    @Query("DELETE FROM folders WHERE id = :id")
    suspend fun delete(id: Long)
}

@Database(entities = [Note::class, Folder::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
    abstract fun folderDao(): FolderDao
}
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE folders ADD COLUMN parentId INTEGER REFERENCES folders(id) ON DELETE SET NULL")
        db.execSQL("CREATE INDEX index_folders_parentId ON folders(parentId)")
    }
}
