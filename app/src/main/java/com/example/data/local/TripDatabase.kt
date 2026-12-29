package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TourEntity::class,
        AttendeeEntity::class,
        PlaceEntity::class,
        ItineraryItemEntity::class,
        ExpenseEntity::class,
        ExpensePaymentEntity::class,
        ExpenseShareEntity::class,
        ContributionEntity::class,
        ChecklistItemEntity::class,
        NoteEntity::class,
        CategoryBudgetEntity::class,
        BudgetEstimateEntity::class,
        ProjectTaskEntity::class
    ],
    version = 10,
    exportSchema = false
)
@TypeConverters(TripTypeConverters::class)
abstract class TripDatabase : RoomDatabase() {
    abstract fun tripDao(): TripDao

    companion object {
        @Volatile
        private var INSTANCE: TripDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE expenses ADD COLUMN tipAmount REAL NOT NULL DEFAULT 0.0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `itinerary_items` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `tourId` INTEGER NOT NULL,
                        `dayOffset` INTEGER NOT NULL,
                        `timeLabel` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `placeId` INTEGER,
                        `notes` TEXT NOT NULL,
                        FOREIGN KEY(`tourId`) REFERENCES `tours`(`id`) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_itinerary_items_tourId` ON `itinerary_items` (`tourId`)")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE visiting_places ADD COLUMN sortOrder INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE itinerary_items ADD COLUMN estimatedCost REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE itinerary_items ADD COLUMN category TEXT NOT NULL DEFAULT 'ATTRACTION'")
                db.execSQL("ALTER TABLE expenses ADD COLUMN receiptPhotoPath TEXT")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `category_budgets` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `tourId` INTEGER NOT NULL,
                        `category` TEXT NOT NULL,
                        `estimatedAmount` REAL NOT NULL,
                        FOREIGN KEY(`tourId`) REFERENCES `tours`(`id`) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_category_budgets_tourId` ON `category_budgets` (`tourId`)")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `budget_estimate_items` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `tourId` INTEGER NOT NULL,
                        `title` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `subCategory` TEXT NOT NULL,
                        `unitCost` REAL NOT NULL,
                        `quantity` REAL NOT NULL,
                        `unitLabel` TEXT NOT NULL,
                        `dayOffset` INTEGER,
                        `placeId` INTEGER,
                        `notes` TEXT NOT NULL,
                        FOREIGN KEY(`tourId`) REFERENCES `tours`(`id`) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_budget_estimate_items_tourId` ON `budget_estimate_items` (`tourId`)")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE expenses ADD COLUMN dayOffsets TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE expenses ADD COLUMN referenceUrl TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE budget_estimate_items ADD COLUMN referenceUrl TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE tours ADD COLUMN priority TEXT NOT NULL DEFAULT 'MEDIUM'")
                db.execSQL("ALTER TABLE tours ADD COLUMN priorityColorHex INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `project_tasks` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `tourId` INTEGER NOT NULL,
                        `title` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `priority` TEXT NOT NULL,
                        `customColorHex` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `assignedAttendeeId` INTEGER,
                        `dueDayOffset` INTEGER,
                        `referenceUrl` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        FOREIGN KEY(`tourId`) REFERENCES `tours`(`id`) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_project_tasks_tourId` ON `project_tasks` (`tourId`)")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE itinerary_items ADD COLUMN reminderMinutesBefore INTEGER")
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tours ADD COLUMN startingPoint TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE tours ADD COLUMN endingPoint TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE budget_estimate_items ADD COLUMN dayOffsets TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE attendees ADD COLUMN shareWeight REAL NOT NULL DEFAULT 1.0")
            }
        }

        fun getInstance(context: Context): TripDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TripDatabase::class.java,
                    "trip_buddy_db"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                        MIGRATION_9_10
                    )
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
