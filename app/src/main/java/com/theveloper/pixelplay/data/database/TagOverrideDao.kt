package com.theveloper.pixelplay.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TagOverrideDao {
    @Query("SELECT * FROM tag_overrides WHERE songId = :songId")
    suspend fun getOverride(songId: String): TagOverrideEntity?

    @Query("SELECT * FROM tag_overrides WHERE songId = :songId")
    fun getOverrideFlow(songId: String): Flow<TagOverrideEntity?>

    @Query("SELECT * FROM tag_overrides")
    suspend fun getAllOverrides(): List<TagOverrideEntity>

    @Query("SELECT songId FROM tag_overrides")
    suspend fun getAllOverrideIds(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOverride(entity: TagOverrideEntity)

    @Query("DELETE FROM tag_overrides WHERE songId = :songId")
    suspend fun deleteOverride(songId: String)

    @Query("DELETE FROM tag_overrides")
    suspend fun deleteAllOverrides()
}