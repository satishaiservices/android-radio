package `in`.satishyadav.ragaradio.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface StationDao {

    @Query("SELECT * FROM stations WHERE isFavorite = 1 ORDER BY name COLLATE NOCASE ASC")
    fun observeFavorites(): Flow<List<StationEntity>>

    @Query("SELECT * FROM stations WHERE lastPlayedAt > 0 ORDER BY lastPlayedAt DESC LIMIT :limit")
    fun observeRecentlyPlayed(limit: Int = 25): Flow<List<StationEntity>>

    @Query("SELECT * FROM stations ORDER BY isFavorite DESC, lastPlayedAt DESC, name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<StationEntity>>

    @Query("SELECT stationUuid FROM stations WHERE isFavorite = 1")
    suspend fun getFavoriteIds(): List<String>

    @Query("SELECT * FROM stations WHERE stationUuid = :uuid LIMIT 1")
    suspend fun getById(uuid: String): StationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStation(station: StationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStations(stations: List<StationEntity>)

    @Query("UPDATE stations SET isFavorite = :isFavorite WHERE stationUuid = :uuid")
    suspend fun updateFavorite(uuid: String, isFavorite: Boolean)

    @Query("UPDATE stations SET lastPlayedAt = :timestamp WHERE stationUuid = :uuid")
    suspend fun updateLastPlayed(uuid: String, timestamp: Long)

    @Query("DELETE FROM stations WHERE stationUuid = :uuid AND isCustom = 1")
    suspend fun deleteCustomStation(uuid: String)
}
