package com.movietracker.app.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

class UsernameTakenException : Exception("That username is already taken.")

@Singleton
class AuthRepository @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
) {
    val currentUid: String? get() = auth.currentUser?.uid

    val authState: Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }.distinctUntilChanged()

    suspend fun isUsernameAvailable(username: String): Boolean {
        val lower = username.trim().lowercase()
        if (lower.isBlank()) return false
        return runCatching {
            !firestore.collection("usernames").document(lower).get().await().exists()
        }.getOrDefault(true)
    }

    /**
     * Creates the auth account and, in one transaction, claims the unique
     * username and writes the user profile. Rolls the auth account back if the
     * username claim fails so no half-created account is left behind.
     */
    suspend fun signUp(email: String, password: String, username: String) {
        val name = username.trim()
        val lower = name.lowercase()
        if (!isUsernameAvailable(name)) throw UsernameTakenException()

        val created = auth.createUserWithEmailAndPassword(email.trim(), password).await()
        val uid = created.user?.uid ?: throw IllegalStateException("Could not create account.")
        try {
            val usernameRef = firestore.collection("usernames").document(lower)
            val userRef = firestore.collection("users").document(uid)
            firestore.runTransaction { tx ->
                val snap = tx.get(usernameRef)
                if (snap.exists()) throw UsernameTakenException()
                tx.set(usernameRef, mapOf("uid" to uid))
                tx.set(
                    userRef,
                    mapOf(
                        "username" to name,
                        "usernameLower" to lower,
                        "photoUrl" to null,
                        "bio" to "",
                        "createdAt" to System.currentTimeMillis(),
                    )
                )
            }.await()
        } catch (e: Exception) {
            runCatching { created.user?.delete()?.await() }
            throw e
        }
    }

    suspend fun signIn(email: String, password: String) {
        auth.signInWithEmailAndPassword(email.trim(), password).await()
    }

    fun signOut() {
        auth.signOut()
    }
}
