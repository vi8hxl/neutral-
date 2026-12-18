package com.movietracker.app.data.repository

import com.movietracker.app.BuildConfig
import com.movietracker.app.data.model.Suggestion
import com.movietracker.app.data.model.WatchlistItem
import com.movietracker.app.data.model.WatchStatus
import com.movietracker.app.data.remote.TmdbApi
import com.movietracker.app.data.remote.TmdbMovie
import com.movietracker.app.data.remote.TmdbMovieDetail
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

class TmdbConfigException : Exception("TMDB API key is missing. Add TMDB_API_KEY to local.properties and rebuild.")

/** Combines a stored watchlist row with live TMDB movie data. */
data class WatchlistEntry(
    val item: WatchlistItem,
    val movie: TmdbMovie?,
)

@Singleton
class TmdbRepository @Inject constructor(
    private val api: TmdbApi,
) {
    private val movieCache = ConcurrentHashMap<Int, TmdbMovie>()
    private val detailCache = ConcurrentHashMap<Int, TmdbMovieDetail>()
    private val fetchMutex = Mutex()

    private fun requireToken() {
        if (BuildConfig.TMDB_ACCESS_TOKEN.isBlank()) throw TmdbConfigException()
    }

    fun posterUrl(path: String?, size: String = "w500"): String? =
        path?.takeIf { it.isNotBlank() }?.let { "https://image.tmdb.org/t/p/$size$it" }

    suspend fun searchMovies(query: String): List<TmdbMovie> {
        requireToken()
        val q = query.trim()
        if (q.isBlank()) return emptyList()
        return api.searchMovies(q).results.filter { it.id != 0 }
    }

    suspend fun getMovie(tmdbId: Int): TmdbMovie {
        movieCache[tmdbId]?.let { return it }
        requireToken()
        val detail = api.movieDetail(tmdbId)
        val movie = detail.toMovie()
        movieCache[tmdbId] = movie
        return movie
    }

    suspend fun getMovieDetail(tmdbId: Int): TmdbMovieDetail {
        detailCache[tmdbId]?.let { return it }
        requireToken()
        val detail = api.movieDetail(tmdbId)
        movieCache[tmdbId] = detail.toMovie()
        detailCache[tmdbId] = detail
        return detail
    }

    suspend fun setMovieCache(movie: TmdbMovie) {
        movieCache.putIfAbsent(movie.id, movie)
    }

    /** Resolves movie details for a list of watchlist rows (cached, max ~8 concurrent). */
    suspend fun attachMovies(items: List<WatchlistItem>, onPartial: (List<WatchlistEntry>) -> Unit): List<WatchlistEntry> {
        val movies = HashMap<Int, TmdbMovie>()
        items.map { it.tmdbId }.distinct().forEach { id ->
            runCatching { getMovie(id) }.getOrNull()?.let { movies[id] = it }
            onPartial(items.map { WatchlistEntry(it, movies[it.tmdbId]) })
        }
        return items.map { WatchlistEntry(it, movies[it.tmdbId]) }
    }

    /**
     * Feed hook placeholder: when the future home feed is built, this is the
     * natural place to translate a watched item / suggestion into a feed event.
     */
    suspend fun warmMovies(items: List<WatchlistItem>) {
        items.filter { it.status == WatchStatus.WATCHED }.map { it.tmdbId }.distinct().forEach { id ->
            fetchMutex.withLock { runCatching { getMovie(id) } }
        }
    }

    fun suggestionTmdbId(suggestion: Suggestion): Int = suggestion.tmdbId
}
