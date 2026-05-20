package com.example.amparroproject.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room entity representing a registered user.
 *
 * Username is enforced unique at the DB level via an index.
 * Passwords are stored as SHA-256 hashes — never plaintext.
 *
 * @param id            Auto-generated primary key
 * @param username      Unique login identifier
 * @param email         User's email address (comm-link)
 * @param passwordHash  SHA-256 hash of the user's password
 */
@Entity(
    tableName = "users",
    indices = [Index(value = ["username"], unique = true)]
)
data class User(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val username: String,
    val email: String,
    val passwordHash: String
)
