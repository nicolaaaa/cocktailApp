
package com.example.myapplication.data

import androidx.room.ColumnInfo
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

    @ColumnInfo(defaultValue = "'[]'")
    val tags: List<String> = emptyList(),

    // Instructions before dispensing starts
    val instructionsStart: String? = null,

    // Instructions after dispensing finishes
    val instructionsEnd: String? = null
)
