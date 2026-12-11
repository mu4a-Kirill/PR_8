package com.example.pr_8.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class RecipeType {
    BREAKFAST,
    LUNCH,
    DINNER,
    DESSERT
}

@Entity(
    tableName = "recipes",
    foreignKeys = [
        ForeignKey(
            entity = Cuisine::class,
            parentColumns = ["id"],
            childColumns = ["cuisineId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("cuisineId")]
)
data class Recipe(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val cuisineId: Long,
    val title: String,
    val minutes: Int,
    val calories: Int,
    val type: RecipeType
)

data class RecipeWithCuisine(
    val id: Long,
    val title: String,
    val cuisineTitle: String,
    val minutes: Int,
    val calories: Int,
    val type: RecipeType
)
