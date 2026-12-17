package com.pulse.player.data.errorlog

/**
 * Privacy-first sanitizer applied BEFORE persisting error records to local storage,
 * plus optional strict redaction applied at export/share time.
 */
object LogSanitizer {
    private val BEARER_REGEX = Regex("""(?i)\bBearer\s+[A-Za-z0-9._~+/=-]{8,}""")
    private val GOOGLE_KEY_REGEX = Regex("""(?<![0-9A-Za-z_-])AIza[0-9A-Za-z_-]{16,}""")
    private val SK_KEY_REGEX = Regex("""\b(?:sk|pk|rk)-[A-Za-z0-9_-]{16,}\b""")
    private val SECRET_PARAM_REGEX = Regex(
        """(?i)\b(api[_-]?key|access[_-]?token|refresh[_-]?token|id[_-]?token|auth|authorization|token|secret|password|passwd|session|cookie|signature|sig)\s*([=:])\s*([^\s"'&,;\]})]+)"""
    )
    private val EMAIL_REGEX = Regex("""\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}\b""")
    private val IPV4_REGEX = Regex("""\b(?:\d{1,3}\.){3}\d{1,3}\b""")
    private const val FILE_EXT_GROUP = """(?:mp3|flac|wav|ogg|opus|m4a|aac|alac|wma|lrc|zip|json|txt|db|m3u8?)"""
    private val EMULATED_FILE_PATH_REGEX = Regex("""(?i)/storage/emulated/\d+/[^\r\n"')>\]]*?\.$FILE_EXT_GROUP\b""")
    private val EXT_FILE_PATH_REGEX = Regex("""(?i)/storage/[0-9A-Fa-f]{4}-[0-9A-Fa-f]{4}/[^\r\n"')>\]]*?\.$FILE_EXT_GROUP\b""")
    private val DATA_USER_FILE_PATH_REGEX = Regex("""(?i)/data/user/\d+/([^/\s]+)/[^\r\n"')>\]]*?\.$FILE_EXT_GROUP\b""")
    private val EMULATED_STORAGE_REGEX = Regex("""/storage/emulated/\d+/[^\s"')>\]\n]+""")
    private val EXT_STORAGE_REGEX = Regex("""/storage/[0-9A-Fa-f]{4}-[0-9A-Fa-f]{4}/[^\s"')>\]\n]+""")
    private val DATA_USER_PATH_REGEX = Regex("""/data/user/\d+/([^/\s]+)/[^\s"')>\]\n]+""")
    private val MNT_STORAGE_REGEX = Regex("""/mnt/(?:sdcard|media_rw|runtime)/[^\s"')>\]\n]+""")
    private val SAF_URI_REGEX = Regex("""content://com\.android\.externalstorage\.documents/[^\s"')>\]\n]+""")
    private val MEDIASTORE_URI_REGEX = Regex("""content://media/external/[^\s"')>\]\n]+""")
    private val DESKTOP_PATH_REGEX = Regex("""(?:[A-Za-z]:\\Users\\|/Users/|/home/)[^\s"')>\]\n]+""")

    fun sanitizeText(raw: String, maxLength: Int = 24_000): String {
        if (raw.isBlank()) return raw.trim()
        var out = raw
        out = BEARER_REGEX.replace(out, "Bearer [REDACTED_TOKEN]")
        out = GOOGLE_KEY_REGEX.replace(out, "[REDACTED_KEY]")
        out = SK_KEY_REGEX.replace(out, "[REDACTED_KEY]")
        out = SECRET_PARAM_REGEX.replace(out) { m ->
            "${m.groupValues[1]}${m.groupValues[2]}[REDACTED_SECRET]"
        }
        out = EMAIL_REGEX.replace(out, "[REDACTED_EMAIL]")
        out = IPV4_REGEX.replace(out, "[REDACTED_IP]")
        out = SAF_URI_REGEX.replace(out, "content://externalstorage/[REDACTED_URI]")
        out = MEDIASTORE_URI_REGEX.replace(out, "content://media/[REDACTED_URI]")
        out = EMULATED_FILE_PATH_REGEX.replace(out, "[REDACTED_PATH]")
        out = EXT_FILE_PATH_REGEX.replace(out, "[REDACTED_PATH]")
        out = DATA_USER_FILE_PATH_REGEX.replace(out) { m ->
            "/data/user/[USER]/${m.groupValues[1]}/[REDACTED_PATH]"
        }
        out = EMULATED_STORAGE_REGEX.replace(out, "[REDACTED_PATH]")
        out = EXT_STORAGE_REGEX.replace(out, "[REDACTED_PATH]")
        out = DATA_USER_PATH_REGEX.replace(out) { m ->
            "/data/user/[USER]/${m.groupValues[1]}/[REDACTED_PATH]"
        }
        out = MNT_STORAGE_REGEX.replace(out, "[REDACTED_PATH]")
        out = DESKTOP_PATH_REGEX.replace(out, "[REDACTED_PATH]")
        return if (out.length > maxLength) out.take(maxLength) + "\n...[truncated]" else out
    }

    fun sanitizeSingleLine(raw: String, maxLength: Int = 500): String {
        return sanitizeText(raw, maxLength)
            .replace('\r', ' ')
            .replace('\n', ' ')
            .trim()
    }

    fun sanitizeContext(raw: Map<String, String>): Map<String, String> {
        if (raw.isEmpty()) return emptyMap()
        val clean = LinkedHashMap<String, String>(raw.size)
        for ((k, v) in raw) {
            val cleanKey = sanitizeSingleLine(k, 64)
            if (cleanKey.isBlank()) continue
            val lower = cleanKey.lowercase()
            val cleanVal = if (
                lower.contains("token") ||
                lower.contains("secret") ||
                lower.contains("password") ||
                lower.contains("apikey") ||
                lower.contains("api_key") ||
                lower.contains("email")
            ) {
                "[REDACTED]"
            } else {
                sanitizeSingleLine(v, 240)
            }
            if (cleanVal.isNotBlank()) {
                clean[cleanKey] = cleanVal
            }
        }
        return clean
    }

    fun applyStrictRedaction(entry: ErrorLogEntry): ErrorLogEntry {
        return entry.copy(
            deviceModel = "Android Device (Redacted)",
            title = sanitizeSingleLine(entry.title, 200),
            message = sanitizeText(entry.message, 1_500),
            stackTrace = entry.stackTrace?.let { sanitizeText(it, 24_000) },
            causeReason = sanitizeSingleLine(entry.causeReason, 240),
            context = sanitizeContext(entry.context).filterKeys { key ->
                val lower = key.lowercase()
                !lower.contains("device") && !lower.contains("model") && !lower.contains("user")
            },
            autoSteps = entry.autoSteps.map { sanitizeSingleLine(it, 160) },
            userNotes = ""
        )
    }
}
