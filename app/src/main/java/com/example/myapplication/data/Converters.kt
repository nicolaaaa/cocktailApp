
package com.example.myapplication.data

import androidx.room.TypeConverter
import org.json.JSONArray

class Converters {

    @TypeConverter
    fun fromTags(tags: List<String>): String {
        val jsonArray = JSONArray()
        tags.forEach { jsonArray.put(it) }
        return jsonArray.toString()
    }

    @TypeConverter
    fun toTags(value: String): List<String> {
        val jsonArray = JSONArray(value)
        return List(jsonArray.length()) { index ->
            jsonArray.getString(index)
        }
    }
}
