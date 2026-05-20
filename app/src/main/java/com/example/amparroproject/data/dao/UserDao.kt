package com.example.amparroproject.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.amparroproject.data.model.User

/**
 * Data Access Object for [User] entities.
 *
 * Handles registration lookups and login credential verification.
 * Room generates the implementation at compile time.
 */
@Dao
interface UserDao {

    /**
     * Inserts a new user. Uses ABORT strategy so duplicate usernames
     * (enforced by the unique index) throw an exception we can catch.
     */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: User): Long

    /**
     * Fetches a user by username. Returns null if not found.
     * Used to check for duplicate usernames during registration.
     */
    @Query("SELECT * FROM users WHERE username = :username LIMIT 1")
    suspend fun getUserByUsername(username: String): User?

    /**
     * Authenticates a user by matching username + password hash.
     * Returns null if credentials are invalid.
     */
    @Query("SELECT * FROM users WHERE username = :username AND passwordHash = :passwordHash LIMIT 1")
    suspend fun getUserByCredentials(username: String, passwordHash: String): User?
}
