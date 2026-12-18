package com.movietracker.app.data.repository

import android.net.Uri
import com.movietracker.app.data.model.UserProfile
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val storage: FirebaseStorage,
) {
    private fun users() = firestore.collection("users")

    private fun toProfile(uid: String, data: Map<String, Any?>): UserProfile = UserProfile(
        uid = uid,
        username = data["username"] as? String ?: "",
        usernameLower = data["usernameLower"] as? String ?: "",
        photoUrl = data["photoUrl"] as? String,
        bio = data["bio"] as? String ?: "",
        createdAt = (data["createdAt"] as? Number)?.toLong() ?: 0L,
    )

    suspend fun getProfile(uid: String): UserProfile? {
        val doc = users().document(uid).get().await()
        if (!doc.exists()) return null
        return toProfile(uid, doc.data.orEmpty())
    }

    fun observeProfile(uid: String): Flow<UserProfile?> = callbackFlow {
        val reg = users().document(uid).addSnapshotListener { snap, _ ->
            trySend(if (snap != null && snap.exists()) toProfile(uid, snap.data.orEmpty()) else null)
        }
        awaitClose { reg.remove() }
    }

    suspend fun fetchUsers(ids: List<String>): List<UserProfile> {
        if (ids.isEmpty()) return emptyList()
        val results = mutableListOf<UserProfile>()
        ids.distinct().chunked(10).forEach { chunk ->
            val snap = users().whereIn(FieldPath.documentId(), chunk).get().await()
            snap.documents.forEach { doc ->
                results += toProfile(doc.id, doc.data.orEmpty())
            }
        }
        return results
    }

    suspend fun searchUsers(query: String, excludeUid: String? = null): List<UserProfile> {
        val q = query.trim().lowercase()
        if (q.isBlank()) return emptyList()
        val snap = users()
            .orderBy("usernameLower")
            .startAt(q)
            .endAt(q + "\uF8FF")
            .limit(20)
            .get()
            .await()
        return snap.documents
            .mapNotNull { doc ->
                val data = doc.data.orEmpty()
                toProfile(doc.id, data).takeIf { it.uid != excludeUid && it.username.isNotBlank() }
            }
    }

    suspend fun updateProfile(uid: String, bio: String, photoUrl: String?) {
        users().document(uid).update(
            mapOf("bio" to bio.trim().take(160), "photoUrl" to photoUrl)
        ).await()
    }

    suspend fun uploadAvatar(uid: String, uri: Uri): String {
        val ref = storage.reference.child("users/$uid/avatar.jpg")
        ref.putFile(uri).await()
        return ref.downloadUrl.await().toString()
    }
}
