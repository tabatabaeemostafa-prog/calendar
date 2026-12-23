package com.example.shamsicalendar.data.reminder

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [Reminder::class],
    version = 2,
    exportSchema = false
)
@TypeConverters(ReminderConverters::class)
abstract class ReminderDatabase : RoomDatabase() {

    abstract fun reminderDao(): ReminderDao

    companion object {
        private const val DATABASE_NAME = "reminders.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `reminders_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `date` TEXT NOT NULL,
                        `time` TEXT NOT NULL,
                        `repeatType` TEXT NOT NULL,
                        `repeatInterval` INTEGER,
                        `repeatUnit` TEXT,
                        `selectedWeekDays` TEXT NOT NULL,
                        `endDate` TEXT,
                        `endTime` TEXT,
                        `notificationMethod` TEXT NOT NULL,
                        `remindBefore` INTEGER NOT NULL,
                        `isEnabled` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `reminders_new` (
                        `id`, `title`, `description`, `date`, `time`, `repeatType`,
                        `repeatInterval`, `repeatUnit`, `selectedWeekDays`, `endDate`,
                        `endTime`, `notificationMethod`, `remindBefore`, `isEnabled`,
                        `createdAt`, `updatedAt`
                    )
                    SELECT
                        `id`, `title`, `description`, `date`, `time`,
                        CASE `repeatType`
                            WHEN 'DAILY' THEN 'DATE'
                            WHEN 'MONTHLY' THEN 'DATE'
                            WHEN 'YEARLY' THEN 'DATE'
                            WHEN 'WEEKLY' THEN 'WEEK'
                            WHEN 'HOURLY' THEN 'TIME'
                            WHEN 'MINUTE' THEN 'TIME'
                            ELSE `repeatType`
                        END,
                        `repeatInterval`, `repeatUnit`, `selectedWeekDays`, `endDate`,
                        `endTime`, `notificationMethod`, `remindBefore`, `isEnabled`,
                        `createdAt`, `updatedAt`
                    FROM `reminders`
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE `reminders`")
                db.execSQL("ALTER TABLE `reminders_new` RENAME TO `reminders`")
            }
        }

        @Volatile
        private var instance: ReminderDatabase? = null

        fun getInstance(context: Context): ReminderDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ReminderDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
