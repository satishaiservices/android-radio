package `in`.satishyadav.ragaradio.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteStationDao {

    @Query("SELECT * FROM favorite_stations ORDER BY addedAt DESC")
    fun observeFavorites(): Flow<List<FavoriteStationEntity>>

    @Query(
        """
        SELECT * FROM favorite_stations
        WHERE name LIKE '%' || :query || '%'
           OR tags LIKE '%' || :query || '%'
           OR country LIKE '%' || :query || '%'
           OR language LIKE '%' || :query || '%'
        ORDER BY addedAt DESC
        """
    )
    fun searchFavorites(query: String): Flow<List<FavoriteStationEntity>>

    @Query("SELECT stationuuid FROM favorite_stations")
    fun observeFavoriteIds(): Flow<List<String>>

    @Query("SELECT stationuuid FROM favorite_stations")
    suspend fun getFavoriteIds(): List<String>

    @Query("SELECT * FROM favorite_stations WHERE stationuuid = :uuid LIMIT 1")
    suspend fun getByUuid(uuid: String): FavoriteStationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: FavoriteStationEntity)

    @Query("DELETE FROM favorite_stations WHERE stationuuid = :uuid")
    suspend fun deleteByUuid(uuid: String)

    @Transaction
    suspend fun toggleFavorite(entity: FavoriteStationEntity): Boolean {
        val existing = getByUuid(entity.stationUuid)
        return if (existing != null) {
            deleteByUuid(entity.stationUuid)
            false
        } else {
            upsert(entity)
            true
        }
    }
}
