package jovannedeljkovic.gps_tracker_app

import androidx.room.*

@Dao
interface PointDao {
    @Insert
    suspend fun insert(point: Point)

    @Update
    suspend fun update(point: Point)

    @Delete
    suspend fun delete(point: Point)

    @Query("SELECT * FROM points")
    suspend fun getAll(): List<Point>

    @Query("SELECT * FROM points WHERE lat = :lat AND lon = :lon LIMIT 1")
    suspend fun findByCoordinates(lat: Double, lon: Double): Point?
}