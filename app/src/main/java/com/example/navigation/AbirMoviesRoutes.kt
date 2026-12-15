package com.example.navigation

import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute

@Serializable
data object MoviesRoute

@Serializable
data object TvShowsRoute

@Serializable
data object SearchRoute

@Serializable
data object MyListRoute

@Serializable
data class DetailRoute(val subjectId: String)

@Serializable
data object SettingsRoute

@Serializable
data object DiagnosticsRoute

@Serializable
data class PlayerRoute(
    val subjectId: String,
    val seasonNumber: Int = 0,
    val episodeNumber: Int = 0,
    val isTrailer: Boolean = false
)
