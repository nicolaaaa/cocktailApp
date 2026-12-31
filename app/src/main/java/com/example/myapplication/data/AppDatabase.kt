
package com.example.myapplication.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        Recipe::class,
        CocktailHistory::class,
        Ingredient::class,
        RecipeIngredient::class
    ],
    version = 12,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun recipeDao(): RecipeDao
    abstract fun ingredientDao(): IngredientDao
    abstract fun cocktailHistoryDao(): CocktailHistoryDao
    abstract fun recipeIngredientDao(): RecipeIngredientDao


    companion object {

        @Volatile
        private var INSTANCE: AppDatabase? = null

        private data class DefaultCocktail(
            val name: String,
            val glass: String,
            val color: String,
            val fruit: String,
            val ingredients: Map<String, Int>,
            val instructionsStart: String? = null,
            val instructionsEnd: String? = null
        )

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS cocktail_history (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        recipeId INTEGER NOT NULL,
                        recipeName TEXT NOT NULL,
                        timestamp INTEGER NOT NULL
                    )
                """)
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS ingredients (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        pumpNumber INTEGER
                    )
                """)

                db.execSQL("""
                    CREATE UNIQUE INDEX IF NOT EXISTS index_ingredients_name
                    ON ingredients(name)
                """)

                db.execSQL("""
                    CREATE UNIQUE INDEX IF NOT EXISTS index_ingredients_pumpNumber
                    ON ingredients(pumpNumber)
                """)
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {

                // Preserve the old pump values.
                db.execSQL("""
                    CREATE TABLE recipe_pump_legacy (
                        recipeId INTEGER PRIMARY KEY NOT NULL,
                        pump1 INTEGER NOT NULL,
                        pump2 INTEGER NOT NULL,
                        pump3 INTEGER NOT NULL,
                        pump4 INTEGER NOT NULL,
                        pump5 INTEGER NOT NULL,
                        pump6 INTEGER NOT NULL
                    )
                """)

                db.execSQL("""
                    INSERT INTO recipe_pump_legacy
                    (recipeId, pump1, pump2, pump3, pump4, pump5, pump6)
                    SELECT id, pump1, pump2, pump3, pump4, pump5, pump6
                    FROM recipes
                """)

                // Rebuild recipes first, before creating the foreign-key table.
                db.execSQL("""
                    CREATE TABLE recipes_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        glassImage TEXT,
                        color TEXT,
                        fruitImage TEXT,
                        tags TEXT NOT NULL DEFAULT '[]'
                    )
                """)

                db.execSQL("""
                    INSERT INTO recipes_new
                    (id, name, glassImage, color, fruitImage, tags)
                    SELECT
                        id, name, glassImage, color, fruitImage, '[]'
                    FROM recipes
                """)

                db.execSQL("DROP TABLE recipes")
                db.execSQL("ALTER TABLE recipes_new RENAME TO recipes")

                // Now create the relationship table.
                db.execSQL("""
                    CREATE TABLE recipe_ingredients (
                        recipeId INTEGER NOT NULL,
                        ingredientId INTEGER NOT NULL,
                        seconds INTEGER NOT NULL,
                        PRIMARY KEY(recipeId, ingredientId),
                        FOREIGN KEY(recipeId)
                            REFERENCES recipes(id)
                            ON UPDATE NO ACTION
                            ON DELETE CASCADE,
                        FOREIGN KEY(ingredientId)
                            REFERENCES ingredients(id)
                            ON UPDATE NO ACTION
                            ON DELETE CASCADE
                    )
                """)

                // Convert old pump values where an ingredient is already
                // assigned to the corresponding pump.
                for (pump in 1..6) {
                    db.execSQL("""
                        INSERT INTO recipe_ingredients
                            (recipeId, ingredientId, seconds)
                        SELECT
                            r.id,
                            i.id,
                            legacy.pump$pump
                        FROM recipe_pump_legacy legacy
                        INNER JOIN recipes r
                            ON r.id = legacy.recipeId
                        INNER JOIN ingredients i
                            ON i.pumpNumber = $pump
                        WHERE legacy.pump$pump > 0
                    """)
                }

                db.execSQL("""
                    CREATE INDEX index_recipe_ingredients_recipeId
                    ON recipe_ingredients(recipeId)
                """)

                db.execSQL("""
                    CREATE INDEX index_recipe_ingredients_ingredientId
                    ON recipe_ingredients(ingredientId)
                """)
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {

                db.execSQL("""
                    ALTER TABLE recipes
                    ADD COLUMN instructionsStart TEXT
                """)

                db.execSQL("""
                    ALTER TABLE recipes
                    ADD COLUMN instructionsEnd TEXT
                """)

                // Also seed ingredients for existing installations.
                insertDefaultIngredients(db)
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                resetAndSeedDefaults(db)
            }
        }

        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                resetAndSeedDefaults(db)
            }
        }

        private val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                resetAndSeedDefaults(db)
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {

                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "recipes_db"
                )
                    .addMigrations(
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                        MIGRATION_9_10,
                        MIGRATION_10_11,
                        MIGRATION_11_12
                    )
                    .addCallback(DatabaseCallback())
                    .build()

                INSTANCE = instance
                instance
            }
        }

        /**
         * Inserts the default German ingredients if they don't exist.
         * Existing pump assignments are not changed.
         */
        private fun insertDefaultIngredients(
            db: SupportSQLiteDatabase
        ): Map<String, Int> {

            val defaultIngredients = listOf(
                "Wodka",
                "Ananassaft",
                "Orangensaft",
                "Rum"
            )

            val ingredientIds = mutableMapOf<String, Int>()

            defaultIngredients.forEach { name ->

                val values = ContentValues().apply {
                    put("name", name)
                    putNull("pumpNumber")
                }

                db.insert(
                    "ingredients",
                    SQLiteDatabase.CONFLICT_IGNORE,
                    values
                )

                val cursor = db.query(
                    "SELECT id FROM ingredients WHERE name = ?",
                    arrayOf(name)
                )

                cursor.use {
                    if (it.moveToFirst()) {
                        ingredientIds[name] = it.getInt(0)
                    }
                }
            }

            return ingredientIds
        }

        private fun resetAndSeedDefaults(db: SupportSQLiteDatabase) {

            // Remove all previous cocktails, ingredients and history.
            db.delete("recipe_ingredients", null, null)
            db.delete("cocktail_history", null, null)
            db.delete("recipes", null, null)
            db.delete("ingredients", null, null)

            db.execSQL("DELETE FROM recipe_ingredients")
            db.execSQL("DELETE FROM cocktail_history")
            db.execSQL("DELETE FROM recipes")
            db.execSQL("DELETE FROM ingredients")

// Reset auto-increment IDs
            db.execSQL("DELETE FROM sqlite_sequence WHERE name IN ('recipes', 'ingredients')")

            // New fixed ingredient-to-pump configuration.
            val ingredientNames = listOf(
                "Bacardi (weißer Rum)",
                "Wodka",
                "Ananassaft",
                "Orangensaft",
                "Maracujasaft",
                "Zitronenmischung",
                "Kokossirup",
                "Peach Tree"
            )

            val ingredientIds = mutableListOf<Int>()

            ingredientNames.forEachIndexed { index, name ->
                val values = ContentValues().apply {
                    put("name", name)
                    put("pumpNumber", index + 1)
                }

                val id = db.insert(
                    "ingredients",
                    SQLiteDatabase.CONFLICT_ABORT,
                    values
                ).toInt()

                ingredientIds.add(id)
            }

            // All 20 new default cocktails.
            val cocktails = listOf(

                DefaultCocktail(
                    "Chi Chi", "cocktail", "#FFF3C4", "mango",
                    mapOf(
                        "Wodka" to 6,
                        "Ananassaft" to 15,
                        "Zitronenmischung" to 3,
                        "Kokossirup" to 3,
                        "Peach Tree" to 3
                    ),
                    instructionsStart = "Fülle Glas zur Hälfte mit Crushed Eis",
                    instructionsEnd = "Füge 2 Spritzer Grenadine hinzu"
                ),

                DefaultCocktail(
                    "Fruit Punch", "drink", "#FFB347", "orange",
                    mapOf(
                        "Ananassaft" to 9,
                        "Orangensaft" to 9,
                        "Maracujasaft" to 9,
                        "Zitronenmischung" to 3
                    ),
                    instructionsStart = "Fülle Glas zur Hälfte mit Crushed Eis",
                    instructionsEnd = "Fülle Glas mit Tonic Water auf"
                ),

                DefaultCocktail(
                    "Wake Up", "drink", "#FFA500", "marakuja",
                    mapOf(
                        "Orangensaft" to 12,
                        "Maracujasaft" to 12,
                        "Zitronenmischung" to 6
                    ),
                    instructionsEnd = "Füge 2 Spritzer Grenadine hinzu"
                ),

                DefaultCocktail(
                    "Peach Screwdriver", "cocktail", "#fa7d65", "mango",
                    mapOf(
                        "Wodka" to 6,
                        "Orangensaft" to 18,
                        "Zitronenmischung" to 2,
                        "Peach Tree" to 3
                    ),
                    instructionsStart = "Fülle Glas zur Hälfte mit Crushed Eis",
                    instructionsEnd = "Füge 2 Spritzer Grenadine hinzu\nFülle Glas mit Tonic Water auf"
                ),

                DefaultCocktail(
                    "Passion Peach", "spark", "#6a7ff0", "marakuja",
                    mapOf(
                        "Wodka" to 6,
                        "Orangensaft" to 9,
                        "Maracujasaft" to 12,
                        "Zitronenmischung" to 2,
                        "Peach Tree" to 3
                    ),
                    instructionsEnd = "Füge 2 Spritzer Grenadine hinzu"
                ),

                DefaultCocktail(
                    "Tropical Vodka", "cocktail", "#a9392f", "pineapple",
                    mapOf(
                        "Wodka" to 6,
                        "Ananassaft" to 9,
                        "Orangensaft" to 9,
                        "Maracujasaft" to 9,
                        "Zitronenmischung" to 2
                    ),
                    instructionsStart = "Fülle Glas zur Hälfte mit Crushed Eis",
                    instructionsEnd = "Fülle Glas mit Tonic Water auf"
                ),

                DefaultCocktail(
                    "Vodka Colada", "spark", "#bce28f", "mint",
                    mapOf(
                        "Wodka" to 6,
                        "Ananassaft" to 18,
                        "Zitronenmischung" to 2,
                        "Kokossirup" to 3
                    ),
                    instructionsStart = "Fülle Glas zur Hälfte mit Crushed Eis",
                    instructionsEnd = "Füge 2 Spritzer Grenadine hinzu\nFülle Glas mit Tonic Water auf"
                ),

                DefaultCocktail(
                    "Hawaiian Vodka", "cocktail", "#6a7ff0", "orange",
                    mapOf(
                        "Wodka" to 6,
                        "Ananassaft" to 12,
                        "Orangensaft" to 9,
                        "Zitronenmischung" to 2,
                        "Kokossirup" to 3
                    ),
                    instructionsEnd = "Füge 2 Spritzer Grenadine hinzu"
                ),

                DefaultCocktail(
                    "Passionfruit Martini", "spark", "#fa7d65", "marakuja",
                    mapOf(
                        "Wodka" to 6,
                        "Maracujasaft" to 12,
                        "Zitronenmischung" to 3,
                        "Peach Tree" to 3
                    ),
                    instructionsStart = "Fülle Glas zur Hälfte mit Crushed Eis",
                    instructionsEnd = "Füge 2 Spritzer Grenadine hinzu"
                ),

                DefaultCocktail(
                    "Rum Punch", "cocktail", "#ff69b4", "lemon",
                    mapOf(
                        "Bacardi (weißer Rum)" to 8,
                        "Ananassaft" to 9,
                        "Orangensaft" to 9,
                        "Maracujasaft" to 6,
                        "Zitronenmischung" to 3
                    ),
                    instructionsStart = "Fülle Glas zur Hälfte mit Crushed Eis",
                    instructionsEnd = "Fülle Glas mit Tonic Water auf"
                ),

                DefaultCocktail(
                    "Leichte Pina Colada", "spark", "#FFF6D8", "pineapple",
                    mapOf(
                        "Bacardi (weißer Rum)" to 8,
                        "Ananassaft" to 18,
                        "Zitronenmischung" to 2,
                        "Kokossirup" to 3
                    ),
                    instructionsEnd = "Füge 2 Spritzer Grenadine hinzu\nFülle Glas mit Tonic Water auf"
                ),

                DefaultCocktail(
                    "Peach Colada", "cocktail", "#fa7d65", "mango",
                    mapOf(
                        "Bacardi (weißer Rum)" to 6,
                        "Ananassaft" to 15,
                        "Kokossirup" to 3,
                        "Peach Tree" to 3
                    ),
                    instructionsStart = "Fülle Glas zur Hälfte mit Crushed Eis"
                ),

                DefaultCocktail(
                    "Passion Colada", "drink", "#ffb6d9", "marakuja",
                    mapOf(
                        "Bacardi (weißer Rum)" to 6,
                        "Ananassaft" to 12,
                        "Maracujasaft" to 9,
                        "Zitronenmischung" to 2,
                        "Kokossirup" to 3
                    ),
                    instructionsEnd = "Füge 2 Spritzer Grenadine hinzu"
                ),

                DefaultCocktail(
                    "Hurricane hell", "cocktail", "#10b9ed", "mint",
                    mapOf(
                        "Bacardi (weißer Rum)" to 9,
                        "Ananassaft" to 6,
                        "Orangensaft" to 9,
                        "Maracujasaft" to 9,
                        "Zitronenmischung" to 3
                    ),
                    instructionsStart = "Fülle Glas zur Hälfte mit Crushed Eis",
                    instructionsEnd = "Füge 2 Spritzer Grenadine hinzu\nFülle Glas mit Tonic Water auf"
                ),

                DefaultCocktail(
                    "Painkiller", "drink", "#a9392f", "lemon",
                    mapOf(
                        "Bacardi (weißer Rum)" to 8,
                        "Ananassaft" to 12,
                        "Orangensaft" to 6,
                        "Zitronenmischung" to 2,
                        "Kokossirup" to 3
                    ),
                    instructionsStart = "Fülle Glas zur Hälfte mit Crushed Eis"
                ),

                DefaultCocktail(
                    "Swimming Pool hell", "cocktail", "#10b9ed", "pineapple",
                    mapOf(
                        "Bacardi (weißer Rum)" to 5,
                        "Wodka" to 5,
                        "Ananassaft" to 12,
                        "Orangensaft" to 6,
                        "Kokossirup" to 3
                    ),
                    instructionsEnd = "Füge 2 Spritzer Grenadine hinzu"
                ),

                DefaultCocktail(
                    "Tropical Mix", "spark", "#ff69b4", "orange",
                    mapOf(
                        "Bacardi (weißer Rum)" to 5,
                        "Wodka" to 5,
                        "Ananassaft" to 9,
                        "Orangensaft" to 6,
                        "Maracujasaft" to 9,
                        "Zitronenmischung" to 2
                    ),
                    instructionsStart = "Fülle Glas zur Hälfte mit Crushed Eis",
                    instructionsEnd = "Fülle Glas mit Tonic Water auf"
                ),

                DefaultCocktail(
                    "Latin Lover einfach", "cocktail", "#a9392f", "pineapple",
                    mapOf(
                        "Bacardi (weißer Rum)" to 5,
                        "Wodka" to 5,
                        "Ananassaft" to 9,
                        "Maracujasaft" to 9,
                        "Zitronenmischung" to 3
                    ),
                    instructionsEnd = "Füge 2 Spritzer Grenadine hinzu\nFülle Glas mit Tonic Water auf"
                ),

                DefaultCocktail(
                    "Tropical Punch", "spark", "#73ab30", "marakuja",
                    mapOf(
                        "Ananassaft" to 9,
                        "Orangensaft" to 9,
                        "Maracujasaft" to 9,
                        "Zitronenmischung" to 3
                    ),
                    instructionsStart = "Fülle Glas zur Hälfte mit Crushed Eis",
                    instructionsEnd = "Füge 2 Spritzer Grenadine hinzu"
                ),

                DefaultCocktail(
                    "Coconut Cooler", "spark", "#FFE8B8", "pineapple",
                    mapOf(
                        "Ananassaft" to 15,
                        "Orangensaft" to 9,
                        "Zitronenmischung" to 3,
                        "Kokossirup" to 3
                    ),
                    instructionsEnd = "Fülle Glas mit Tonic Water auf"
                ),

                DefaultCocktail(
                    "Passion Cooler", "spark", "#c0c8ff", "marakuja",
                    mapOf(
                        "Ananassaft" to 6,
                        "Orangensaft" to 9,
                        "Maracujasaft" to 12,
                        "Zitronenmischung" to 3
                    ),
                    instructionsStart = "Fülle Glas zur Hälfte mit Crushed Eis",
                    instructionsEnd = "Füge 2 Spritzer Grenadine hinzu\nFülle Glas mit Tonic Water auf"
                )
            )
            // Insert cocktails and their ingredient associations.
            cocktails.forEach { cocktail ->

                val recipeValues = ContentValues().apply {
                    put("name", cocktail.name)
                    put("glassImage", cocktail.glass)
                    put("color", cocktail.color)
                    put("fruitImage", cocktail.fruit)
                    put("tags", "[]")
                    put("instructionsStart", cocktail.instructionsStart)
                    put("instructionsEnd", cocktail.instructionsEnd)
                }

                val recipeId = db.insert(
                    "recipes",
                    SQLiteDatabase.CONFLICT_ABORT,
                    recipeValues
                ).toInt()

                cocktail.ingredients.forEach { (ingredientName, seconds) ->

                    val ingredientIndex = ingredientNames.indexOf(ingredientName)

                    require(ingredientIndex >= 0) {
                        "Unknown ingredient: $ingredientName in ${cocktail.name}"
                    }

                    val ingredientId = ingredientIds[ingredientIndex]

                    val ingredientValues = ContentValues().apply {
                        put("recipeId", recipeId)
                        put("ingredientId", ingredientId)
                        put("seconds", seconds)
                    }

                    db.insert(
                        "recipe_ingredients",
                        SQLiteDatabase.CONFLICT_ABORT,
                        ingredientValues
                    )
                }

                android.util.Log.d(
                    "RecipeDebug",
                    "Inserted default cocktail: ${cocktail.name}"
                )
            }

            android.util.Log.d(
                "RecipeDebug",
                "Database reset complete: ${cocktails.size} cocktails, ${ingredientNames.size} ingredients"
            )
        }

    }



    private class DatabaseCallback : RoomDatabase.Callback() {

        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)

            android.util.Log.d(
                "RecipeDebug",
                "Creating fresh cocktail database"
            )

            AppDatabase.resetAndSeedDefaults(db)
        }
    }



}
