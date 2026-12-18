package com.movietracker.app.data.repository

import com.movietracker.app.data.model.FollowDoc
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FollowRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
) {
    private fun col() = firestore.collection("follows")
    private fun docId(followerId: String, followingId: String) = "${followerId}_$followingId"

    private fun toFollow(id: String, data: Map<String, Any?>) = FollowDoc(
        followerId = data["followerId"] as? String ?: "",
        followingId = data["followingId"] as? String ?: "",
        createdAt = (data["createdAt"] as? Number)?.toLong() ?: 0L,
    )

    fun observeFollowing(uid: String): Flow<List<FollowDoc>> = callbackFlow {
        val reg = col().whereEqualTo("followerId", uid).addSnapshotListener { snap, _ ->
            if (snap != null) trySend(snap.documents.map { toFollow(it.id, it.data.orEmpty()) })
        }
        awaitClose { reg.remove() }
    }

    fun observeFollowers(uid: String): Flow<List<FollowDoc>> = callbackFlow {
        val reg = col().whereEqualTo("followingId", uid).addSnapshotListener { snap, _ ->
            if (snap != null) trySend(snap.documents.map { toFollow(it.id, it.data.orEmpty()) })
        }
        awaitClose { reg.remove() }
    }

    suspend fun getFollowingIds(uid: String): List<String> {
        val snap = col().whereEqualTo("followerId", uid).get().await()
        return snap.documents.mapNotNull { it.getString("followingId") }
    }

    suspend fun getFollowerIds(uid: String): List<String> {
        val snap = col().whereEqualTo("followingId", uid).get().await()
        return snap.documents.mapNotNull { it.getString("followerId") }
    }

    suspend fun isFollowing(followerId: String, followingId: String): Boolean =
        col().document(docId(followerId, followingId)).get().await().exists()

    suspend fun follow(followerId: String, followingId: String) {
        if (followerId == followingId) return
        col().document(docId(followerId, followingId)).set(
            mapOf(
                "followerId" to followerId,
                "followingId" to followingId,
                "createdAt" to System.currentTimeMillis(),
            )
        ).await()
    }

    suspend fun unfollow(followerId: String, followingId: String) {
        col().document(docId(followerId, followingId)).delete().await()
    }
}
