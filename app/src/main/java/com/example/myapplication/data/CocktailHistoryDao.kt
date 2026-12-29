
package com.example.myapplication.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface CocktailHistoryDao {

    @Insert
    suspend fun insert(entry: CocktailHistory)

    @Query("""
        SELECT * FROM cocktail_history
        ORDER BY timestamp DESC
    """)
    suspend fun getAllHistory(): List<CocktailHistory>

    @Query("""
        SELECT COUNT(*) FROM cocktail_history
        WHERE timestamp >= :startOfDay
        AND timestamp < :startOfNextDay
    """)
    suspend fun getCocktailCountForDay(
        startOfDay: Long,
        startOfNextDay: Long
    ): Int

    @Query("""
        SELECT COUNT(*) FROM cocktail_history
    """)
    suspend fun getTotalCocktailCount(): Int

    @Query("""
        SELECT recipeName, COUNT(*) AS count
        FROM cocktail_history
        GROUP BY recipeId, recipeName
        ORDER BY count DESC
    """)
    suspend fun getPopularCocktails(): List<PopularCocktail>
}

data class PopularCocktail(
    val recipeName: String,
    val count: Int
)
