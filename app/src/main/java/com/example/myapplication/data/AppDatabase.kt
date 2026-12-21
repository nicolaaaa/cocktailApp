
package com.example.myapplication.data

import android.content.Context
import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [Recipe::class],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun recipeDao(): RecipeDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "recipes_db"
                )
                    .addCallback(DatabaseCallback())
                    .fallbackToDestructiveMigration()
                    .build()

                INSTANCE = instance
                instance
            }
        }
    }

    private class DatabaseCallback : RoomDatabase.Callback() {

        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)

            android.util.Log.d(
                "RecipeDebug",
                "vreate"
            )

            insertDefaultRecipe(
                db,
                name = "Hawaii",
                glass = "drink",
                color = "#FFD700",
                fruit = "mango",
                pumps = listOf(2, 1, 0, 0, 0, 0)
            )

            insertDefaultRecipe(
                db,
                name = "Blue Lagoon",
                glass = "cocktail",
                color = "#0000FF",
                fruit = "lemon",
                pumps = listOf(1, 2, 0, 0, 0, 0)
            )

            insertDefaultRecipe(
                db,
                name = "Tropical Dream",
                glass = "spark",
                color = "#FF69B4",
                fruit = "pineapple",
                pumps = listOf(2, 2, 1, 0, 0, 0)
            )
        }

        private fun insertDefaultRecipe(
            db: SupportSQLiteDatabase,
            name: String,
            glass: String,
            color: String,
            fruit: String,
            pumps: List<Int>
        ) {
            val values = ContentValues().apply {
                put("name", name)
                put("glassImage", glass)
                put("color", color)
                put("fruitImage", fruit)

                for (i in pumps.indices) {
                    put("pump${i + 1}", pumps[i])
                }
            }

            android.util.Log.d(
                "RecipeDebug",
                "Saved recipe: $name"
            )
            // ID is omitted: SQLite generates it automatically.
            db.insert(
                "recipes",
                SQLiteDatabase.CONFLICT_ABORT,
                values
            )
        }
    }
}
