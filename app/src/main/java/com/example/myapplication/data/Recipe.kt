
package com.example.myapplication.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "recipes")
data class Recipe(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val name: String,
    val glassImage: String? = null,
    val color: String? = null,
    val fruitImage: String? = null,
    val pump1: Int = 0,
    val pump2: Int = 0,
    val pump3: Int = 0,
    val pump4: Int = 0,
    val pump5: Int = 0,
    val pump6: Int = 0
)
