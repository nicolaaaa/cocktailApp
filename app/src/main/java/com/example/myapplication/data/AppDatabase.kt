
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
    version = 9,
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
                        MIGRATION_8_9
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

        private fun insertDefaultRecipe(
            db: SupportSQLiteDatabase,
            name: String,
            glass: String,
            color: String,
            fruit: String,
            tags: String,
            instructionsStart: String,
            instructionsEnd: String,
            ingredients: Map<String, Int>,
            ingredientIds: Map<String, Int>
        ) {

            val values = ContentValues().apply {
                put("name", name)
                put("glassImage", glass)
                put("color", color)
                put("fruitImage", fruit)
                put("tags", tags)
                put("instructionsStart", instructionsStart)
                put("instructionsEnd", instructionsEnd)
            }

            val recipeId = db.insert(
                "recipes",
                SQLiteDatabase.CONFLICT_ABORT,
                values
            ).toInt()

            ingredients.forEach { (ingredientName, seconds) ->

                val ingredientId = ingredientIds[ingredientName]
                    ?: return@forEach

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
                "Saved default recipe: $name"
            )
        }
    }

    private class DatabaseCallback : RoomDatabase.Callback() {

        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)

            android.util.Log.d("RecipeDebug", "Database created")

            val ingredientIds =
                AppDatabase.insertDefaultIngredients(db)

            // Hawaii
            AppDatabase.insertDefaultRecipe(
                db = db,
                name = "Hawaii",
                glass = "drink",
                color = "#FFD700",
                fruit = "mango",
                tags = """["fruchtig","süß","tropisch"]""",
                instructionsStart = "Glas bereitstellen und Eis hinzufügen.",
                instructionsEnd = "Mit einer Mangoscheibe garnieren.",
                ingredients = mapOf(
                    "Wodka" to 2,
                    "Ananassaft" to 1,
                    "Orangensaft" to 2
                ),
                ingredientIds = ingredientIds
            )

            // Blue Lagoon
            AppDatabase.insertDefaultRecipe(
                db = db,
                name = "Blue Lagoon",
                glass = "cocktail",
                color = "#0000FF",
                fruit = "lemon",
                tags = """["fruchtig","erfrischend","süß"]""",
                instructionsStart = "Cocktailglas mit Eis vorbereiten.",
                instructionsEnd = "Mit einer Zitronenscheibe garnieren.",
                ingredients = mapOf(
                    "Wodka" to 2,
                    "Rum" to 1,
                    "Orangensaft" to 2
                ),
                ingredientIds = ingredientIds
            )

            // Tropical Dream
            AppDatabase.insertDefaultRecipe(
                db = db,
                name = "Tropical Dream",
                glass = "spark",
                color = "#FF69B4",
                fruit = "pineapple",
                tags = """["fruchtig","süß","tropisch"]""",
                instructionsStart = "Glas bereitstellen und Eis hinzufügen.",
                instructionsEnd = "Mit einer Ananasscheibe dekorieren.",
                ingredients = mapOf(
                    "Wodka" to 2,
                    "Ananassaft" to 2,
                    "Rum" to 1
                ),
                ingredientIds = ingredientIds
            )
        }
    }
}
