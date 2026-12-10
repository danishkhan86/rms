package com.example.restaurantreviews.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.restaurantreviews.data.osm.OsmRestaurant
import com.example.restaurantreviews.data.osm.OsmRestaurantDao

@Database(
    entities = [Restaurant::class, Review::class, SavedPlace::class, OsmRestaurant::class],
    version = 3,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun restaurantDao(): RestaurantDao
    abstract fun reviewDao(): ReviewDao
    abstract fun savedPlaceDao(): SavedPlaceDao
    abstract fun osmRestaurantDao(): OsmRestaurantDao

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

        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "reviews.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build()
    }
}
