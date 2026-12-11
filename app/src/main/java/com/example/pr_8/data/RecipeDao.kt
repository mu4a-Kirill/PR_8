package com.example.pr_8.data

import androidx.room.Dao
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RecipeDao : BaseDao<Recipe> {
    @Query("SELECT * FROM recipes ORDER BY title")
    suspend fun getAll(): List<Recipe>

    @Query("SELECT * FROM recipes WHERE id = :id")
    suspend fun getById(id: Long): Recipe?

    @Query("SELECT * FROM recipes WHERE title LIKE '%' || :query || '%' ORDER BY title")
    suspend fun findByTitle(query: String): List<Recipe>

    @Query("SELECT * FROM recipes WHERE minutes < :maxMinutes ORDER BY minutes, title")
    suspend fun findFasterThan(maxMinutes: Int): List<Recipe>

    @Query("SELECT COUNT(*) FROM recipes")
    suspend fun count(): Int

    @Query("SELECT COALESCE(AVG(calories), 0.0) FROM recipes")
    suspend fun averageCalories(): Double

    @Query("SELECT * FROM recipes WHERE cuisineId = :cuisineId ORDER BY title")
    fun observeByCuisine(cuisineId: Long): Flow<List<Recipe>>

    @Query(
        """
        SELECT r.id AS id,
               r.title AS title,
               c.title AS cuisineTitle,
               r.minutes AS minutes,
               r.calories AS calories,
               r.type AS type
        FROM recipes AS r
        INNER JOIN cuisines AS c ON c.id = r.cuisineId
        ORDER BY r.title
        """
    )
    suspend fun getRecipesWithCuisine(): List<RecipeWithCuisine>
}
