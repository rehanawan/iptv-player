package com.rehan.iptvtv.data

data class Credentials(
    val server: String,
    val username: String,
    val password: String,
)

data class AccountInfo(
    val status: String,
    /** Unix seconds, or null for "unlimited". */
    val expiresAt: Long?,
    val maxConnections: String,
    val activeConnections: String,
)

data class Category(val id: String, val name: String)

data class LiveChannel(
    val streamId: String,
    val num: Int,
    val name: String,
    val logo: String?,
    val categoryId: String,
    val epgChannelId: String?,
    val hasArchive: Boolean,
)

data class Movie(
    val streamId: String,
    val name: String,
    val poster: String?,
    val categoryId: String,
    val extension: String,
    val rating: String?,
)

data class Series(
    val seriesId: String,
    val name: String,
    val cover: String?,
    val categoryId: String,
    val plot: String?,
)

data class Episode(
    val id: String,
    val season: Int,
    val episodeNum: Int,
    val title: String,
    val extension: String,
    val image: String?,
)

data class EpgEntry(
    val title: String,
    val description: String,
    /** Unix seconds */
    val start: Long,
    /** Unix seconds */
    val end: Long,
)

/** One playable entry handed to the player. */
data class PlayItem(
    val title: String,
    val url: String,
    val isLive: Boolean,
    val streamId: String? = null,
    val logo: String? = null,
)
