package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ShopSettingsEntity::class,
        StaffEntity::class,
        TailorEntity::class,
        CategoryEntity::class,
        ProductEntity::class,
        OrderEntity::class,
        RetailSaleEntity::class,
        ExpenseEntity::class,
        DeletedBillEntity::class
    ],
    version = 7,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun atelierDao(): AtelierDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `expenses` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `amount` REAL NOT NULL,
                        `vatAmount` REAL NOT NULL,
                        `paymentMode` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `staff` TEXT NOT NULL,
                        `dateIso` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `refundAmount` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `refundReason` TEXT")
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `refundedDateIso` TEXT")
                db.execSQL("ALTER TABLE `retail_sales` ADD COLUMN `status` TEXT NOT NULL DEFAULT 'Paid'")
                db.execSQL("ALTER TABLE `retail_sales` ADD COLUMN `refundAmount` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `retail_sales` ADD COLUMN `refundReason` TEXT")
                db.execSQL("ALTER TABLE `retail_sales` ADD COLUMN `refundedDateIso` TEXT")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `deleted_bills` (
                        `billId` TEXT NOT NULL,
                        `billType` TEXT NOT NULL,
                        `deletedAtMillis` INTEGER NOT NULL,
                        `syncedToCloud` INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY(`billId`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `shop_settings` ADD COLUMN `nextOrderNumber` INTEGER NOT NULL DEFAULT 1")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `shop_settings` ADD COLUMN `website` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `shop_settings` ADD COLUMN `socialMedia` TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `discountType` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `discountValue` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `discountAmount` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `retail_sales` ADD COLUMN `discountType` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `retail_sales` ADD COLUMN `discountValue` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `retail_sales` ADD COLUMN `discountAmount` REAL NOT NULL DEFAULT 0.0")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `retail_sales` ADD COLUMN `customerName` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `retail_sales` ADD COLUMN `customerPhone` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `retail_sales` ADD COLUMN `cashAmount` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `retail_sales` ADD COLUMN `cardAmount` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `retail_sales` ADD COLUMN `transferAmount` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `retail_sales` ADD COLUMN `cashTendered` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `retail_sales` ADD COLUMN `changeDue` REAL NOT NULL DEFAULT 0.0")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "kifaf_couture_atelier.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
