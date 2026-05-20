package com.example.amparroproject.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.amparroproject.data.dao.SequenceDao
import com.example.amparroproject.data.dao.TaskPresetDao
import com.example.amparroproject.data.dao.UserDao
import com.example.amparroproject.data.dao.WagerDao
import com.example.amparroproject.data.model.ConsequenceTypeConverter
import com.example.amparroproject.data.model.PenaltyModeConverter
import com.example.amparroproject.data.model.Sequence
import com.example.amparroproject.data.model.SequenceStatusConverter
import com.example.amparroproject.data.model.SequenceTask
import com.example.amparroproject.data.model.SequenceTypeConverter
import com.example.amparroproject.data.model.SeqTaskStatusConverter
import com.example.amparroproject.data.model.TaskPreset
import com.example.amparroproject.data.model.User
import com.example.amparroproject.data.model.Wager
import com.example.amparroproject.data.model.WagerStatusConverter

/**
 * The single Room database for the app.
 *
 * Uses the Singleton pattern — call [AppDatabase.getInstance] to get
 * the shared instance. Never instantiate directly.
 */
@Database(
    entities = [Wager::class, User::class, Sequence::class, SequenceTask::class, TaskPreset::class],
    version = 4,
    exportSchema = false
)
@TypeConverters(
    WagerStatusConverter::class,
    SequenceTypeConverter::class,
    PenaltyModeConverter::class,
    SequenceStatusConverter::class,
    SeqTaskStatusConverter::class,
    ConsequenceTypeConverter::class
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun wagerDao(): WagerDao
    abstract fun userDao(): UserDao
    abstract fun sequenceDao(): SequenceDao
    abstract fun taskPresetDao(): TaskPresetDao

    companion object {
        private const val DATABASE_NAME = "amparroproject.db"

        @Volatile
        private var INSTANCE: AppDatabase? = null

        /**
         * Returns the singleton [AppDatabase] instance, creating it if needed.
         * Thread-safe via double-checked locking.
         */
        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): AppDatabase {
            return Room.databaseBuilder(
                context,
                AppDatabase::class.java,
                DATABASE_NAME
            )
                .fallbackToDestructiveMigration() // MVP: acceptable; replace with migrations pre-release
                .build()
        }
    }
}
