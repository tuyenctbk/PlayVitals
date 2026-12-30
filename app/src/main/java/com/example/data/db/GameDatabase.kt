package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.GameItem
import com.example.data.model.GameSession
import com.example.data.model.ReflexScore

@Database(
    entities = [GameItem::class, GameSession::class, ReflexScore::class],
    version = 4,
    exportSchema = false
)
abstract class GameDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao

    companion object {
        @Volatile
        private var INSTANCE: GameDatabase? = null

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE games ADD COLUMN profilePreset TEXT NOT NULL DEFAULT 'GLOBAL_DEFAULT'")
                db.execSQL("ALTER TABLE games ADD COLUMN customHudStyle TEXT")
                db.execSQL("ALTER TABLE games ADD COLUMN hudStartMinimized INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE games ADD COLUMN clearRamOnLaunch INTEGER")
                db.execSQL("ALTER TABLE games ADD COLUMN dndOnLaunch INTEGER")
                db.execSQL("ALTER TABLE games ADD COLUMN keepScreenAwake INTEGER")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE sessions ADD COLUMN notes TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE sessions ADD COLUMN matchTagsCsv TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): GameDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    GameDatabase::class.java,
                    "game_launcher.db"
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4)
                    .fallbackToDestructiveMigration(true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
