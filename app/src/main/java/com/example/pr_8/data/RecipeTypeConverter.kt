package com.example.pr_8.data

import androidx.room.TypeConverter

class RecipeTypeConverter {
    @TypeConverter
    fun fromRecipeType(value: RecipeType): String = value.name

    @TypeConverter
    fun toRecipeType(value: String): RecipeType = RecipeType.valueOf(value)
}
