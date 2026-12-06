package `in`.satishyadav.ragaradio.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [FavoriteStationEntity::class, StationEntity::class],
    version = 3,
    exportSchema = false
)
abstract class RagaRadioDatabase : RoomDatabase() {

    abstract fun favoriteStationDao(): FavoriteStationDao
    abstract fun stationDao(): StationDao

    companion object {
        @Volatile
        private var instance: RagaRadioDatabase? = null

        fun getInstance(context: Context): RagaRadioDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    RagaRadioDatabase::class.java,
                    "raga_radio.db"
                )
                    .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
