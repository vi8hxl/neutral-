package com.movietracker.app.data.repository

import com.movietracker.app.data.model.WatchStatus
import com.movietracker.app.data.model.WatchlistItem
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WatchlistRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
) {
    private fun col() = firestore.collection("watchlist")
    private fun docId(uid: String, tmdbId: Int) = "${uid}_$tmdbId"

    private fun toItem(id: String, data: Map<String, Any?>): WatchlistItem = WatchlistItem(
        id = id,
        ownerId = data["ownerId"] as? String ?: "",
        tmdbId = (data["tmdbId"] as? Number)?.toInt() ?: 0,
        status = WatchStatus.fromWire(data["status"] as? String),
        rating = (data["rating"] as? Number)?.toInt(),
        note = data["note"] as? String,
        suggestedBy = data["suggestedBy"] as? String,
        suggestedByName = data["suggestedByName"] as? String,
        addedAt = (data["addedAt"] as? Number)?.toLong() ?: 0L,
        watchedAt = (data["watchedAt"] as? Number)?.toLong(),
    )

    private fun observe(query: Query): Flow<List<WatchlistItem>> = callbackFlow {
        val reg = query.addSnapshotListener { snap, _ ->
            if (snap != null) {
                trySend(snap.documents.map { toItem(it.id, it.data.orEmpty()) })
            }
        }
        awaitClose { reg.remove() }
    }

    /** Everything in the signed-in user's own list (to-watch + watched). */
    fun observeMine(uid: String): Flow<List<WatchlistItem>> = observe(
        col().whereEqualTo("ownerId", uid).orderBy("addedAt", Query.Direction.DESCENDING)
    )

    /** Public watched grid of any user (rules allow reading watched items). */
    fun observeWatched(uid: String): Flow<List<WatchlistItem>> = observe(
        col().whereEqualTo("ownerId", uid)
            .whereEqualTo("status", WatchStatus.WATCHED.wire)
            .orderBy("watchedAt", Query.Direction.DESCENDING)
    )

    suspend fun addToWatchlist(
        uid: String,
        tmdbId: Int,
        suggestedBy: String? = null,
        suggestedByName: String? = null,
    ): Boolean {
        val ref = col().document(docId(uid, tmdbId))
        if (ref.get().await().exists()) return false
        val data = mapOf(
            "ownerId" to uid,
            "tmdbId" to tmdbId,
            "status" to WatchStatus.TO_WATCH.wire,
            "rating" to null,
            "note" to null,
            "suggestedBy" to suggestedBy,
            "suggestedByName" to suggestedByName,
            "addedAt" to System.currentTimeMillis(),
            "watchedAt" to null,
        )
        ref.set(data).await()
        return true
    }

    suspend fun markWatched(uid: String, tmdbId: Int, rating: Int? = null, note: String? = null) {
        val updates = mutableMapOf<String, Any?>(
            "status" to WatchStatus.WATCHED.wire,
            "watchedAt" to System.currentTimeMillis(),
        )
        if (rating != null) updates["rating"] = rating
        if (note != null) updates["note"] = note
        col().document(docId(uid, tmdbId)).update(updates).await()
        onMovieWatched(uid, tmdbId)
    }

    suspend fun updateRating(uid: String, tmdbId: Int, rating: Int?, note: String?) {
        col().document(docId(uid, tmdbId)).update(
            mapOf("rating" to rating, "note" to note)
        ).await()
    }

    suspend fun remove(uid: String, tmdbId: Int) {
        col().document(docId(uid, tmdbId)).delete().await()
    }

    suspend fun find(uid: String, tmdbId: Int): WatchlistItem? {
        val doc = col().document(docId(uid, tmdbId)).get().await()
        if (!doc.exists()) return null
        return toItem(doc.id, doc.data.orEmpty())
    }

    /**
     * Feed hook — V1 has no home feed, but every "watched" write goes through
     * here so a future Cloud Function can fan out to followers' feeds.
     */
    private fun onMovieWatched(uid: String, tmdbId: Int) {}
}
