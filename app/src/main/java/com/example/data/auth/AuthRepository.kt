package com.example.data.auth

import kotlinx.coroutines.delay

data class LinkedGoogleProfile(
    val displayName: String,
    val email: String,
)

/**
 * Clean authentication abstraction allowing seamless migration to real
 * Credential Manager / Firebase Auth later without changing UI code.
 */
interface AuthRepository {
    suspend fun linkWithGoogle(currentDisplayName: String): Result<LinkedGoogleProfile>
    suspend fun signOut()
}

/**
 * Zero-friction simulated Google Sign-In flow for local preview builds
 * (no google-services Gradle plugin required).
 */
class SimulatedGoogleAuthRepository : AuthRepository {
    override suspend fun linkWithGoogle(currentDisplayName: String): Result<LinkedGoogleProfile> {
        delay(650L)
        val cleanName = currentDisplayName.trim()
            .takeIf { it.isNotBlank() && !it.equals("Focused Mind", ignoreCase = true) }
            ?: "Alex Rivera"
        val emailSlug = cleanName.lowercase().replace(Regex("[^a-z0-9]+"), ".").trim('.')
            .ifBlank { "anchor.member" }
        return Result.success(
            LinkedGoogleProfile(
                displayName = cleanName,
                email = "$emailSlug@gmail.com",
            ),
        )
    }

    override suspend fun signOut() {
        delay(250L)
    }
}
