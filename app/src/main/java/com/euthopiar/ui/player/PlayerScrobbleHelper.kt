package com.euthopiar.ui.player

import android.content.Context
import com.euthopiar.core.model.MediaType
import com.euthopiar.core.sync.simkl.SimklClient
import com.euthopiar.core.sync.simkl.SimklEpisodeItem
import com.euthopiar.core.sync.simkl.SimklIds
import com.euthopiar.core.sync.simkl.SimklScrobbleItem
import com.euthopiar.core.sync.simkl.SimklScrobblePayload
import com.euthopiar.core.sync.simkl.SimklSyncItem
import com.euthopiar.core.sync.simkl.SimklSyncPayload
import com.euthopiar.core.sync.trakt.TraktClient
import com.euthopiar.core.sync.trakt.TraktEpisode
import com.euthopiar.core.sync.trakt.TraktIds
import com.euthopiar.core.sync.trakt.TraktMovie
import com.euthopiar.core.sync.trakt.TraktScrobbleBody
import com.euthopiar.core.sync.trakt.TraktShow
import com.euthopiar.data.preferences.PreferencesRepository
import com.euthopiar.data.sync.MediaSyncManager
import kotlinx.coroutines.flow.first

/**
 * Pure network scrobble helpers for Trakt and Simkl extracted from [PlayerViewModel].
 */
internal object PlayerScrobbleHelper {

    suspend fun scrobbleToTrakt(
        context: Context,
        preferencesRepository: PreferencesRepository,
        action: String,
        progressPercent: Float,
        isTv: Boolean,
        mediaTitle: String,
        mediaYear: Int?,
        seasonNumber: Int?,
        episodeNumber: Int?,
        episodeTitle: String?,
        cleanMediaId: String?,
        currentImdbId: String?
    ) {
        try {
            val token = preferencesRepository.traktAccessToken.first()
            val enabled = preferencesRepository.traktScrobbleEnabled.first()
            if (!enabled || token.isBlank()) return
            val cleanId = cleanMediaId?.trim()?.removePrefix("tmdb:")?.removePrefix("tmdb/")
            val tmdbLong = cleanId?.toLongOrNull()
            val imdbStr = currentImdbId?.takeIf { it.startsWith("tt") } ?: cleanId?.takeIf { it.startsWith("tt") }
            val traktIds = TraktIds(tmdb = tmdbLong, imdb = imdbStr)
            val body = if (isTv) {
                TraktScrobbleBody(
                    show = TraktShow(title = mediaTitle, year = mediaYear, ids = traktIds),
                    episode = TraktEpisode(
                        season = seasonNumber ?: 1,
                        number = episodeNumber ?: 1,
                        title = episodeTitle
                    ),
                    progress = progressPercent.coerceIn(0f, 100f)
                )
            } else {
                TraktScrobbleBody(
                    movie = TraktMovie(title = mediaTitle, year = mediaYear, ids = traktIds),
                    progress = progressPercent.coerceIn(0f, 100f)
                )
            }
            val result = TraktClient.getInstance().scrobble(action, token, body)
            if (result.isFailure && result.exceptionOrNull()?.message?.contains("401") == true) {
                val refreshed = MediaSyncManager.getInstance(context).refreshTraktTokenOnUnauthorized(token)
                if (!refreshed.isNullOrBlank()) {
                    TraktClient.getInstance().scrobble(action, refreshed, body)
                }
            }
        } catch (_: Exception) {}
    }

    suspend fun scrobbleToSimkl(
        preferencesRepository: PreferencesRepository,
        action: String,
        progressPercent: Float,
        isTv: Boolean,
        mediaTitle: String,
        mediaYear: Int?,
        seasonNumber: Int?,
        episodeNumber: Int?,
        cleanMediaId: String?,
        currentImdbId: String?
    ) {
        try {
            val token = preferencesRepository.simklAccessToken.first()
            val enabled = preferencesRepository.simklScrobbleEnabled.first()
            if (!enabled || token.isBlank()) return
            val cleanId = cleanMediaId?.trim()?.removePrefix("tmdb:")?.removePrefix("tmdb/")
            val tmdbLong = cleanId?.toLongOrNull()
            val imdbStr = currentImdbId?.takeIf { it.startsWith("tt") } ?: cleanId?.takeIf { it.startsWith("tt") }
            val simklIds = SimklIds(tmdb = tmdbLong, imdb = imdbStr)
            val clampedProgress = progressPercent.coerceIn(0f, 100f)
            val payload = if (isTv) {
                SimklScrobblePayload(
                    show = SimklScrobbleItem(title = mediaTitle, year = mediaYear, ids = simklIds),
                    episode = SimklEpisodeItem(season = seasonNumber ?: 1, number = episodeNumber ?: 1),
                    progress = clampedProgress
                )
            } else {
                SimklScrobblePayload(
                    movie = SimklScrobbleItem(title = mediaTitle, year = mediaYear, ids = simklIds),
                    progress = clampedProgress
                )
            }
            SimklClient.getInstance().scrobble(action, token, payload)

            if (action == "pause" || action == "stop") {
                val toStatus = if (!isTv && clampedProgress >= 90f) "completed" else "watching"
                val syncItem = SimklSyncItem(title = mediaTitle, to = toStatus, ids = simklIds)
                val listPayload = if (isTv) {
                    SimklSyncPayload(shows = listOf(syncItem))
                } else {
                    SimklSyncPayload(movies = listOf(syncItem))
                }
                SimklClient.getInstance().addToLibrary(token, listPayload)
            }
        } catch (_: Exception) {}
    }

    fun isTvMediaForScrobble(
        currentType: MediaType,
        seasonNumber: Int?,
        episodeNumber: Int?,
        hasEpisodes: Boolean
    ): Boolean {
        return currentType == MediaType.TV_SERIES ||
            (currentType == MediaType.ANIME && (seasonNumber != null || episodeNumber != null || hasEpisodes))
    }
}
