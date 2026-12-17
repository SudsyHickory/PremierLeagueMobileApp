package com.example.premierleagueapp.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow


@Dao
abstract class MemoryDao {


    @Transaction
    @Query("SELECT * FROM memories ORDER BY created_at DESC, id DESC")
    abstract fun observeAll(): Flow<List<MemoryWithMedia>>

    @Transaction
    @Query("SELECT * FROM memories WHERE id = :id")
    abstract fun observeById(id: Long): Flow<MemoryWithMedia?>

    @Transaction
    @Query("SELECT * FROM memories WHERE id = :id")
    abstract suspend fun getById(id: Long): MemoryWithMedia?


    @Transaction
    open suspend fun save(memory: MemoryEntity, media: List<MemoryMediaEntity>): Long {
        val memoryId = if (memory.id == 0L) {
            insertMemory(memory)
        } else {
            require(updateMemory(memory) == 1) { "Memory ${memory.id} does not exist" }
            deleteMediaOf(memory.id)
            memory.id
        }
        insertMedia(media.map { it.copy(id = 0, memoryId = memoryId) })
        return memoryId
    }

    @Query("DELETE FROM memories WHERE id = :id")
    abstract suspend fun delete(id: Long): Int

    @Insert
    protected abstract suspend fun insertMemory(memory: MemoryEntity): Long

    @Update
    protected abstract suspend fun updateMemory(memory: MemoryEntity): Int

    @Insert
    protected abstract suspend fun insertMedia(media: List<MemoryMediaEntity>)

    @Query("DELETE FROM memory_media WHERE memory_id = :memoryId")
    protected abstract suspend fun deleteMediaOf(memoryId: Long)
}
