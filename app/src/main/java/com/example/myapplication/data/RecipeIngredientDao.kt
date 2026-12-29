
package com.example.myapplication.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

@Dao
interface RecipeIngredientDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(recipeIngredient: RecipeIngredient)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(ingredients: List<RecipeIngredient>)

    @Query("""
        SELECT * FROM recipe_ingredients
        WHERE recipeId = :recipeId
    """)
    suspend fun getIngredientsForRecipe(
        recipeId: Int
    ): List<RecipeIngredient>

    @Query("""
        DELETE FROM recipe_ingredients
        WHERE recipeId = :recipeId
    """)
    suspend fun deleteForRecipe(recipeId: Int)

    @Transaction
    suspend fun replaceIngredients(
        recipeId: Int,
        ingredients: List<RecipeIngredient>
    ) {
        deleteForRecipe(recipeId)
        insertAll(ingredients)
    }
}
