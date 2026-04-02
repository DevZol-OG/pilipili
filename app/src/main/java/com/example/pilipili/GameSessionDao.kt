package com.example.pilipili

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface GameSessionDao {

    @Query("SELECT * FROM game_sessions WHERE isActive = 1 ORDER BY id DESC LIMIT 1")
    fun getActiveGameFlow(): Flow<GameSession?>

    @Insert
    suspend fun insert(gameSession: GameSession): Long

    @Update
    suspend fun update(gameSession: GameSession)

    @Query("UPDATE game_sessions SET isActive = 0 WHERE id = :gameId")
    suspend fun endGame(gameId: Int)
}