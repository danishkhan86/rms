package com.example.restaurantreviews.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [Restaurant::class, Review::class, SavedPlace::class, City::class],
    version = 4,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun restaurantDao(): RestaurantDao
    abstract fun reviewDao(): ReviewDao
    abstract fun savedPlaceDao(): SavedPlaceDao
    abstract fun cityDao(): CityDao

    companion object {
        /** v2 adds the saved_places table (Google Place IDs only). */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `saved_places` (" +
                        "`placeId` TEXT NOT NULL, `areaName` TEXT NOT NULL, `savedAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`placeId`))"
                )
            }
        }

        /** v3 adds osm_restaurants (OpenStreetMap data + Google Place ID link). */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `osm_restaurants` (" +
                        "`osmId` TEXT NOT NULL, `name` TEXT NOT NULL, `latitude` REAL NOT NULL, " +
                        "`longitude` REAL NOT NULL, `kind` TEXT NOT NULL, `cuisine` TEXT, `phone` TEXT, " +
                        "`website` TEXT, `openingHours` TEXT, `address` TEXT, `area` TEXT NOT NULL, " +
                        "`googlePlaceId` TEXT, `googleStatus` INTEGER NOT NULL, `googleCheckedAt` INTEGER, " +
                        "`updatedAt` INTEGER NOT NULL, PRIMARY KEY(`osmId`))"
                )
            }
        }

        /**
         * v4: any city in the world. OSM restaurants now live in the restaurants table
         * (so they get reviews directly); the Lahore-only osm_restaurants table is dropped.
         */
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                listOf(
                    "cityId TEXT", "osmId TEXT", "latitude REAL", "longitude REAL", "kind TEXT",
                    "area TEXT", "website TEXT", "openingHours TEXT", "googlePlaceId TEXT",
                    "googleStatus INTEGER NOT NULL DEFAULT 0", "googleCheckedAt INTEGER",
                ).forEach { db.execSQL("ALTER TABLE `restaurants` ADD COLUMN $it") }
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_restaurants_cityId_osmId` " +
                        "ON `restaurants` (`cityId`, `osmId`)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `cities` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, " +
                        "`country` TEXT NOT NULL, `countryCode` TEXT NOT NULL, `south` REAL NOT NULL, " +
                        "`west` REAL NOT NULL, `north` REAL NOT NULL, `east` REAL NOT NULL, " +
                        "`latitude` REAL NOT NULL, `longitude` REAL NOT NULL, `areasJson` TEXT NOT NULL, " +
                        "`downloadedAt` INTEGER, PRIMARY KEY(`id`))"
                )
                db.execSQL("DROP TABLE IF EXISTS `osm_restaurants`")
            }
        }

        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "reviews.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                .build()
    }
}
