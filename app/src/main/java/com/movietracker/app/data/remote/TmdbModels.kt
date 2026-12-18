package com.movietracker.app.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

@Serializable
data class TmdbMovie(
    val id: Int = 0,
    val title: String? = null,
    @SerialName("release_date") val releaseDate: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    val overview: String? = null,
) {
    val year: String get() = releaseDate?.take(4)?.takeIf { it.length == 4 } ?: ""
}

@Serializable
data class TmdbSearchResponse(
    val page: Int = 1,
    val results: List<TmdbMovie> = emptyList(),
)

@Serializable
data class TmdbMovieDetail(
    val id: Int = 0,
    val title: String? = null,
    @SerialName("release_date") val releaseDate: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    val overview: String? = null,
    val runtime: Int? = null,
    val credits: TmdbCredits? = null,
) {
    fun toMovie() = TmdbMovie(id, title, releaseDate, posterPath, overview)
    val year: String get() = releaseDate?.take(4)?.takeIf { it.length == 4 } ?: ""
}

@Serializable
data class TmdbCredits(
    val cast: List<TmdbCast> = emptyList(),
)

@Serializable
data class TmdbCast(
    val id: Int = 0,
    val name: String = "",
    val character: String? = null,
    @SerialName("profile_path") val profilePath: String? = null,
)

interface TmdbApi {
    @GET("search/movie")
    suspend fun searchMovies(
        @Query("query") query: String,
        @Query("language") language: String = "en-US",
        @Query("include_adult") includeAdult: Boolean = false,
        @Query("page") page: Int = 1,
    ): TmdbSearchResponse

    @GET("movie/{id}")
    suspend fun movieDetail(
        @Path("id") id: Int,
        @Query("append_to_response") appendToResponse: String = "credits",
        @Query("language") language: String = "en-US",
    ): TmdbMovieDetail
}
