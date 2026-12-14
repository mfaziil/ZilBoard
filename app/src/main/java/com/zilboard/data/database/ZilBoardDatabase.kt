package com.zilboard.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.zilboard.data.dao.ClipboardDao

@Database(
    entities = [ClipboardEntity::class],
    version = 1,
    exportSchema = false
)
abstract class ZilBoardDatabase : RoomDatabase() {

    abstract fun clipboardDao(): ClipboardDao

    companion object {
        @Volatile
        private var INSTANCE: ZilBoardDatabase? = null

        fun getInstance(context: Context): ZilBoardDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ZilBoardDatabase::class.java,
                    "zilboard_database.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}