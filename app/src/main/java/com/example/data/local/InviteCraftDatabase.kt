package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [DraftEntity::class],
  version = 2,
  exportSchema = false,
)
abstract class InviteCraftDatabase : RoomDatabase() {
  abstract fun draftDao(): DraftDao

  companion object {
    val MIGRATION_1_2: Migration =
      object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL("ALTER TABLE invitation_drafts ADD COLUMN eventDateMillis INTEGER")
          db.execSQL("ALTER TABLE invitation_drafts ADD COLUMN eventHour INTEGER")
          db.execSQL("ALTER TABLE invitation_drafts ADD COLUMN eventMinute INTEGER")
          db.execSQL(
            "ALTER TABLE invitation_drafts ADD COLUMN use24HourFormat INTEGER NOT NULL DEFAULT 0",
          )
        }
      }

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
              .addMigrations(MIGRATION_1_2)
              .build()
              .also { instance = it }
        }
  }
}
