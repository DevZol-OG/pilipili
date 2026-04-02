package com.example.pilipili

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "players")
data class Player(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String
)

@Entity(tableName = "game_sessions")
data class GameSession(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "round_entries",
    foreignKeys = [
        ForeignKey(
            entity = GameSession::class,
            parentColumns = ["id"],
            childColumns = ["gameId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Player::class,
            parentColumns = ["id"],
            childColumns = ["playerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("gameId"),
        Index("playerId"),
        Index(value = ["gameId", "roundNumber", "playerId"], unique = true)
    ]
)
data class RoundEntry(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val gameId: Int,
    val roundNumber: Int,
    val playerId: Int,
    val predictedTricks: Int,
    val actualTricks: Int,
    val extraTrick: Int = 0
)