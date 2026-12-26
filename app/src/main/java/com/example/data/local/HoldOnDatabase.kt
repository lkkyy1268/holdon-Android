package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        CollectionEntity::class,
        TagEntity::class,
        SavedItemEntity::class,
        ItemTagCrossRef::class,
        ItemImageEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class HoldOnDatabase : RoomDatabase() {
    abstract fun holdOnDao(): HoldOnDao

    companion object {
        @Volatile
        private var INSTANCE: HoldOnDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `item_images` (
                        `id` TEXT NOT NULL,
                        `itemId` TEXT NOT NULL,
                        `filePath` TEXT NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`itemId`) REFERENCES `saved_items`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_item_images_itemId` ON `item_images` (`itemId`)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `saved_items` ADD COLUMN `reminderAt` INTEGER")
                db.execSQL("ALTER TABLE `saved_items` ADD COLUMN `ocrText` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `saved_items` ADD COLUMN `normalizedUrl` TEXT NOT NULL DEFAULT ''")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_saved_items_normalizedUrl` ON `saved_items` (`normalizedUrl`)")
            }
        }

        fun getInstance(context: Context): HoldOnDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HoldOnDatabase::class.java,
                    "holdon_vault.db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
