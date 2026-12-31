package com.pulse.player.data.settings

data class LookPresetSnapshot(
    val cornerRadiusDp: Int = 16,
    val cardSurfaceStyle: CardSurfaceStyle = CardSurfaceStyle.ELEVATED,
    val trackRowDensity: TrackRowDensity = TrackRowDensity.BALANCED,
    val showRowAlbum: Boolean = true,
    val showRowDuration: Boolean = true,
    val showRowCodecBadge: Boolean = true,
    val showRowArtwork: Boolean = true,
    val showRowFavorite: Boolean = true,
    val npArtworkShape: NpArtworkShape = NpArtworkShape.ROUNDED,
    val npPlayButtonShape: NpPlayButtonShape = NpPlayButtonShape.CIRCLE,
    val npBackgroundStyle: NpBackgroundStyle = NpBackgroundStyle.BLURRED_ART,
    val animationSpeed: AnimationSpeedPreset = AnimationSpeedPreset.NORMAL,
    val navTransitionStyle: NavTransitionStyle = NavTransitionStyle.FADE,
    val shakeSensitivity: ShakeSensitivity = ShakeSensitivity.OFF,
    val heroGreetingName: String = "",
    val homeTabs: List<String> = emptyList(),
    val defaultStartTab: String = "home",
    val forYouOrder: List<String> = emptyList(),
    val hiddenForYouSections: List<String> = emptyList(),
    // Extended v2 fields (optional for v1 backward compatibility)
    val themeMode: ThemeMode? = null,
    val skinId: String? = null,
    val colorSource: ColorSource? = null,
    val seedColor: Int? = null,
    val secondarySeedColor: Int? = null,
    val colorVibrancy: Float? = null,
    val surfaceTintStrength: Float? = null,
    val highContrastText: Boolean? = null,
    val screenAccentOverrides: Map<String, Int>? = null,
    val wallpaperBlur: Float? = null,
    val wallpaperDim: Float? = null,
    val scheduleEnabled: Boolean? = null,
    val dayStartHour: Int? = null,
    val nightStartHour: Int? = null,
    val dayMode: ThemeMode? = null,
    val nightMode: ThemeMode? = null,
    val bottomBarStyle: BottomBarStyle? = null,
    val bottomNavLabelMode: BottomNavLabelMode? = null,
    val swipeTabsEnabled: Boolean? = null,
    val topBarStyle: TopBarStyle? = null,
    val headerShortcutOrder: List<String>? = null,
    val hiddenHeaderShortcuts: Set<String>? = null,
    val songsShowAlphaScroller: Boolean? = null,
    val albumsLayoutStyle: AlbumsLayoutStyle? = null,
    val albumsShowMetadata: Boolean? = null,
    val albumGridColumns: Int? = null,
    val artistsLayoutStyle: ArtistsLayoutStyle? = null,
    val artistsGridColumns: Int? = null,
    val playlistsLayoutStyle: PlaylistsLayoutStyle? = null,
    val playlistsShowMeta: Boolean? = null,
    val foldersShowTrackCount: Boolean? = null,
    val artworkRadiusMode: ArtworkRadiusMode? = null,
    val fontStyle: FontStylePreset? = null,
    val fontScale: Float? = null,
    val letterSpacing: LetterSpacingPreset? = null,
    val uppercaseSectionLabels: Boolean? = null,
    val iconStyle: IconStylePreset? = null,
    val spacingScale: SpacingScalePreset? = null,
    val keepScreenOnNowPlaying: Boolean? = null,
    val lyricsBeatGlow: Boolean? = null,
    val seekStyle: SeekStylePreset? = null
)

/**
 * Pure-Kotlin encoder/decoder for shareable visual Look Codes.
 * Exports PULSE-LOOK-2:<base64url-json>; decodes both PULSE-LOOK-2: and legacy PULSE-LOOK-1:.
 */
object LookPresetCodec {
    const val PREFIX_V1 = "PULSE-LOOK-1:"
    const val PREFIX = "PULSE-LOOK-2:"
    private const val MAX_CODE_LENGTH = 8192

    private val B64_ALPHABET =
        "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_".toCharArray()

    fun encode(snapshot: LookPresetSnapshot): String {
        val json = buildJsonString(snapshot)
        val encoded = encodeBase64Url(json.toByteArray(Charsets.UTF_8))
        return PREFIX + encoded
    }

    fun decode(raw: String): Result<LookPresetSnapshot> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("Look code is empty."))
        }
        if (trimmed.length > MAX_CODE_LENGTH) {
            return Result.failure(IllegalArgumentException("Look code is too long."))
        }
        val payload = when {
            trimmed.startsWith(PREFIX) -> trimmed.removePrefix(PREFIX)
            trimmed.startsWith(PREFIX_V1) -> trimmed.removePrefix(PREFIX_V1)
            else -> return Result.failure(IllegalArgumentException("Code must start with $PREFIX or $PREFIX_V1"))
        }
        if (payload.isBlank()) {
            return Result.failure(IllegalArgumentException("Look code payload is missing."))
        }
        val decodedBytes = decodeBase64Url(payload)
            ?: return Result.failure(IllegalArgumentException("Look code contains invalid characters."))

        return runCatching {
            val text = String(decodedBytes, Charsets.UTF_8)
            val obj = parseMinimalJsonObject(text)
            LookPresetSnapshot(
                cornerRadiusDp = PersonalizationSanitizer.clampCornerRadius(
                    (obj["cr"] as? Number)?.toInt() ?: 16
                ),
                cardSurfaceStyle = CardSurfaceStyle.fromId(obj["cs"] as? String),
                trackRowDensity = TrackRowDensity.fromId(obj["rd"] as? String),
                showRowAlbum = (obj["ra"] as? Boolean) ?: true,
                showRowDuration = (obj["rt"] as? Boolean) ?: true,
                showRowCodecBadge = (obj["rc"] as? Boolean) ?: true,
                showRowArtwork = (obj["rw"] as? Boolean) ?: true,
                showRowFavorite = (obj["rf"] as? Boolean) ?: true,
                npArtworkShape = NpArtworkShape.fromId(obj["na"] as? String),
                npPlayButtonShape = NpPlayButtonShape.fromId(obj["np"] as? String),
                npBackgroundStyle = NpBackgroundStyle.fromId(obj["nb"] as? String),
                animationSpeed = AnimationSpeedPreset.fromId(obj["an"] as? String),
                navTransitionStyle = NavTransitionStyle.fromId(obj["nt"] as? String),
                shakeSensitivity = ShakeSensitivity.fromId(obj["sh"] as? String),
                heroGreetingName = PersonalizationSanitizer.sanitizeGreetingName(
                    (obj["gn"] as? String).orEmpty()
                ),
                homeTabs = parseStringList(obj["ht"]),
                defaultStartTab = ((obj["st"] as? String) ?: "home").trim().lowercase(),
                forYouOrder = parseStringList(obj["fo"]),
                hiddenForYouSections = parseStringList(obj["fh"]),
                themeMode = (obj["tm"] as? String)?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() },
                skinId = (obj["sk"] as? String)?.takeIf { it.isNotBlank() },
                colorSource = (obj["co"] as? String)?.let { runCatching { ColorSource.valueOf(it) }.getOrNull() },
                seedColor = (obj["sc"] as? Number)?.toInt(),
                secondarySeedColor = (obj["ss"] as? Number)?.toInt(),
                colorVibrancy = (obj["vb"] as? Number)?.toFloat()?.coerceIn(0.5f, 1.5f),
                surfaceTintStrength = (obj["ti"] as? Number)?.toFloat()?.coerceIn(0f, 1f),
                highContrastText = obj["hc"] as? Boolean,
                screenAccentOverrides = (obj["so"] as? String)?.let { ScreenOverrideCodec.decode(it) },
                wallpaperBlur = (obj["wb"] as? Number)?.toFloat()?.coerceIn(0f, 1f),
                wallpaperDim = (obj["wd"] as? Number)?.toFloat()?.coerceIn(0.10f, 0.85f),
                scheduleEnabled = obj["se"] as? Boolean,
                dayStartHour = (obj["dh"] as? Number)?.toInt()?.coerceIn(0, 23),
                nightStartHour = (obj["nh"] as? Number)?.toInt()?.coerceIn(0, 23),
                dayMode = (obj["dm"] as? String)?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() },
                nightMode = (obj["nm"] as? String)?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() },
                bottomBarStyle = (obj["bb"] as? String)?.let { BottomBarStyle.fromId(it) },
                bottomNavLabelMode = (obj["bl"] as? String)?.let { BottomNavLabelMode.fromId(it) },
                swipeTabsEnabled = obj["sw"] as? Boolean,
                topBarStyle = (obj["tb"] as? String)?.let { TopBarStyle.fromId(it) },
                headerShortcutOrder = if (obj.containsKey("ho")) parseStringList(obj["ho"]) else null,
                hiddenHeaderShortcuts = if (obj.containsKey("hh")) parseStringList(obj["hh"]).toSet() else null,
                songsShowAlphaScroller = obj["sa"] as? Boolean,
                albumsLayoutStyle = (obj["al"] as? String)?.let { AlbumsLayoutStyle.fromId(it) },
                albumsShowMetadata = obj["am"] as? Boolean,
                albumGridColumns = (obj["ac"] as? Number)?.toInt()?.coerceIn(2, 4),
                artistsLayoutStyle = (obj["rl"] as? String)?.let { ArtistsLayoutStyle.fromId(it) },
                artistsGridColumns = (obj["ag"] as? Number)?.toInt()?.coerceIn(2, 4),
                playlistsLayoutStyle = (obj["pl"] as? String)?.let { PlaylistsLayoutStyle.fromId(it) },
                playlistsShowMeta = obj["pm"] as? Boolean,
                foldersShowTrackCount = obj["fc"] as? Boolean,
                artworkRadiusMode = (obj["ar"] as? String)?.let { ArtworkRadiusMode.fromId(it) },
                fontStyle = (obj["fs"] as? String)?.let { id -> FontStylePreset.entries.firstOrNull { it.id == id } },
                fontScale = (obj["fx"] as? Number)?.toFloat()?.coerceIn(0.85f, 1.30f),
                letterSpacing = (obj["ls"] as? String)?.let { LetterSpacingPreset.fromId(it) },
                uppercaseSectionLabels = obj["up"] as? Boolean,
                iconStyle = (obj["ic"] as? String)?.let { IconStylePreset.fromId(it) },
                spacingScale = (obj["sp"] as? String)?.let { SpacingScalePreset.fromId(it) },
                keepScreenOnNowPlaying = obj["ks"] as? Boolean,
                lyricsBeatGlow = obj["lg"] as? Boolean,
                seekStyle = (obj["sks"] as? String)?.let { id -> SeekStylePreset.entries.firstOrNull { it.id == id } }
            )
        }
    }

    fun summarizeDiff(current: LookPresetSnapshot, incoming: LookPresetSnapshot): List<String> {
        val changes = mutableListOf<String>()
        if (incoming.themeMode != null && current.themeMode != incoming.themeMode) {
            changes += "Theme mode: ${incoming.themeMode.name.lowercase().replaceFirstChar { it.uppercase() }}"
        }
        if (incoming.skinId != null && current.skinId != incoming.skinId) {
            changes += "Skin palette: ${incoming.skinId}"
        }
        if (incoming.colorSource != null && current.colorSource != incoming.colorSource) {
            changes += "Color source: ${incoming.colorSource.name.replace('_', ' ').lowercase()}"
        }
        if (incoming.seedColor != null && current.seedColor != incoming.seedColor) {
            changes += "Primary accent color updated"
        }
        if (incoming.highContrastText != null && current.highContrastText != incoming.highContrastText) {
            changes += "High-contrast text: ${if (incoming.highContrastText) "On" else "Off"}"
        }
        if (incoming.scheduleEnabled != null && current.scheduleEnabled != incoming.scheduleEnabled) {
            changes += "Auto schedule: ${if (incoming.scheduleEnabled) "Enabled" else "Off"}"
        }
        if (current.cornerRadiusDp != incoming.cornerRadiusDp) {
            changes += "Corner roundness: ${current.cornerRadiusDp}dp -> ${incoming.cornerRadiusDp}dp"
        }
        if (current.cardSurfaceStyle != incoming.cardSurfaceStyle) {
            changes += "Card style: ${current.cardSurfaceStyle.label} -> ${incoming.cardSurfaceStyle.label}"
        }
        if (current.trackRowDensity != incoming.trackRowDensity) {
            changes += "Row density: ${current.trackRowDensity.label} -> ${incoming.trackRowDensity.label}"
        }
        val rowBadgeDiff = buildList {
            if (current.showRowAlbum != incoming.showRowAlbum) add("album")
            if (current.showRowDuration != incoming.showRowDuration) add("duration")
            if (current.showRowCodecBadge != incoming.showRowCodecBadge) add("format badge")
            if (current.showRowArtwork != incoming.showRowArtwork) add("artwork")
            if (current.showRowFavorite != incoming.showRowFavorite) add("favorite")
        }
        if (rowBadgeDiff.isNotEmpty()) {
            changes += "Row badges updated: ${rowBadgeDiff.joinToString(", ")}"
        }
        if (incoming.bottomBarStyle != null && current.bottomBarStyle != incoming.bottomBarStyle) {
            changes += "Bottom bar: ${incoming.bottomBarStyle.label}"
        }
        if (incoming.topBarStyle != null && current.topBarStyle != incoming.topBarStyle) {
            changes += "Top bar: ${incoming.topBarStyle.label}"
        }
        if (incoming.albumsLayoutStyle != null && current.albumsLayoutStyle != incoming.albumsLayoutStyle) {
            changes += "Albums layout: ${incoming.albumsLayoutStyle.label}"
        }
        if (incoming.artistsLayoutStyle != null && current.artistsLayoutStyle != incoming.artistsLayoutStyle) {
            changes += "Artists layout: ${incoming.artistsLayoutStyle.label}"
        }
        if (incoming.fontScale != null && current.fontScale != incoming.fontScale) {
            changes += "Font scale: ${(incoming.fontScale * 100).toInt()}%"
        }
        if (incoming.fontStyle != null && current.fontStyle != incoming.fontStyle) {
            changes += "Font style: ${incoming.fontStyle.label}"
        }
        if (current.npArtworkShape != incoming.npArtworkShape) {
            changes += "Artwork shape: ${current.npArtworkShape.label} -> ${incoming.npArtworkShape.label}"
        }
        if (current.npPlayButtonShape != incoming.npPlayButtonShape) {
            changes += "Play button: ${current.npPlayButtonShape.label} -> ${incoming.npPlayButtonShape.label}"
        }
        if (current.npBackgroundStyle != incoming.npBackgroundStyle) {
            changes += "Backdrop: ${current.npBackgroundStyle.label} -> ${incoming.npBackgroundStyle.label}"
        }
        if (current.animationSpeed != incoming.animationSpeed) {
            changes += "Animation speed: ${current.animationSpeed.label} -> ${incoming.animationSpeed.label}"
        }
        if (current.navTransitionStyle != incoming.navTransitionStyle) {
            changes += "Transition: ${current.navTransitionStyle.label} -> ${incoming.navTransitionStyle.label}"
        }
        if (current.shakeSensitivity != incoming.shakeSensitivity) {
            changes += "Shake-to-shuffle: ${current.shakeSensitivity.label} -> ${incoming.shakeSensitivity.label}"
        }
        if (current.heroGreetingName != incoming.heroGreetingName) {
            changes += "Greeting name: ${incoming.heroGreetingName.ifBlank { "default" }}"
        }
        if (incoming.homeTabs.isNotEmpty() && current.homeTabs != incoming.homeTabs) {
            changes += "Bottom tabs layout updated"
        }
        if (incoming.defaultStartTab.isNotBlank() && current.defaultStartTab != incoming.defaultStartTab) {
            changes += "Start tab: ${incoming.defaultStartTab.replaceFirstChar { it.uppercase() }}"
        }
        if (incoming.forYouOrder.isNotEmpty() && current.forYouOrder != incoming.forYouOrder) {
            changes += "For You section order updated"
        }
        if (current.hiddenForYouSections != incoming.hiddenForYouSections) {
            changes += "For You visible sections updated"
        }
        return changes
    }

    private fun buildJsonString(s: LookPresetSnapshot): String {
        val sb = StringBuilder()
        sb.append('{')
        sb.append("\"cr\":").append(PersonalizationSanitizer.clampCornerRadius(s.cornerRadiusDp))
        sb.append(",\"cs\":\"").append(escapeJson(s.cardSurfaceStyle.id)).append('"')
        sb.append(",\"rd\":\"").append(escapeJson(s.trackRowDensity.id)).append('"')
        sb.append(",\"ra\":").append(s.showRowAlbum)
        sb.append(",\"rt\":").append(s.showRowDuration)
        sb.append(",\"rc\":").append(s.showRowCodecBadge)
        sb.append(",\"rw\":").append(s.showRowArtwork)
        sb.append(",\"rf\":").append(s.showRowFavorite)
        sb.append(",\"na\":\"").append(escapeJson(s.npArtworkShape.id)).append('"')
        sb.append(",\"np\":\"").append(escapeJson(s.npPlayButtonShape.id)).append('"')
        sb.append(",\"nb\":\"").append(escapeJson(s.npBackgroundStyle.id)).append('"')
        sb.append(",\"an\":\"").append(escapeJson(s.animationSpeed.id)).append('"')
        sb.append(",\"nt\":\"").append(escapeJson(s.navTransitionStyle.id)).append('"')
        sb.append(",\"sh\":\"").append(escapeJson(s.shakeSensitivity.id)).append('"')
        sb.append(",\"gn\":\"").append(escapeJson(PersonalizationSanitizer.sanitizeGreetingName(s.heroGreetingName))).append('"')
        sb.append(",\"ht\":").append(encodeStringArray(s.homeTabs))
        sb.append(",\"st\":\"").append(escapeJson(s.defaultStartTab.trim().lowercase())).append('"')
        sb.append(",\"fo\":").append(encodeStringArray(s.forYouOrder))
        sb.append(",\"fh\":").append(encodeStringArray(s.hiddenForYouSections))
        s.themeMode?.let { sb.append(",\"tm\":\"").append(it.name).append('"') }
        s.skinId?.let { sb.append(",\"sk\":\"").append(escapeJson(it)).append('"') }
        s.colorSource?.let { sb.append(",\"co\":\"").append(it.name).append('"') }
        s.seedColor?.let { sb.append(",\"sc\":").append(it) }
        s.secondarySeedColor?.let { sb.append(",\"ss\":").append(it) }
        s.colorVibrancy?.let { sb.append(",\"vb\":").append(it) }
        s.surfaceTintStrength?.let { sb.append(",\"ti\":").append(it) }
        s.highContrastText?.let { sb.append(",\"hc\":").append(it) }
        s.screenAccentOverrides?.let { sb.append(",\"so\":\"").append(escapeJson(ScreenOverrideCodec.encode(it))).append('"') }
        s.wallpaperBlur?.let { sb.append(",\"wb\":").append(it) }
        s.wallpaperDim?.let { sb.append(",\"wd\":").append(it) }
        s.scheduleEnabled?.let { sb.append(",\"se\":").append(it) }
        s.dayStartHour?.let { sb.append(",\"dh\":").append(it) }
        s.nightStartHour?.let { sb.append(",\"nh\":").append(it) }
        s.dayMode?.let { sb.append(",\"dm\":\"").append(it.name).append('"') }
        s.nightMode?.let { sb.append(",\"nm\":\"").append(it.name).append('"') }
        s.bottomBarStyle?.let { sb.append(",\"bb\":\"").append(it.id).append('"') }
        s.bottomNavLabelMode?.let { sb.append(",\"bl\":\"").append(it.id).append('"') }
        s.swipeTabsEnabled?.let { sb.append(",\"sw\":").append(it) }
        s.topBarStyle?.let { sb.append(",\"tb\":\"").append(it.id).append('"') }
        s.headerShortcutOrder?.let { sb.append(",\"ho\":").append(encodeStringArray(it)) }
        s.hiddenHeaderShortcuts?.let { sb.append(",\"hh\":").append(encodeStringArray(it.toList())) }
        s.songsShowAlphaScroller?.let { sb.append(",\"sa\":").append(it) }
        s.albumsLayoutStyle?.let { sb.append(",\"al\":\"").append(it.id).append('"') }
        s.albumsShowMetadata?.let { sb.append(",\"am\":").append(it) }
        s.albumGridColumns?.let { sb.append(",\"ac\":").append(it) }
        s.artistsLayoutStyle?.let { sb.append(",\"rl\":\"").append(it.id).append('"') }
        s.artistsGridColumns?.let { sb.append(",\"ag\":").append(it) }
        s.playlistsLayoutStyle?.let { sb.append(",\"pl\":\"").append(it.id).append('"') }
        s.playlistsShowMeta?.let { sb.append(",\"pm\":").append(it) }
        s.foldersShowTrackCount?.let { sb.append(",\"fc\":").append(it) }
        s.artworkRadiusMode?.let { sb.append(",\"ar\":\"").append(it.id).append('"') }
        s.fontStyle?.let { sb.append(",\"fs\":\"").append(it.id).append('"') }
        s.fontScale?.let { sb.append(",\"fx\":").append(it) }
        s.letterSpacing?.let { sb.append(",\"ls\":\"").append(it.id).append('"') }
        s.uppercaseSectionLabels?.let { sb.append(",\"up\":").append(it) }
        s.iconStyle?.let { sb.append(",\"ic\":\"").append(it.id).append('"') }
        s.spacingScale?.let { sb.append(",\"sp\":\"").append(it.id).append('"') }
        s.keepScreenOnNowPlaying?.let { sb.append(",\"ks\":").append(it) }
        s.lyricsBeatGlow?.let { sb.append(",\"lg\":").append(it) }
        s.seekStyle?.let { sb.append(",\"sks\":\"").append(it.id).append('"') }
        sb.append('}')
        return sb.toString()
    }

    private fun escapeJson(value: String): String = buildString {
        value.forEach { ch ->
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\b' -> append("\\b")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(ch)
            }
        }
    }

    private fun encodeStringArray(items: List<String>): String =
        items.joinToString(prefix = "[", postfix = "]", separator = ",") { "\"${escapeJson(it)}\"" }

    private fun parseStringList(value: Any?): List<String> = when (value) {
        is List<*> -> value.mapNotNull { it?.toString()?.trim()?.takeIf(String::isNotEmpty) }
        else -> emptyList()
    }

    private fun parseMinimalJsonObject(input: String): Map<String, Any?> {
        var idx = 0
        fun skipWs() { while (idx < input.length && input[idx].isWhitespace()) idx++ }
        fun parseString(): String {
            require(idx < input.length && input[idx] == '"') { "Expected string" }
            idx++
            val sb = StringBuilder()
            while (idx < input.length) {
                val c = input[idx++]
                if (c == '"') return sb.toString()
                if (c == '\\') {
                    require(idx < input.length) { "Incomplete escape" }
                    when (val esc = input[idx++]) {
                        '"', '\\', '/' -> sb.append(esc)
                        'b' -> sb.append('\b')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            require(idx + 4 <= input.length) { "Bad unicode escape" }
                            sb.append(input.substring(idx, idx + 4).toInt(16).toChar())
                            idx += 4
                        }
                        else -> throw IllegalArgumentException("Unknown escape: $esc")
                    }
                } else sb.append(c)
            }
            throw IllegalArgumentException("Unterminated string")
        }
        fun parseValue(): Any? {
            skipWs()
            require(idx < input.length) { "Unexpected end of JSON" }
            return when (input[idx]) {
                '"' -> parseString()
                '[' -> {
                    idx++
                    val list = mutableListOf<Any?>()
                    skipWs()
                    if (idx < input.length && input[idx] == ']') { idx++; return list }
                    while (true) {
                        list += parseValue()
                        skipWs()
                        when (input.getOrNull(idx)) {
                            ',' -> idx++
                            ']' -> { idx++; return list }
                            else -> throw IllegalArgumentException("Expected ',' or ']'")
                        }
                    }
                }
                't' -> { require(input.startsWith("true", idx)); idx += 4; true }
                'f' -> { require(input.startsWith("false", idx)); idx += 5; false }
                'n' -> { require(input.startsWith("null", idx)); idx += 4; null }
                else -> {
                    val start = idx
                    while (idx < input.length && (input[idx].isDigit() || input[idx] == '-' || input[idx] == '.' || input[idx] == 'E' || input[idx] == 'e' || input[idx] == '+')) {
                        idx++
                    }
                    val numStr = input.substring(start, idx)
                    require(numStr.isNotEmpty()) { "Invalid value" }
                    if ('.' in numStr || 'E' in numStr || 'e' in numStr) numStr.toDouble() else numStr.toLong()
                }
            }
        }
        skipWs()
        require(idx < input.length && input[idx] == '{') { "Expected '{'" }
        idx++
        val map = linkedMapOf<String, Any?>()
        skipWs()
        if (idx < input.length && input[idx] == '}') return map
        while (true) {
            skipWs()
            val key = parseString()
            skipWs()
            require(idx < input.length && input[idx] == ':') { "Expected ':'" }
            idx++
            map[key] = parseValue()
            skipWs()
            when (input.getOrNull(idx)) {
                ',' -> idx++
                '}' -> return map
                else -> throw IllegalArgumentException("Expected ',' or '}'")
            }
        }
    }

    internal fun encodeBase64Url(bytes: ByteArray): String {
        val out = StringBuilder((bytes.size * 4 + 2) / 3)
        var i = 0
        while (i < bytes.size) {
            val b0 = bytes[i++].toInt() and 0xFF
            val hasB1 = i < bytes.size
            val b1 = if (hasB1) bytes[i++].toInt() and 0xFF else 0
            val hasB2 = i < bytes.size
            val b2 = if (hasB2) bytes[i++].toInt() and 0xFF else 0
            out.append(B64_ALPHABET[b0 ushr 2])
            out.append(B64_ALPHABET[((b0 and 0x03) shl 4) or (b1 ushr 4)])
            if (hasB1) out.append(B64_ALPHABET[((b1 and 0x0F) shl 2) or (b2 ushr 6)])
            if (hasB2) out.append(B64_ALPHABET[b2 and 0x3F])
        }
        return out.toString()
    }

    internal fun decodeBase64Url(encoded: String): ByteArray? {
        val clean = encoded.trimEnd('=')
        if (clean.isEmpty()) return ByteArray(0)
        val out = ArrayList<Byte>((clean.length * 3) / 4)
        var buffer = 0
        var bits = 0
        for (ch in clean) {
            val val6 = when (ch) {
                in 'A'..'Z' -> ch - 'A'
                in 'a'..'z' -> ch - 'a' + 26
                in '0'..'9' -> ch - '0' + 52
                '-', '+' -> 62
                '_', '/' -> 63
                else -> return null
            }
            buffer = (buffer shl 6) or val6
            bits += 6
            if (bits >= 8) {
                bits -= 8
                out.add(((buffer ushr bits) and 0xFF).toByte())
            }
        }
        return out.toByteArray()
    }
}
