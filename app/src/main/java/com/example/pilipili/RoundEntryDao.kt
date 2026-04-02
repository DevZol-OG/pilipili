package com.example.pilipili

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RoundEntryDao {

    @Query("""
        SELECT * FROM round_entries
        WHERE gameId = :gameId
        ORDER BY roundNumber ASC, playerId ASC
    """)
    fun getEntriesByGame(gameId: Int): Flow<List<RoundEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: RoundEntry)

    @Query("""
        DELETE FROM round_entries
        WHERE gameId = :gameId AND roundNumber = :roundNumber
    """)
    suspend fun deleteRound(gameId: Int, roundNumber: Int)
}