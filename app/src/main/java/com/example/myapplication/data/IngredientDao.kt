
package com.example.myapplication.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
@Dao
interface IngredientDao {

    @Insert
    suspend fun insert(ingredient: Ingredient): Long

    @Query("""
        SELECT * FROM ingredients
        ORDER BY name COLLATE NOCASE ASC
    """)
    suspend fun getAllIngredients(): List<Ingredient>

    @Query("""
        SELECT * FROM ingredients
        WHERE id = :id
    """)
    suspend fun getIngredientById(id: Int): Ingredient?

    @Query("""
        SELECT * FROM ingredients
        WHERE pumpNumber = :pumpNumber
        LIMIT 1
    """)
    suspend fun getIngredientForPump(pumpNumber: Int): Ingredient?

    @Update
    suspend fun update(ingredient: Ingredient)
}
