package com.penagaya.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.penagaya.data.database.dao.ActivityDao
import com.penagaya.data.database.dao.NoteDao
import com.penagaya.data.database.dao.UserProfileDao
import com.penagaya.data.database.entity.Activity
import com.penagaya.data.database.entity.Note
import com.penagaya.data.database.entity.UserProfile

@Database(entities = [UserProfile::class, Activity::class, Note::class], version = 8, exportSchema = false)
abstract class PenagayaDatabase : RoomDatabase() {

    abstract fun userProfileDao(): UserProfileDao
    abstract fun activityDao(): ActivityDao
    abstract fun noteDao(): NoteDao

    companion object {
        @Volatile
        private var INSTANCE: PenagayaDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE user_profile ADD COLUMN pejabatKuaName TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE user_profile ADD COLUMN pejabatKuaNip TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE user_profile ADD COLUMN pejabatKuaJabatan TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE user_profile ADD COLUMN lokasi TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE user_profile ADD COLUMN penyuluhName TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE user_profile ADD COLUMN penyuluhNip TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE user_profile ADD COLUMN jabatanPegawai TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("""
                    CREATE TABLE notes (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        content TEXT NOT NULL,
                        iconName TEXT NOT NULL,
                        color TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                """)
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE notes ADD COLUMN alignment TEXT NOT NULL DEFAULT 'Start'")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE notes ADD COLUMN textSize REAL NOT NULL DEFAULT 16.0")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE notes ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE activities ADD COLUMN quantity TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getDatabase(context: Context): PenagayaDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    PenagayaDatabase::class.java,
                    "penagaya_database"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8)
                 .fallbackToDestructiveMigrationOnDowngrade()
                 .build()
                INSTANCE = instance
                instance
            }
        }
    }
} 