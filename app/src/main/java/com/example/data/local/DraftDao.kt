package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DraftDao {
  @Query("SELECT * FROM invitation_drafts ORDER BY updatedAtMillis DESC")
  fun observeAllDrafts(): Flow<List<DraftEntity>>

  @Query("SELECT * FROM invitation_drafts WHERE id = :id LIMIT 1")
  suspend fun getDraftById(id: String): DraftEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertDraft(draft: DraftEntity)

  @Query("DELETE FROM invitation_drafts WHERE id = :id")
  suspend fun deleteDraftById(id: String)
}
