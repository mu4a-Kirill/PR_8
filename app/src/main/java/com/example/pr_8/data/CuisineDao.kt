package com.example.pr_8.data

import androidx.room.Dao
import androidx.room.Query

@Dao
interface CuisineDao : BaseDao<Cuisine> {
    @Query("SELECT * FROM cuisines ORDER BY title")
    suspend fun getAll(): List<Cuisine>

    @Query("SELECT * FROM cuisines WHERE id = :id")
    suspend fun getById(id: Long): Cuisine?
}
