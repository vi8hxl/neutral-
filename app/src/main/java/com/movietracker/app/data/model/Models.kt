package com.movietracker.app.data.model

enum class WatchStatus(val wire: String) {
    TO_WATCH("to_watch"),
    WATCHED("watched");

    companion object {
        fun fromWire(value: String?) = entries.firstOrNull { it.wire == value } ?: TO_WATCH
    }
}

enum class SuggestionStatus(val wire: String) {
    PENDING("pending"),
    ACCEPTED("accepted"),
    IGNORED("ignored");

    companion object {
        fun fromWire(value: String?) = entries.firstOrNull { it.wire == value } ?: PENDING
    }
}

data class UserProfile(
    val uid: String = "",
    val username: String = "",
    val usernameLower: String = "",
    val photoUrl: String? = null,
    val bio: String = "",
    val createdAt: Long = 0L,
)

data class WatchlistItem(
    val id: String = "",
    val ownerId: String = "",
    val tmdbId: Int = 0,
    val status: WatchStatus = WatchStatus.TO_WATCH,
    val rating: Int? = null,
    val note: String? = null,
    val suggestedBy: String? = null,
    val suggestedByName: String? = null,
    val addedAt: Long = 0L,
    val watchedAt: Long? = null,
)

data class FollowDoc(
    val followerId: String = "",
    val followingId: String = "",
    val createdAt: Long = 0L,
)

data class Suggestion(
    val id: String = "",
    val fromUid: String = "",
    val fromUsername: String = "",
    val toUid: String = "",
    val toUsername: String = "",
    val tmdbId: Int = 0,
    val status: SuggestionStatus = SuggestionStatus.PENDING,
    val createdAt: Long = 0L,
    val respondedAt: Long? = null,
)
