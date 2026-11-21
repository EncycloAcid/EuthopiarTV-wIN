package com.euthopiar.tv.ecosystem

import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

object TvCompanionHandoffStore {

    private data class Entry(
        val id: String,
        val args: TvHandoffLaunchArgs,
        val createdAtMs: Long
    )

    private val entries = ConcurrentHashMap<String, Entry>()

    fun put(args: TvHandoffLaunchArgs): String {
        if (entries.size > 16) {
            entries.values
                .sortedBy { it.createdAtMs }
                .take((entries.size - 16).coerceAtLeast(1))
                .forEach { entries.remove(it.id) }
        }
        val id = UUID.randomUUID().toString()
        entries[id] = Entry(id = id, args = args, createdAtMs = System.currentTimeMillis())
        return id
    }

    fun consume(handoffId: String?): TvHandoffLaunchArgs? {
        val clean = handoffId?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return entries.remove(clean)?.args
    }
}
