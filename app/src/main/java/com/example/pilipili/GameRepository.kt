package com.example.pilipili

import kotlinx.coroutines.flow.Flow

class GameRepository(
    private val playerDao: PlayerDao,
    private val gameSessionDao: GameSessionDao,
    private val roundEntryDao: RoundEntryDao
) {
    fun getPlayers(): Flow<List<Player>> = playerDao.getAllPlayers()

    fun getActiveGame(): Flow<GameSession?> = gameSessionDao.getActiveGameFlow()

    fun getEntriesByGame(gameId: Int): Flow<List<RoundEntry>> = roundEntryDao.getEntriesByGame(gameId)

    suspend fun addPlayer(name: String) {
        playerDao.insert(Player(name = name))
    }

    suspend fun updatePlayer(player: Player) {
        playerDao.update(player)
    }

    suspend fun deletePlayer(player: Player) {
        playerDao.delete(player)
    }

    suspend fun startNewGame(): Int {
        val id = gameSessionDao.insert(GameSession(isActive = true))
        return id.toInt()
    }

    suspend fun endGame(gameId: Int) {
        gameSessionDao.endGame(gameId)
    }

    suspend fun upsertRoundEntry(entry: RoundEntry) {
        roundEntryDao.upsert(entry)
    }

    suspend fun deleteRound(gameId: Int, roundNumber: Int) {
        roundEntryDao.deleteRound(gameId, roundNumber)
    }
}