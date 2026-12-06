package com.euthopiar.ui.home

import com.euthopiar.data.local.PlaybackHistoryEntity
import org.junit.Test
import java.util.Calendar
import java.util.concurrent.TimeUnit
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WeeklyWatchStatsTest {
    private fun entry(id: String, watchedAt: Long, positionMin: Long, completed: Boolean = false) = PlaybackHistoryEntity(
        id = id, mediaId = id, title = id, episodeTitle = null, seasonNumber = null, episodeNumber = null,
        posterUrl = null, backdropUrl = null, currentPositionMs = TimeUnit.MINUTES.toMillis(positionMin),
        durationMs = TimeUnit.MINUTES.toMillis(120), lastWatchedTimestamp = watchedAt, isCompleted = completed,
    )

    @Test
    fun bucketsByDayAndIgnoresOlderThanAWeek() {
        // Noon today, so "earlier today" and whole days back are unambiguous.
        val now = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 12); set(Calendar.MINUTE, 0) }.timeInMillis
        val day = TimeUnit.DAYS.toMillis(1)
        val stats = weeklyWatchStats(
            listOf(
                entry("today", now - TimeUnit.HOURS.toMillis(2), 90),
                entry("yesterday", now - day, 30, completed = true),
                entry("sixDaysAgo", now - 6 * day, 45),
                entry("tooOld", now - 9 * day, 300),
            ),
            now,
        )
        assertEquals(3, stats.titles)
        assertEquals(1, stats.finished)
        assertEquals(TimeUnit.MINUTES.toMillis(165), stats.watchedMs)
        assertEquals(TimeUnit.MINUTES.toMillis(90), stats.perDayMs[6])
        assertEquals(TimeUnit.MINUTES.toMillis(30), stats.perDayMs[5])
        assertEquals(TimeUnit.MINUTES.toMillis(45), stats.perDayMs[0])
        assertEquals("today", stats.favourite?.mediaId)
        assertEquals(7, stats.dayLabels.size)
    }

    @Test
    fun emptyHistoryIsEmpty() {
        assertTrue(weeklyWatchStats(emptyList()).isEmpty)
    }
}
