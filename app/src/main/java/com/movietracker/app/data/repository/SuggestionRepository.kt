package com.movietracker.app.data.repository

import com.movietracker.app.data.model.Suggestion
import com.movietracker.app.data.model.SuggestionStatus
import com.movietracker.app.data.model.WatchStatus
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SuggestionRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
) {
    private fun col() = firestore.collection("suggestions")

    private fun toSuggestion(id: String, data: Map<String, Any?>) = Suggestion(
        id = id,
        fromUid = data["fromUid"] as? String ?: "",
        fromUsername = data["fromUsername"] as? String ?: "",
        toUid = data["toUid"] as? String ?: "",
        toUsername = data["toUsername"] as? String ?: "",
        tmdbId = (data["tmdbId"] as? Number)?.toInt() ?: 0,
        status = SuggestionStatus.fromWire(data["status"] as? String),
        createdAt = (data["createdAt"] as? Number)?.toLong() ?: 0L,
        respondedAt = (data["respondedAt"] as? Number)?.toLong(),
    )

    private fun observe(query: Query): Flow<List<Suggestion>> = callbackFlow {
        val reg = query.addSnapshotListener { snap, _ ->
            if (snap != null) {
                trySend(snap.documents.map { toSuggestion(it.id, it.data.orEmpty()) })
            }
        }
        awaitClose { reg.remove() }
    }

    fun observeReceived(uid: String): Flow<List<Suggestion>> = observe(
        col().whereEqualTo("toUid", uid).orderBy("createdAt", Query.Direction.DESCENDING)
    )

    fun observeSent(uid: String): Flow<List<Suggestion>> = observe(
        col().whereEqualTo("fromUid", uid).orderBy("createdAt", Query.Direction.DESCENDING)
    )

    suspend fun suggest(
        fromUid: String,
        fromUsername: String,
        toUid: String,
        toUsername: String,
        tmdbId: Int,
    ) {
        col().add(
            mapOf(
                "fromUid" to fromUid,
                "fromUsername" to fromUsername,
                "toUid" to toUid,
                "toUsername" to toUsername,
                "tmdbId" to tmdbId,
                "status" to SuggestionStatus.PENDING.wire,
                "createdAt" to System.currentTimeMillis(),
                "respondedAt" to null,
            )
        ).await()
    }

    /**
     * Accept in one transaction: mark the suggestion accepted and add the
     * movie to the recipient's watchlist with the suggester's name attached.
     * If the movie is already on the list, only the suggestion is updated.
     */
    suspend fun accept(suggestion: Suggestion) {
        val suggestionRef = col().document(suggestion.id)
        val watchlistRef = firestore.collection("watchlist")
            .document("${suggestion.toUid}_${suggestion.tmdbId}")

        firestore.runTransaction { tx ->
            val suggestionSnap = tx.get(suggestionRef)
            val watchlistSnap = tx.get(watchlistRef)
            if (!suggestionSnap.exists()) return@runTransaction null
            if (suggestionSnap.getString("status") != SuggestionStatus.PENDING.wire) return@runTransaction null

            val now = System.currentTimeMillis()
            tx.update(
                suggestionRef,
                mapOf("status" to SuggestionStatus.ACCEPTED.wire, "respondedAt" to now)
            )
            if (!watchlistSnap.exists()) {
                tx.set(
                    watchlistRef,
                    mapOf(
                        "ownerId" to suggestion.toUid,
                        "tmdbId" to suggestion.tmdbId,
                        "status" to WatchStatus.TO_WATCH.wire,
                        "rating" to null,
                        "note" to null,
                        "suggestedBy" to suggestion.fromUid,
                        "suggestedByName" to suggestion.fromUsername,
                        "addedAt" to now,
                        "watchedAt" to null,
                    )
                )
            }
            null
        }.await()
    }

    suspend fun ignore(suggestion: Suggestion) {
        col().document(suggestion.id).update(
            mapOf(
                "status" to SuggestionStatus.IGNORED.wire,
                "respondedAt" to System.currentTimeMillis(),
            )
        ).await()
    }
}
