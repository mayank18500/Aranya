package com.example.aranya.data.repository

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.example.aranya.data.model.UserAccount
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.Locale

/**
 * Contract for traveler authentication & local profile association.
 * Currently backed by local SharedPreferences storage; ready to swap with a remote auth API.
 */
interface AuthRepository {
    val currentAccount: StateFlow<UserAccount?>
    suspend fun signIn(email: String, password: String): Result<UserAccount>
    suspend fun signUp(displayName: String, email: String, password: String): Result<UserAccount>
    fun continueOfflineGuest(): UserAccount
    fun signOut()
}

class LocalAuthRepository(context: Context? = null) : AuthRepository {

    private val prefs: SharedPreferences? =
        context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _currentAccount = MutableStateFlow(loadSession())
    override val currentAccount: StateFlow<UserAccount?> = _currentAccount.asStateFlow()

    override suspend fun signIn(email: String, password: String): Result<UserAccount> {
        val cleanEmail = email.trim().lowercase(Locale.ROOT)
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return Result.failure(IllegalArgumentException("Enter a valid email address."))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
        }

        val p = prefs
        if (p == null) {
            val account = UserAccount(
                id = cleanEmail,
                displayName = cleanEmail.substringBefore("@").replaceFirstChar { it.uppercase() },
                email = cleanEmail,
                isGuest = false
            )
            _currentAccount.value = account
            return Result.success(account)
        }

        val storedHash = p.getString(keyPasswordHash(cleanEmail), null)
        val storedSalt = p.getString(keyPasswordSalt(cleanEmail), null)
        val storedName = p.getString(keyDisplayName(cleanEmail), null)
        if (storedHash == null || storedSalt == null) {
            return Result.failure(
                IllegalArgumentException("No offline profile found for $cleanEmail on this device. Switch to Sign Up to create one.")
            )
        }

        val candidateHash = hashPassword(password, storedSalt)
        if (candidateHash != storedHash) {
            return Result.failure(IllegalArgumentException("Incorrect password for this profile."))
        }

        val account = UserAccount(
            id = cleanEmail,
            displayName = storedName ?: cleanEmail.substringBefore("@"),
            email = cleanEmail,
            isGuest = false
        )
        saveSession(account)
        _currentAccount.value = account
        return Result.success(account)
    }

    override suspend fun signUp(
        displayName: String,
        email: String,
        password: String
    ): Result<UserAccount> {
        val cleanName = displayName.trim()
        val cleanEmail = email.trim().lowercase(Locale.ROOT)
        if (cleanName.length < 2) {
            return Result.failure(IllegalArgumentException("Please enter your name."))
        }
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return Result.failure(IllegalArgumentException("Enter a valid email address."))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Choose a password with at least 6 characters."))
        }

        val p = prefs
        if (p != null && p.contains(keyPasswordHash(cleanEmail))) {
            return Result.failure(
                IllegalArgumentException("An account for $cleanEmail already exists on this device. Please sign in.")
            )
        }

        val salt = generateSalt()
        val hash = hashPassword(password, salt)
        val account = UserAccount(
            id = cleanEmail,
            displayName = cleanName,
            email = cleanEmail,
            isGuest = false
        )

        p?.edit {
            putString(keyDisplayName(cleanEmail), cleanName)
            putString(keyPasswordSalt(cleanEmail), salt)
            putString(keyPasswordHash(cleanEmail), hash)
        }
        saveSession(account)
        _currentAccount.value = account
        return Result.success(account)
    }

    override fun continueOfflineGuest(): UserAccount {
        val guest = UserAccount(
            id = GUEST_ID,
            displayName = "Traveler",
            email = "",
            isGuest = true
        )
        saveSession(guest)
        _currentAccount.value = guest
        return guest
    }

    override fun signOut() {
        prefs?.edit {
            remove(KEY_SESSION_ID)
            remove(KEY_SESSION_NAME)
            remove(KEY_SESSION_EMAIL)
            remove(KEY_SESSION_GUEST)
        }
        _currentAccount.value = null
    }

    private fun loadSession(): UserAccount? {
        val p = prefs ?: return null
        val id = p.getString(KEY_SESSION_ID, null) ?: return null
        val name = p.getString(KEY_SESSION_NAME, "Traveler") ?: "Traveler"
        val email = p.getString(KEY_SESSION_EMAIL, "") ?: ""
        val isGuest = p.getBoolean(KEY_SESSION_GUEST, false)
        return UserAccount(id = id, displayName = name, email = email, isGuest = isGuest)
    }

    private fun saveSession(account: UserAccount) {
        prefs?.edit {
            putString(KEY_SESSION_ID, account.id)
            putString(KEY_SESSION_NAME, account.displayName)
            putString(KEY_SESSION_EMAIL, account.email)
            putBoolean(KEY_SESSION_GUEST, account.isGuest)
        }
    }

    private fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return Base64.getEncoder().encodeToString(bytes)
    }

    private fun hashPassword(password: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val input = "$salt:$password".toByteArray(Charsets.UTF_8)
        return Base64.getEncoder().encodeToString(digest.digest(input))
    }

    private fun keyDisplayName(email: String) = "acct_name_$email"
    private fun keyPasswordHash(email: String) = "acct_hash_$email"
    private fun keyPasswordSalt(email: String) = "acct_salt_$email"

    private companion object {
        const val PREFS_NAME = "aranya_local_auth"
        const val GUEST_ID = "offline_guest"
        const val KEY_SESSION_ID = "session_id"
        const val KEY_SESSION_NAME = "session_name"
        const val KEY_SESSION_EMAIL = "session_email"
        const val KEY_SESSION_GUEST = "session_guest"
    }
}
