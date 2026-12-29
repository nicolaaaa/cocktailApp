
package com.example.myapplication.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "ingredients",
    indices = [
        Index(value = ["name"], unique = true),
        Index(value = ["pumpNumber"], unique = true)
    ]
)
data class Ingredient(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val name: String,

    // Null means that no pump has been assigned yet.
    val pumpNumber: Int? = null
)
