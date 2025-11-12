package com.example.mypark

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Delete

@Dao
interface ParkDao {

    @Query("SELECT * FROM parks")
    suspend fun getAllParks(): List<Park>

    @Insert
    suspend fun insertPark(park: Park)

    @Delete
    suspend fun deletePark(park: Park)

    @Query("SELECT * FROM parks WHERE name = :name")
    suspend fun getParkByName(name: String): Park?
}
