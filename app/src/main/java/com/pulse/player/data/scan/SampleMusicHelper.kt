package com.pulse.player.data.scan

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.net.Uri
import com.pulse.player.data.db.LyricsEntity
import com.pulse.player.data.db.PlaylistEntity
import com.pulse.player.data.db.PlaylistTrackEntity
import com.pulse.player.data.db.PulseDb
import com.pulse.player.data.db.TrackEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object SampleMusicHelper {

    const val SAMPLE_TRACK_ID = "sample:pulse_horizon"
    const val PLAYLIST_NIGHT_DRIVE = "Frosted Night Drive"
    const val PLAYLIST_FOCUS_AMBIENT = "Focus & Ambient"
    const val PLAYLIST_LATE_NIGHT = "Late Night Chill"
    private const val PREFS_NAME = "sample_music_prefs"
    private const val KEY_AUTO_SEEDED = "auto_seeded_v2"
    private val SAFE_KEY_REGEX = Regex("[^a-zA-Z0-9._-]")

    data class SampleSpec(
        val id: String,
        val fileStem: String,
        val title: String,
        val artist: String,
        val album: String,
        val genre: String,
        val trackNumber: Int,
        val durationSeconds: Int,
        val notesPerSec: Double,
        val chords: List<List<Double>>,
        val topColor: Int,
        val midColor: Int,
        val bottomColor: Int,
        val glowColor: Int,
        val motif: CoverMotif,
        val hasPercussion: Boolean = true,
        val syncedLyrics: String = ""
    )

    enum class CoverMotif { SUN, PRISM, WAVES, VINYL, RINGS, AURORA }

    val SAMPLE_SPECS: List<SampleSpec> = listOf(
        SampleSpec(
            id = SAMPLE_TRACK_ID,
            fileStem = "pulse_horizon",
            title = "Pulse Horizon",
            artist = "Pulse Studio",
            album = "Neon Drift",
            genre = "Synthwave",
            trackNumber = 1,
            durationSeconds = 36,
            notesPerSec = 4.0,
            chords = listOf(
                listOf(261.63, 329.63, 392.00, 523.25),
                listOf(196.00, 246.94, 293.66, 392.00),
                listOf(220.00, 261.63, 329.63, 440.00),
                listOf(174.61, 220.00, 261.63, 349.23)
            ),
            topColor = 0xFF2A0845.toInt(),
            midColor = 0xFF6441A5.toInt(),
            bottomColor = 0xFF00C3FF.toInt(),
            glowColor = 0xFFFF2A6D.toInt(),
            motif = CoverMotif.SUN,
            hasPercussion = true,
            syncedLyrics = """
                [00:00.50]Neon skyline waking up in violet haze
                [00:05.60]Cruising past the midnight signs in slow replay
                [00:11.00]Pulse horizon glowing bright across the glass
                [00:16.40]Chasing echoes of the synthwave fading fast
                [00:21.80]Turn the dial up, let the warm bass carry through
                [00:27.20]Every mile feels golden under electric blue
                [00:32.00]Ride the signal softly till the morning breaks
            """.trimIndent()
        ),
        SampleSpec(
            id = "sample:frosted_glass",
            fileStem = "frosted_glass",
            title = "Frosted Glass",
            artist = "Aurora Lab",
            album = "Glass Sessions",
            genre = "Ambient",
            trackNumber = 2,
            durationSeconds = 36,
            notesPerSec = 2.0,
            chords = listOf(
                listOf(293.66, 369.99, 440.00, 554.37),
                listOf(246.94, 293.66, 369.99, 493.88),
                listOf(196.00, 246.94, 293.66, 392.00),
                listOf(220.00, 277.18, 329.63, 440.00)
            ),
            topColor = 0xFF0F2040.toInt(),
            midColor = 0xFF4F8FF7.toInt(),
            bottomColor = 0xFFA6E3FF.toInt(),
            glowColor = 0xFFC084FC.toInt(),
            motif = CoverMotif.PRISM,
            hasPercussion = false,
            syncedLyrics = """
                [00:00.80]Light bends softly through the frosted window pane
                [00:06.20]Quiet chords drift slowly like a winter rain
                [00:11.60]Hold a breath inside the shimmer and the hush
                [00:17.00]Colors blur together in a cobalt brush
                [00:22.40]Weightless notes hang suspended in the air
                [00:27.80]Nothing left to rush, nowhere else to be
                [00:32.20]Let the room dissolve in silver clarity
            """.trimIndent()
        ),
        SampleSpec(
            id = "sample:midnight_coast",
            fileStem = "midnight_coast",
            title = "Midnight Coast",
            artist = "Sora Tide",
            album = "Ocean Echoes",
            genre = "Chillwave",
            trackNumber = 3,
            durationSeconds = 36,
            notesPerSec = 3.0,
            chords = listOf(
                listOf(164.81, 207.65, 246.94, 329.63),
                listOf(220.00, 261.63, 329.63, 415.30),
                listOf(196.00, 246.94, 293.66, 369.99),
                listOf(146.83, 185.00, 220.00, 293.66)
            ),
            topColor = 0xFF031926.toInt(),
            midColor = 0xFF0F6B7A.toInt(),
            bottomColor = 0xFF4CE0B3.toInt(),
            glowColor = 0xFF7AE7FF.toInt(),
            motif = CoverMotif.WAVES,
            hasPercussion = true,
            syncedLyrics = """
                [00:00.60]Silver moonlight ripples on the midnight coast
                [00:05.80]Salt air humming softly where the waves roll close
                [00:11.20]Lanterns blink along the quiet harbor wall
                [00:16.60]Tides keep steady rhythm as the shadows fall
                [00:22.00]Distant beacons shimmer cyan on the deep
                [00:27.40]Ocean echoes lull the restless world to sleep
                [00:32.00]Drifting out beyond the quiet shoreline glow
            """.trimIndent()
        ),
        SampleSpec(
            id = "sample:amber_vinyl",
            fileStem = "amber_vinyl",
            title = "Amber Vinyl",
            artist = "The Warm Keys",
            album = "Studio Tape",
            genre = "Lo-Fi",
            trackNumber = 4,
            durationSeconds = 36,
            notesPerSec = 2.5,
            chords = listOf(
                listOf(174.61, 220.00, 261.63, 329.63),
                listOf(164.81, 196.00, 246.94, 311.13),
                listOf(146.83, 174.61, 220.00, 261.63),
                listOf(196.00, 246.94, 293.66, 349.23)
            ),
            topColor = 0xFF24130C.toInt(),
            midColor = 0xFF9C4A1A.toInt(),
            bottomColor = 0xFFFFB347.toInt(),
            glowColor = 0xFFFFE0A3.toInt(),
            motif = CoverMotif.VINYL,
            hasPercussion = true,
            syncedLyrics = """
                [00:00.70]Drop the needle gently on the amber groove
                [00:06.00]Coffee steam curls upward while the records move
                [00:11.40]Warm electric keys paint honey on the floor
                [00:16.80]Soft tape hiss and crackle frame an open door
                [00:22.20]Keep the pages turning till the evening ends
                [00:27.50]Analog nostalgia feels like old-time friends
                [00:32.20]Golden static fades into the night again
            """.trimIndent()
        ),
        SampleSpec(
            id = "sample:rose_dusk",
            fileStem = "rose_dusk",
            title = "Rose Dusk",
            artist = "Velvet Signal",
            album = "After Hours",
            genre = "Downtempo",
            trackNumber = 5,
            durationSeconds = 36,
            notesPerSec = 3.0,
            chords = listOf(
                listOf(233.08, 293.66, 349.23, 440.00),
                listOf(196.00, 233.08, 293.66, 349.23),
                listOf(155.56, 196.00, 233.08, 311.13),
                listOf(174.61, 220.00, 261.63, 349.23)
            ),
            topColor = 0xFF2B0F2E.toInt(),
            midColor = 0xFFB83B6D.toInt(),
            bottomColor = 0xFFFF9A8B.toInt(),
            glowColor = 0xFFFFD1DC.toInt(),
            motif = CoverMotif.RINGS,
            hasPercussion = false,
            syncedLyrics = """
                [00:00.60]Crimson dusk is melting into pastel rose
                [00:06.00]Velvet clouds drift slowly where the city slows
                [00:11.40]Every distant headlight turns into a ring
                [00:16.80]Quiet golden memories start to softly sing
                [00:22.20]Stay a little longer in the twilight glow
                [00:27.60]Watching all the evening shadows ebb and flow
                [00:32.20]Pink horizons settle in the hush below
            """.trimIndent()
        ),
        SampleSpec(
            id = "sample:emerald_mist",
            fileStem = "emerald_mist",
            title = "Emerald Mist",
            artist = "Kuro Pine",
            album = "Forest Pulse",
            genre = "Electronic",
            trackNumber = 6,
            durationSeconds = 36,
            notesPerSec = 3.5,
            chords = listOf(
                listOf(207.65, 246.94, 311.13, 415.30),
                listOf(185.00, 220.00, 277.18, 369.99),
                listOf(164.81, 207.65, 246.94, 329.63),
                listOf(185.00, 233.08, 277.18, 369.99)
            ),
            topColor = 0xFF071F18.toInt(),
            midColor = 0xFF147A5A.toInt(),
            bottomColor = 0xFF7CF0BA.toInt(),
            glowColor = 0xFFB8FFDF.toInt(),
            motif = CoverMotif.AURORA,
            hasPercussion = true,
            syncedLyrics = """
                [00:00.50]Emerald ribbons drifting through the northern pines
                [00:05.80]Cool mist weaves between the glowing forest lines
                [00:11.20]Heartbeats sync together in a steady pulse
                [00:16.60]Open up the night sky, let the colors rush
                [00:22.00]Mint and jade horizons shimmer overhead
                [00:27.40]Follow every wavelength where the stars have led
                [00:32.00]Silence hums in green across the mossy bed
            """.trimIndent()
        ),
        SampleSpec(
            id = "sample:velvet_subway",
            fileStem = "velvet_subway",
            title = "Velvet Subway",
            artist = "Miles Harbor",
            album = "Blue Hour",
            genre = "Jazz Hop",
            trackNumber = 7,
            durationSeconds = 36,
            notesPerSec = 2.8,
            chords = listOf(
                listOf(196.00, 246.94, 293.66, 369.99),
                listOf(174.61, 220.00, 261.63, 329.63),
                listOf(164.81, 196.00, 246.94, 293.66),
                listOf(146.83, 174.61, 220.00, 261.63)
            ),
            topColor = 0xFF10172A.toInt(),
            midColor = 0xFF33419E.toInt(),
            bottomColor = 0xFF818CF8.toInt(),
            glowColor = 0xFFFDE68A.toInt(),
            motif = CoverMotif.VINYL,
            hasPercussion = true,
            syncedLyrics = """
                [00:00.60]Tile walls blur beneath the warm commuter lamp
                [00:06.00]Brushed snares echo down the quiet platform ramp
                [00:11.40]Headphones seal the chatter of the passing train
                [00:16.80]Walking basslines wander through the silver rain
                [00:22.20]Streetlamps paint the carriage windows amber gold
                [00:27.60]Blue hour holds the city like a chord untold
                [00:32.20]Last stop glowing softly in the midnight cold
            """.trimIndent()
        ),
        SampleSpec(
            id = "sample:glass_rain",
            fileStem = "glass_rain",
            title = "Glass Rain",
            artist = "Lina Grey",
            album = "Cloudline",
            genre = "Dream Pop",
            trackNumber = 8,
            durationSeconds = 36,
            notesPerSec = 3.2,
            chords = listOf(
                listOf(246.94, 311.13, 369.99, 466.16),
                listOf(220.00, 277.18, 329.63, 415.30),
                listOf(185.00, 233.08, 277.18, 369.99),
                listOf(196.00, 246.94, 293.66, 392.00)
            ),
            topColor = 0xFF1E1B3A.toInt(),
            midColor = 0xFF6D5BD0.toInt(),
            bottomColor = 0xFFC4B5FD.toInt(),
            glowColor = 0xFFF9A8D4.toInt(),
            motif = CoverMotif.PRISM,
            hasPercussion = false,
            syncedLyrics = """
                [00:00.80]Raindrops trace a melody across the glass
                [00:06.20]Lavender reflections ripple as they pass
                [00:11.60]Every soft refrain floats upward like a cloud
                [00:17.00]Whispered harmonies replace the daytime crowd
                [00:22.40]Pastel halos blossom on the misty street
                [00:27.80]Dreams arrive on tiptoe to a quiet beat
                [00:32.20]Floating through the twilight shimmer, warm and sweet
            """.trimIndent()
        ),
        SampleSpec(
            id = "sample:harbor_lights",
            fileStem = "harbor_lights",
            title = "Harbor Lights",
            artist = "Northline",
            album = "Signal Path",
            genre = "Future Garage",
            trackNumber = 9,
            durationSeconds = 36,
            notesPerSec = 4.2,
            chords = listOf(
                listOf(185.00, 220.00, 277.18, 329.63),
                listOf(146.83, 185.00, 220.00, 277.18),
                listOf(164.81, 196.00, 246.94, 329.63),
                listOf(123.47, 164.81, 196.00, 246.94)
            ),
            topColor = 0xFF061626.toInt(),
            midColor = 0xFF0284C7.toInt(),
            bottomColor = 0xFF38BDF8.toInt(),
            glowColor = 0xFF67E8F9.toInt(),
            motif = CoverMotif.WAVES,
            hasPercussion = true,
            syncedLyrics = """
                [00:00.50]Harbor lights reflect across the wet stone pier
                [00:05.80]Distant foghorns answer through the atmosphere
                [00:11.20]Shuffling rhythms echo underneath the bay
                [00:16.60]Sub bass pulls the quiet night a breath away
                [00:22.00]Beacons sweep the horizon line in icy blue
                [00:27.40]Every open signal leads me back to you
                [00:32.00]Steady on the current till the sky breaks through
            """.trimIndent()
        ),
        SampleSpec(
            id = "sample:warm_solitude",
            fileStem = "warm_solitude",
            title = "Warm Solitude",
            artist = "Juniper Room",
            album = "Wood & Wire",
            genre = "Acoustic Synth",
            trackNumber = 10,
            durationSeconds = 36,
            notesPerSec = 2.2,
            chords = listOf(
                listOf(220.00, 277.18, 329.63, 415.30),
                listOf(196.00, 246.94, 293.66, 369.99),
                listOf(164.81, 207.65, 246.94, 329.63),
                listOf(174.61, 220.00, 261.63, 329.63)
            ),
            topColor = 0xFF2B1C10.toInt(),
            midColor = 0xFFB45309.toInt(),
            bottomColor = 0xFFFCD34D.toInt(),
            glowColor = 0xFFFEF3C7.toInt(),
            motif = CoverMotif.SUN,
            hasPercussion = false,
            syncedLyrics = """
                [00:00.80]Sunlight warms the timber on the quiet shelf
                [00:06.20]Gentle plucked arpeggios play to themselves
                [00:11.60]Dust motes turn like embers in the window beam
                [00:17.00]Time slows down to match a soft acoustic dream
                [00:22.40]Breathe in golden stillness, leave the noise outside
                [00:27.80]Simple chords can carry every shifting tide
                [00:32.20]Resting in the glow where peaceful thoughts reside
            """.trimIndent()
        ),
        SampleSpec(
            id = "sample:chrome_mall",
            fileStem = "chrome_mall",
            title = "Chrome Mall",
            artist = "Laser Peach",
            album = "Plaza 1998",
            genre = "Vaporwave",
            trackNumber = 11,
            durationSeconds = 36,
            notesPerSec = 2.6,
            chords = listOf(
                listOf(207.65, 261.63, 311.13, 392.00),
                listOf(174.61, 220.00, 261.63, 349.23),
                listOf(196.00, 233.08, 293.66, 392.00),
                listOf(155.56, 196.00, 233.08, 311.13)
            ),
            topColor = 0xFF2E0B3A.toInt(),
            midColor = 0xFFD946EF.toInt(),
            bottomColor = 0xFF22D3EE.toInt(),
            glowColor = 0xFFFDA4AF.toInt(),
            motif = CoverMotif.RINGS,
            hasPercussion = true,
            syncedLyrics = """
                [00:00.60]Marble fountains shimmer underneath the dome
                [00:06.00]Pastel neon signage framed in polished chrome
                [00:11.40]Echoes from the atrium in slow cassette
                [00:16.80]Faded palm reflections in a pink sunset
                [00:22.20]Escalators gliding up to nowhere real
                [00:27.60]Plastic ferns and chorus chords you almost feel
                [00:32.20]Rewind the golden memory on a spinning reel
            """.trimIndent()
        ),
        SampleSpec(
            id = "sample:night_terrace",
            fileStem = "night_terrace",
            title = "Night Terrace",
            artist = "Borealis Duo",
            album = "Rooftop",
            genre = "Deep House",
            trackNumber = 12,
            durationSeconds = 36,
            notesPerSec = 3.8,
            chords = listOf(
                listOf(174.61, 207.65, 261.63, 311.13),
                listOf(155.56, 196.00, 233.08, 293.66),
                listOf(138.59, 174.61, 207.65, 261.63),
                listOf(155.56, 196.00, 233.08, 311.13)
            ),
            topColor = 0xFF0A1E1E.toInt(),
            midColor = 0xFF0D9488.toInt(),
            bottomColor = 0xFF5EEAD4.toInt(),
            glowColor = 0xFFA7F3D0.toInt(),
            motif = CoverMotif.AURORA,
            hasPercussion = true,
            syncedLyrics = """
                [00:00.50]City lights spread wide beneath the terrace rail
                [00:05.80]Warm bass pulses softly as the breezes sail
                [00:11.20]Lanterns swing in rhythm above the rooftop floor
                [00:16.60]Every chord unfolds a little brighter than before
                [00:22.00]Teal skies meet the skyline where the clouds drift low
                [00:27.40]Move with easy motion in the afterglow
                [00:32.00]Hold the night together till the dawn says go
            """.trimIndent()
        )
    )

    suspend fun installSampleTrack(context: Context, db: PulseDb): TrackEntity =
        installSampleTracks(context, db).first()

    /**
     * Automatically seeds the 12-song sample library once on first launch when the
     * user's library is completely empty. Respects user deletion via SharedPreferences
     * so tapping "Remove Sample Music" won't re-add them on the next launch.
     */
    suspend fun autoSeedIfEmpty(context: Context, db: PulseDb): List<TrackEntity> = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_AUTO_SEEDED, false)) return@withContext emptyList()
        val count = runCatching { db.tracks().availableCountOnce() }.getOrDefault(0)
        if (count > 0) {
            prefs.edit().putBoolean(KEY_AUTO_SEEDED, true).apply()
            return@withContext emptyList()
        }
        installSampleTracks(context, db)
    }

    /**
     * Synthesizes a 12-track offline sample library of melodic 44.1kHz stereo PCM WAV
     * files (36s each so they pass the default 30s duration filter) with distinct vibrant
     * album covers saved straight to `custom_art` and synced LRC lyrics in Room.
     */
    suspend fun installSampleTracks(context: Context, db: PulseDb): List<TrackEntity> = withContext(Dispatchers.IO) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putBoolean(KEY_AUTO_SEEDED, true).apply()
        val sampleDir = File(context.filesDir, "sample_tracks").apply { if (!exists()) mkdirs() }
        val customArtDir = File(context.filesDir, "custom_art").apply { if (!exists()) mkdirs() }
        val now = System.currentTimeMillis()
        val installed = ArrayList<TrackEntity>(SAMPLE_SPECS.size)

        SAMPLE_SPECS.forEachIndexed { idx, spec ->
            val wavFile = File(sampleDir, "${spec.fileStem}.wav")
            val tmpFile = File(sampleDir, "${spec.fileStem}.wav.tmp")
            val expectedBytes = spec.durationSeconds * 176_400L + 44L
            if (!wavFile.exists() || wavFile.length() < expectedBytes - 1024L) {
                runCatching {
                    generateMelodicWav(tmpFile, spec)
                    if (tmpFile.exists() && tmpFile.length() > 100_000L) {
                        if (wavFile.exists()) wavFile.delete()
                        tmpFile.renameTo(wavFile)
                    }
                }
            }

            if (spec.syncedLyrics.isNotBlank()) {
                runCatching {
                    File(sampleDir, "${spec.fileStem}.lrc").writeText(spec.syncedLyrics)
                }
            }

            val uriString = Uri.fromFile(wavFile).toString()
            val safeKey = uriString.replace(SAFE_KEY_REGEX, "_")
            val customCoverFile = File(customArtDir, "$safeKey.jpg")
            if (!customCoverFile.exists() || customCoverFile.length() < 1000L) {
                runCatching { generateSampleCover(customCoverFile, spec) }
            }

            val track = TrackEntity(
                id = spec.id,
                uri = uriString,
                displayName = "${spec.fileStem}.wav",
                title = spec.title,
                artist = spec.artist,
                album = spec.album,
                albumArtist = spec.artist,
                genre = spec.genre,
                durationMs = spec.durationSeconds * 1000L,
                sizeBytes = if (wavFile.exists()) wavFile.length() else expectedBytes,
                mimeType = "audio/x-wav",
                folderPath = sampleDir.absolutePath,
                dataPath = wavFile.absolutePath,
                dateAddedMs = now - (SAMPLE_SPECS.size - idx) * 1000L,
                dateModifiedMs = now,
                trackNumber = spec.trackNumber,
                year = 2026,
                normTitle = norm(spec.title),
                normArtist = norm(spec.artist),
                normAlbum = norm(spec.album),
                available = true
            )
            installed.add(track)
        }

        db.tracks().upsertAll(installed)

        // Store bundled synced lyrics directly in Room so Lyrics View & Driving Mode work immediately
        SAMPLE_SPECS.forEach { spec ->
            if (spec.syncedLyrics.isNotBlank()) {
                runCatching {
                    db.lyrics().put(
                        LyricsEntity(
                            trackId = spec.id,
                            text = spec.syncedLyrics,
                            synced = true,
                            importedAtMs = now,
                            source = "EMBEDDED",
                            format = "LRC"
                        )
                    )
                }
            }
        }

        // Create three curated starter playlists idempotently
        ensureStarterPlaylist(
            db = db,
            name = PLAYLIST_NIGHT_DRIVE,
            trackIds = listOf(
                "sample:pulse_horizon",
                "sample:midnight_coast",
                "sample:harbor_lights",
                "sample:chrome_mall",
                "sample:night_terrace",
                "sample:emerald_mist"
            ),
            now = now
        )
        ensureStarterPlaylist(
            db = db,
            name = PLAYLIST_FOCUS_AMBIENT,
            trackIds = listOf(
                "sample:frosted_glass",
                "sample:amber_vinyl",
                "sample:warm_solitude",
                "sample:glass_rain"
            ),
            now = now + 10L
        )
        ensureStarterPlaylist(
            db = db,
            name = PLAYLIST_LATE_NIGHT,
            trackIds = listOf(
                "sample:velvet_subway",
                "sample:rose_dusk",
                "sample:midnight_coast",
                "sample:amber_vinyl",
                "sample:glass_rain"
            ),
            now = now + 20L
        )

        installed.forEach { t ->
            ArtworkLoader.invalidateArtwork(context, trackId = t.id, trackUri = t.uri)
        }
        installed
    }

    /**
     * Removes all installed sample tracks, their synced lyrics, starter playlists,
     * generated audio files, and cached custom covers.
     */
    suspend fun removeSampleTracks(context: Context, db: PulseDb): Int = withContext(Dispatchers.IO) {
        val sampleIds = SAMPLE_SPECS.map { it.id }
        val sampleDir = File(context.filesDir, "sample_tracks")
        val customArtDir = File(context.filesDir, "custom_art")

        sampleIds.forEach { id ->
            runCatching { db.lyrics().remove(id) }
        }
        runCatching { db.recycleBin().removeByIds(sampleIds) }
        runCatching { db.favorites().removeByIds(sampleIds) }
        runCatching { db.playlists().removeTracksByIds(sampleIds) }
        val deletedCount = runCatching { db.tracks().deleteByIds(sampleIds) }.getOrDefault(0)

        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putBoolean(KEY_AUTO_SEEDED, true).apply()
        listOf(PLAYLIST_NIGHT_DRIVE, PLAYLIST_FOCUS_AMBIENT, PLAYLIST_LATE_NIGHT).forEach { playlistName ->
            runCatching {
                db.playlists().byName(playlistName)?.let { p ->
                    db.playlists().clearTracks(p.id)
                    db.playlists().deletePlaylist(p.id)
                }
            }
        }

        SAMPLE_SPECS.forEach { spec ->
            val wavFile = File(sampleDir, "${spec.fileStem}.wav")
            val lrcFile = File(sampleDir, "${spec.fileStem}.lrc")
            val uriString = Uri.fromFile(wavFile).toString()
            val safeKey = uriString.replace(SAFE_KEY_REGEX, "_")
            val coverFile = File(customArtDir, "$safeKey.jpg")
            runCatching { if (wavFile.exists()) wavFile.delete() }
            runCatching { if (lrcFile.exists()) lrcFile.delete() }
            runCatching { if (coverFile.exists()) coverFile.delete() }
            ArtworkLoader.invalidateArtwork(context, trackId = spec.id, trackUri = uriString)
        }

        deletedCount
    }

    private suspend fun ensureStarterPlaylist(
        db: PulseDb,
        name: String,
        trackIds: List<String>,
        now: Long
    ) {
        runCatching {
            val existing = db.playlists().byName(name)
            val playlistId = existing?.id ?: db.playlists().create(PlaylistEntity(name = name, createdAtMs = now))
            val existingIds = db.playlists().trackIds(playlistId).toSet()
            var pos = db.playlists().nextPos(playlistId)
            trackIds.forEach { trackId ->
                if (trackId !in existingIds) {
                    db.playlists().addTrack(
                        PlaylistTrackEntity(
                            playlistId = playlistId,
                            trackId = trackId,
                            position = pos++,
                            addedAtMs = now
                        )
                    )
                }
            }
        }
    }

    private fun generateMelodicWav(outputFile: File, spec: SampleSpec) {
        val sampleRate = 44100
        val numChannels = 2
        val bitsPerSample = 16
        val totalFrames = sampleRate * spec.durationSeconds
        val dataSizeBytes = totalFrames * numChannels * (bitsPerSample / 8)

        FileOutputStream(outputFile).use { fos ->
            BufferedOutputStream(fos).use { bos ->
                val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
                header.put("RIFF".toByteArray(Charsets.US_ASCII))
                header.putInt(36 + dataSizeBytes)
                header.put("WAVE".toByteArray(Charsets.US_ASCII))
                header.put("fmt ".toByteArray(Charsets.US_ASCII))
                header.putInt(16)
                header.putShort(1.toShort())
                header.putShort(numChannels.toShort())
                header.putInt(sampleRate)
                header.putInt(sampleRate * numChannels * (bitsPerSample / 8))
                header.putShort((numChannels * (bitsPerSample / 8)).toShort())
                header.putShort(bitsPerSample.toShort())
                header.put("data".toByteArray(Charsets.US_ASCII))
                header.putInt(dataSizeBytes)
                bos.write(header.array())

                val chords = spec.chords
                val chordDurationFrames = (totalFrames / chords.size).coerceAtLeast(sampleRate)
                val notesPerSec = spec.notesPerSec
                val buffer = ByteArray(4096)
                var bufferIndex = 0

                for (frame in 0 until totalFrames) {
                    val t = frame.toDouble() / sampleRate
                    val progress = frame.toDouble() / totalFrames
                    // Cycle chords twice across the 28-second arrangement for intro + lifted second section
                    val section = if (progress >= 0.5) 1 else 0
                    val chordIndex = ((frame / (chordDurationFrames / 2).coerceAtLeast(sampleRate)) % chords.size)
                    val currentChord = chords[chordIndex]
                    val arpPos = t * notesPerSec
                    val arpIndex = (arpPos.toInt() % currentChord.size)
                    val arpFreq = currentChord[arpIndex] * if (section == 1 && arpIndex == currentChord.lastIndex) 2.0 else 1.0
                    val rootFreq = currentChord[0] / 2.0

                    val arpEnv = exp(-3.6 * (arpPos % 1.0))
                    val arpWave = (sin(2.0 * PI * arpFreq * t) + 0.42 * sin(4.0 * PI * arpFreq * t)) * arpEnv * (if (section == 1) 0.36 else 0.28)
                    val bassPulse = if (spec.hasPercussion) 0.72 + 0.28 * exp(-6.0 * (t * 2.0 % 1.0)) else 1.0
                    val bassWave = (sin(2.0 * PI * rootFreq * t) + 0.28 * sin(4.0 * PI * rootFreq * t)) * 0.26 * bassPulse

                    // Lush detuned stereo pad chorus
                    var padLeft = 0.0
                    var padRight = 0.0
                    for (f in currentChord) {
                        padLeft += (sin(2.0 * PI * (f * 0.9985) * t) + 0.5 * sin(2.0 * PI * f * t)) * 0.036
                        padRight += (sin(2.0 * PI * (f * 1.0015) * t) + 0.5 * sin(2.0 * PI * f * t)) * 0.036
                    }

                    // Gentle kick thump on quarter beats for rhythmic genres
                    val beatPhase = (t * 1.85) % 1.0
                    val kick = if (spec.hasPercussion) {
                        val kickFreq = 52.0 + 75.0 * exp(-28.0 * beatPhase)
                        sin(2.0 * PI * kickFreq * beatPhase) * exp(-10.5 * beatPhase) * (if (section == 1) 0.22 else 0.14)
                    } else 0.0

                    // Soft airy top shimmer melody in section 2
                    val lead = if (section == 1) {
                        val leadFreq = currentChord[(arpIndex + 1) % currentChord.size] * 2.0
                        sin(2.0 * PI * leadFreq * t) * exp(-2.4 * ((t * 1.0) % 1.0)) * 0.075
                    } else 0.0

                    val fadeIn = (frame.toDouble() / (sampleRate * 0.85)).coerceIn(0.0, 1.0)
                    val fadeOut = ((totalFrames - frame).toDouble() / (sampleRate * 2.1)).coerceIn(0.0, 1.0)
                    val masterVol = fadeIn * fadeOut

                    val shimmer = 0.045 * sin(2.0 * PI * (arpFreq * 1.5) * t) * arpEnv
                    val leftMixed = ((arpWave + bassWave + padLeft + kick + lead + shimmer) * masterVol * 0.70).coerceIn(-1.0, 1.0)
                    val rightMixed = ((arpWave * 0.92 + bassWave + padRight + kick + lead * 0.88 - shimmer) * masterVol * 0.70).coerceIn(-1.0, 1.0)

                    val leftShort = (leftMixed * 32767.0).toInt().toShort()
                    val rightShort = (rightMixed * 32767.0).toInt().toShort()

                    buffer[bufferIndex++] = (leftShort.toInt() and 0xFF).toByte()
                    buffer[bufferIndex++] = ((leftShort.toInt() shr 8) and 0xFF).toByte()
                    buffer[bufferIndex++] = (rightShort.toInt() and 0xFF).toByte()
                    buffer[bufferIndex++] = ((rightShort.toInt() shr 8) and 0xFF).toByte()

                    if (bufferIndex >= buffer.size) {
                        bos.write(buffer, 0, bufferIndex)
                        bufferIndex = 0
                    }
                }
                if (bufferIndex > 0) {
                    bos.write(buffer, 0, bufferIndex)
                }
                bos.flush()
            }
        }
    }

    private fun generateSampleCover(outputFile: File, spec: SampleSpec) {
        val size = 512
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        paint.shader = LinearGradient(
            0f, 0f, size.toFloat(), size.toFloat(),
            intArrayOf(spec.topColor, spec.midColor, spec.bottomColor),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)

        // Soft glowing core orb for rich Palette extraction and blur depth
        paint.shader = RadialGradient(
            size * 0.56f, size * 0.36f, size * 0.52f,
            intArrayOf(spec.glowColor, 0x00000000),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
        paint.shader = null

        val cx = size / 2f
        val cy = size * 0.48f
        when (spec.motif) {
            CoverMotif.SUN -> {
                paint.color = spec.glowColor
                canvas.drawCircle(cx, size * 0.45f, 112f, paint)
                paint.color = spec.topColor
                paint.strokeWidth = 7f
                for (i in 0..6) {
                    val y = size * 0.40f + i * 16f
                    canvas.drawLine(size * 0.2f, y, size * 0.8f, y, paint)
                }
            }
            CoverMotif.PRISM -> {
                paint.style = Paint.Style.FILL
                paint.color = 0x55FFFFFF
                canvas.drawRoundRect(116f, 116f, 396f, 396f, 56f, 56f, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 4f
                paint.color = 0xBBFFFFFF.toInt()
                canvas.drawRoundRect(116f, 116f, 396f, 396f, 56f, 56f, paint)
                paint.style = Paint.Style.FILL
                paint.color = spec.glowColor
                canvas.drawCircle(cx + 30f, cy - 28f, 64f, paint)
            }
            CoverMotif.WAVES -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 10f
                for (i in 0..5) {
                    paint.color = ((180 - i * 24).coerceAtLeast(30) shl 24) or (spec.glowColor and 0x00FFFFFF)
                    val y = size * 0.56f + i * 32f
                    canvas.drawLine(0f, y, size.toFloat(), y - 28f, paint)
                }
                paint.style = Paint.Style.FILL
                paint.color = 0xCCFFFFFF.toInt()
                canvas.drawCircle(size * 0.72f, size * 0.28f, 44f, paint)
            }
            CoverMotif.VINYL -> {
                paint.color = 0xCC140E0B.toInt()
                canvas.drawCircle(cx, cy, 168f, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2f
                paint.color = 0x44FFE0A3
                for (r in 76..156 step 16) {
                    canvas.drawCircle(cx, cy, r.toFloat(), paint)
                }
                paint.style = Paint.Style.FILL
                paint.color = spec.bottomColor
                canvas.drawCircle(cx, cy, 56f, paint)
                paint.color = 0xFF1A0F0A.toInt()
                canvas.drawCircle(cx, cy, 14f, paint)
            }
            CoverMotif.RINGS -> {
                paint.style = Paint.Style.STROKE
                for (i in 1..4) {
                    paint.strokeWidth = (18 - i * 3).toFloat()
                    paint.color = ((190 - i * 32) shl 24) or (spec.glowColor and 0x00FFFFFF)
                    canvas.drawCircle(cx, cy, (48 + i * 42).toFloat(), paint)
                }
            }
            CoverMotif.AURORA -> {
                paint.style = Paint.Style.FILL
                paint.color = 0x557CF0BA
                canvas.drawOval(60f, 120f, 460f, 290f, paint)
                paint.color = 0x44B8FFDF
                canvas.drawOval(20f, 210f, 420f, 380f, paint)
            }
        }

        FileOutputStream(outputFile).use { out ->
            bmp.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }
        bmp.recycle()
    }
}
