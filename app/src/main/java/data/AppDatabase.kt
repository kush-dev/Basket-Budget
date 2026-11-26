package com.example.grocerybudget.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [User::class, Trip::class, TripItem::class, ProductMemory::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao
    abstract fun tripDao(): TripDao
    abstract fun productMemoryDao(): ProductMemoryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "grocery_budget.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}

private val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `trips` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`userId` INTEGER NOT NULL, " +
                    "`budgetCents` INTEGER NOT NULL, " +
                    "`alertPercent` INTEGER NOT NULL, " +
                    "`store` TEXT NOT NULL, " +
                    "`status` TEXT NOT NULL, " +
                    "`startedAt` INTEGER NOT NULL, " +
                    "`finishedAt` INTEGER)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_trips_userId` ON `trips` (`userId`)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `trip_items` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`tripId` INTEGER NOT NULL, " +
                    "`name` TEXT NOT NULL, " +
                    "`priceCents` INTEGER, " +
                    "`estimateCents` INTEGER, " +
                    "`byWeight` INTEGER NOT NULL, " +
                    "`quantity` INTEGER NOT NULL, " +
                    "`weightGrams` INTEGER NOT NULL, " +
                    "`inBasket` INTEGER NOT NULL, " +
                    "`planned` INTEGER NOT NULL, " +
                    "`onSpecial` INTEGER NOT NULL, " +
                    "`addedAt` INTEGER NOT NULL, " +
                    "`position` INTEGER NOT NULL)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_trip_items_tripId` ON `trip_items` (`tripId`)")
    }
}

private val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `product_memory` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`userId` INTEGER NOT NULL, " +
                    "`nameKey` TEXT NOT NULL, " +
                    "`name` TEXT NOT NULL, " +
                    "`priceCents` INTEGER NOT NULL, " +
                    "`byWeight` INTEGER NOT NULL, " +
                    "`lastPaidAt` INTEGER NOT NULL, " +
                    "`store` TEXT NOT NULL, " +
                    "`suggested` INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_product_memory_userId_nameKey` " +
                    "ON `product_memory` (`userId`, `nameKey`)"
        )

        // Fill the memory from items already priced in the basket (latest price wins).
        // Items that were unplanned become suggestions.
        db.execSQL(
            "INSERT OR REPLACE INTO `product_memory` " +
                    "(`userId`, `nameKey`, `name`, `priceCents`, `byWeight`, `lastPaidAt`, `store`, `suggested`) " +
                    "SELECT t.`userId`, lower(trim(i.`name`)), trim(i.`name`), i.`priceCents`, i.`byWeight`, " +
                    "CASE WHEN i.`addedAt` > 0 THEN i.`addedAt` ELSE COALESCE(t.`finishedAt`, t.`startedAt`) END, " +
                    "t.`store`, CASE WHEN i.`planned` = 0 THEN 1 ELSE 0 END " +
                    "FROM `trip_items` i JOIN `trips` t ON t.`id` = i.`tripId` " +
                    "WHERE i.`inBasket` = 1 AND i.`priceCents` IS NOT NULL AND trim(i.`name`) <> '' " +
                    "ORDER BY CASE WHEN i.`addedAt` > 0 THEN i.`addedAt` ELSE COALESCE(t.`finishedAt`, t.`startedAt`) END ASC"
        )
    }
}