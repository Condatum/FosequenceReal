package com.example.amparroproject.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.example.amparroproject.data.dao.UserDao
import com.example.amparroproject.data.model.User
import java.security.MessageDigest

/**
 * Repository that abstracts auth operations from the Presenters.
 *
 * Handles password hashing, credential verification, and session
 * persistence via SharedPreferences.
 */
class AuthRepository(
    private val userDao: UserDao,
    private val prefs: SharedPreferences
) {

    companion object {
        private const val PREF_NAME = "amparroproject_auth"
        private const val KEY_LOGGED_IN_USER_ID = "logged_in_user_id"
        private const val NO_USER: Long = -1L

        /** Convenience factory that creates the SharedPreferences internally. */
        fun create(userDao: UserDao, context: Context): AuthRepository {
            val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            return AuthRepository(userDao, prefs)
        }
    }

    // ── Registration ────────────────────────────────────────────────────────────

    /**
     * Registers a new user.
     * @return [RegisterResult.Success] with the user, or an error variant.
     */
    suspend fun register(username: String, email: String, password: String): RegisterResult {
        val existing = userDao.getUserByUsername(username)
        if (existing != null) {
            return RegisterResult.UsernameTaken
        }

        val hash = hashPassword(password)
        val user = User(username = username, email = email, passwordHash = hash)
        return try {
            val id = userDao.insertUser(user)
            RegisterResult.Success(user.copy(id = id))
        } catch (e: Exception) {
            RegisterResult.Error(e.message ?: "Registration failed.")
        }
    }

    sealed class RegisterResult {
        data class Success(val user: User) : RegisterResult()
        object UsernameTaken : RegisterResult()
        data class Error(val message: String) : RegisterResult()
    }

    // ── Login ───────────────────────────────────────────────────────────────────

    /**
     * Attempts to authenticate the user.
     * @return The [User] on success, or null if credentials are invalid.
     */
    suspend fun login(username: String, password: String): User? {
        val hash = hashPassword(password)
        return userDao.getUserByCredentials(username, hash)
    }

    // ── Session ─────────────────────────────────────────────────────────────────

    
    
    /** Persists the logged-in user ID so the session survives app restarts. */
    fun saveSession(userId: Long) {
        prefs.edit().putLong(KEY_LOGGED_IN_USER_ID, userId).apply()
    }

    /** Returns the logged-in user ID, or [NO_USER] if no session exists. */
    fun getLoggedInUserId(): Long {
        return prefs.getLong(KEY_LOGGED_IN_USER_ID, NO_USER)
    }

    /** Returns true if a user is currently logged in. */
    fun isLoggedIn(): Boolean = getLoggedInUserId() != NO_USER

    /** Clears the session (logout). */
    fun clearSession() {
        prefs.edit().remove(KEY_LOGGED_IN_USER_ID).apply()
    }

    // ── Hashing ─────────────────────────────────────────────────────────────────

    private fun hashPassword(password: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest(password.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
