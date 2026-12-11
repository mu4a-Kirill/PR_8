package com.example.pr_8.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [Cuisine::class, Recipe::class],
    version = 1,
    exportSchema = true
)
@TypeConverters(RecipeTypeConverter::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun cuisineDao(): CuisineDao
    abstract fun recipeDao(): RecipeDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "recipes.db"
                ).build().also { instance = it }
            }
        }
    }
}
