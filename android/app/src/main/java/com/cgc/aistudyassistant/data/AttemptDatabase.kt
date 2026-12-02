package com.cgc.aistudyassistant.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "attempt_cache")
data class AttemptCache(
    @PrimaryKey val id: Long,
    val ownerId: Long,
    val title: String,
    val correct: Int,
    val total: Int,
    val scorePercent: Double,
    val recordedAtMillis: Long
)

@Dao
interface AttemptDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(value: AttemptCache)

    @Query("SELECT * FROM attempt_cache WHERE ownerId = :ownerId ORDER BY recordedAtMillis DESC LIMIT 30")
    fun recent(ownerId: Long): Flow<List<AttemptCache>>
}

@Database(entities = [AttemptCache::class], version = 1, exportSchema = false)
abstract class AttemptDatabase : RoomDatabase() {
    abstract fun attemptDao(): AttemptDao
}
