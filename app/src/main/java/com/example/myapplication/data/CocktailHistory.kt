
package com.example.myapplication.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cocktail_history")
data class CocktailHistory(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val recipeId: Int,
    val recipeName: String,

    // Unix timestamp in milliseconds
    val timestamp: Long = System.currentTimeMillis()
)
