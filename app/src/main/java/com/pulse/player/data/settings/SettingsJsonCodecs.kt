package com.pulse.player.data.settings

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

internal object SettingsJsonCodecs {
    fun decodeSortRaw(raw: String?): Map<String, Any?>? {
        if (raw == null) return null
        return runCatching {
            val json = JSONObject(raw)
            val map = mutableMapOf<String, Any?>()
            val keys = json.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val sub = json.optJSONObject(k)
                if (sub != null) {
                    val subMap = mutableMapOf<String, Any?>()
                    val subKeys = sub.keys()
                    while (subKeys.hasNext()) {
                        val sk = subKeys.next()
                        subMap[sk] = sub.get(sk)
                    }
                    map[k] = subMap
                }
            }
            map
        }.getOrNull()
    }

    fun sortFor(screen: String, raw: Map<String, Any?>?): Pair<String, Int> {
        val o = raw?.get(screen) as? Map<*, *>
        val key = o?.get("key") as? String ?: when (screen) {
            "Album_" -> "album"
            "Album_Song" -> "sortTrackNumber"
            "Artist_" -> "artist"
            "Artist_Song" -> "dateAdded"
            "Genre_" -> "name"
            "Genre_Song" -> "dateAdded"
            else -> "dateAdded"
        }
        val order = (o?.get("order") as? Number)?.toInt() ?: when (screen) {
            "Album_", "Album_Song", "Artist_", "Genre_" -> 1
            else -> -1
        }
        return key to order
    }

    fun decodeRecentSearches(raw: String?): List<String> {
        if (raw == null) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val s = arr.optString(i).trim()
                    if (s.isNotBlank()) add(s)
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeRecentSearchAdded(existingRaw: String?, query: String): String {
        val current = decodeRecentSearches(existingRaw ?: "[]")
        val next = (listOf(query) + current.filterNot { it.equals(query, ignoreCase = true) }).take(8)
        return JSONArray(next).toString()
    }

    fun encodeRecentSearchRemoved(existingRaw: String?, query: String): String {
        val current = decodeRecentSearches(existingRaw ?: "[]")
            .filterNot { it.equals(query, ignoreCase = true) }
        return JSONArray(current).toString()
    }

    fun decodeSoundProfiles(raw: String?): List<SoundProfile> {
        if (raw == null) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val bandsArr = o.optJSONArray("bands")
                    val bands = buildList {
                        if (bandsArr != null) {
                            for (b in 0 until bandsArr.length()) {
                                add(bandsArr.optInt(b, 0))
                            }
                        }
                    }
                    add(
                        SoundProfile(
                            id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                            name = o.optString("name").ifBlank { "Custom Profile" },
                            bandLevels = bands,
                            bassStrength = o.optInt("bass", 0).coerceIn(0, 1000),
                            virtualizerStrength = o.optInt("virt", 0).coerceIn(0, 1000),
                            reverbIndex = o.optInt("reverb", 0).coerceIn(0, 6),
                            speed = o.optDouble("speed", 1.0).toFloat().coerceIn(0.5f, 2.0f),
                            pitchSemitones = o.optDouble("pitch", 0.0).toFloat().coerceIn(-6f, 6f),
                            isBuiltIn = false,
                            limiterEnabled = o.optBoolean("limiter", true),
                            channelBalance = o.optDouble("balance", 0.0).toFloat().coerceIn(-1f, 1f),
                            monoMode = o.optBoolean("mono", false)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeSoundProfileSaved(existingRaw: String?, profile: SoundProfile): String {
        val current = runCatching {
            val arr = JSONArray(existingRaw ?: "[]")
            (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }
        }.getOrDefault(emptyList())
        val obj = JSONObject().apply {
            put("id", profile.id)
            put("name", profile.name)
            put("bands", JSONArray(profile.bandLevels))
            put("bass", profile.bassStrength)
            put("virt", profile.virtualizerStrength)
            put("reverb", profile.reverbIndex)
            put("speed", profile.speed.toDouble())
            put("pitch", profile.pitchSemitones.toDouble())
            put("limiter", profile.limiterEnabled)
            put("balance", profile.channelBalance.toDouble())
            put("mono", profile.monoMode)
        }
        val next = JSONArray().apply {
            put(obj)
            current.filterNot { it.optString("id") == profile.id }.take(11).forEach { put(it) }
        }
        return next.toString()
    }

    fun encodeSoundProfileDeleted(existingRaw: String?, id: String): String {
        val current = runCatching {
            val arr = JSONArray(existingRaw ?: "[]")
            (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }
        }.getOrDefault(emptyList())
        val next = JSONArray().apply {
            current.filterNot { it.optString("id") == id }.forEach { put(it) }
        }
        return next.toString()
    }

    fun decodeStringMap(raw: String?): Map<String, String> {
        if (raw == null) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = obj.optString(k)
                    if (k.isNotBlank() && v.isNotBlank()) put(k, v)
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun encodeLegacyDeviceProfile(existingRaw: String?, cleanKey: String, profileId: String?): String {
        val obj = runCatching { JSONObject(existingRaw ?: "{}") }.getOrElse { JSONObject() }
        if (profileId.isNullOrBlank()) obj.remove(cleanKey) else obj.put(cleanKey, profileId)
        return obj.toString()
    }

    fun decodeArtistSplitExceptions(raw: String?): Set<String> {
        if (raw == null) return emptySet()
        return runCatching {
            val arr = JSONArray(raw)
            buildSet {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i).trim().lowercase()
                    if (v.isNotBlank()) add(v)
                }
            }
        }.getOrDefault(emptySet())
    }

    fun encodeArtistSplitExceptions(exceptions: Set<String>): String {
        val normalized = exceptions.map { it.trim().lowercase() }.filter { it.isNotBlank() }.toSet()
        return JSONArray(normalized.toList()).toString()
    }

    fun encodeArtistSplitExceptionAdded(existingRaw: String?, clean: String): String {
        val current = decodeArtistSplitExceptions(existingRaw ?: "[]")
        return JSONArray((current + clean).filter { it.isNotBlank() }).toString()
    }

    fun encodeArtistSplitExceptionRemoved(existingRaw: String?, clean: String): String {
        val current = decodeArtistSplitExceptions(existingRaw ?: "[]")
        return JSONArray((current - clean).filter { it.isNotBlank() }).toString()
    }
}
