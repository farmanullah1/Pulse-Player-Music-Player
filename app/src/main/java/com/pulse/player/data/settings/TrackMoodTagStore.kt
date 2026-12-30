package com.pulse.player.data.settings

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject

enum class TrackMoodTag(val id: String, val label: String) {
    CHILL("chill", "Chill"),
    FOCUS("focus", "Focus"),
    ENERGETIC("energetic", "Energetic"),
    LATE_NIGHT("late_night", "Late Night"),
    NOSTALGIC("nostalgic", "Nostalgic"),
    WORKOUT("workout", "Workout")
}

/**
 * Lightweight offline SharedPreferences store mapping trackId -> Set<moodTagId>
 * with zero Room schema changes.
 */
object TrackMoodTagStore {
    private const val PREFS_NAME = "pulse_mood_tags"
    private const val KEY_MAP = "track_mood_map_json"

    private val _tagsByTrack = MutableStateFlow<Map<String, Set<String>>>(emptyMap())
    val tagsByTrack: StateFlow<Map<String, Set<String>>> = _tagsByTrack.asStateFlow()

    @Volatile private var loaded = false

    fun ensureLoaded(ctx: Context) {
        if (loaded) return
        loaded = true
        runCatching {
            val prefs = ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val raw = prefs.getString(KEY_MAP, null) ?: return
            val obj = JSONObject(raw)
            val map = mutableMapOf<String, Set<String>>()
            obj.keys().forEach { key ->
                val arr = obj.optJSONArray(key) ?: return@forEach
                val set = mutableSetOf<String>()
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i)
                    if (v.isNotBlank()) set += v
                }
                if (set.isNotEmpty()) map[key] = set
            }
            _tagsByTrack.value = map
        }
    }

    fun toggleTag(ctx: Context, trackId: String, tag: TrackMoodTag) {
        ensureLoaded(ctx)
        _tagsByTrack.update { current ->
            val next = current.toMutableMap()
            val set = next[trackId]?.toMutableSet() ?: mutableSetOf()
            if (tag.id in set) set.remove(tag.id) else set.add(tag.id)
            if (set.isEmpty()) next.remove(trackId) else next[trackId] = set
            persist(ctx, next)
            next
        }
    }

    private fun persist(ctx: Context, map: Map<String, Set<String>>) {
        runCatching {
            val root = JSONObject()
            map.forEach { (trackId, tags) ->
                val arr = JSONArray()
                tags.forEach { arr.put(it) }
                root.put(trackId, arr)
            }
            ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_MAP, root.toString())
                .apply()
        }
    }
}
