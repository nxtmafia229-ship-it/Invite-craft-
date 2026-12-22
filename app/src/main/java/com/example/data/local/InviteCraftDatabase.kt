package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [DraftEntity::class],
  version = 1,
  exportSchema = false,
)
abstract class InviteCraftDatabase : RoomDatabase() {
  abstract fun draftDao(): DraftDao

  companion object {
    @Volatile private var instance: InviteCraftDatabase? = null

    fun getInstance(context: Context): InviteCraftDatabase =
      instance
        ?: synchronized(this) {
          instance
            ?: Room.databaseBuilder(
                context.applicationContext,
                InviteCraftDatabase::class.java,
                "invitecraft_studio.db",
              )
              .build()
              .also { instance = it }
        }
  }
}
