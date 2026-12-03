package cn.losfer.minis.sandbox.offload

/**
 * [UPSTREAM 0-beta-build48] Keep a file's real name when it is exported into a
 * chat's workspace.
 *
 * The previous rule was `replace(Regex("[^A-Za-z0-9._-]"), "_")`, which
 * replaced every non-ASCII character — Chinese, Japanese, Korean, Uyghur,
 * Arabic, accented letters, spaces and emoji — with an underscore. Uploaded
 * and exported files therefore lost their names. Upstream fixed the same
 * behaviour in `0-beta-build48`; this is our own implementation against the
 * 1.15 source that we do have.
 *
 * Only characters that genuinely cannot appear in a POSIX / Windows file
 * name are replaced: path separators, NUL and ISO control characters.
 * Everything else (Unicode letters, spaces, emoji, combining marks) is kept
 * verbatim. The length cap counts Unicode code points, so a surrogate pair
 * (an emoji) is never cut in half.
 */
internal fun sanitizeDisplayFileName(raw: String, maxCodePoints: Int = 64): String {
    val cleaned = buildString(raw.length) {
        for (ch in raw) {
            when {
                ch == '/' || ch == '\\' || ch == '\u0000' -> append('_')
                Character.isISOControl(ch) -> append('_')
                // CJK, Uyghur, Arabic, spaces, emoji and combining marks stay.
                else -> append(ch)
            }
        }
    }
    // Leading/trailing spaces and dots are awkward on Windows and create
    // hidden files on POSIX; trim them without touching the middle of a name.
    val trimmed = cleaned.trim().trim('.')
    val capped = if (trimmed.codePointCount(0, trimmed.length) > maxCodePoints) {
        trimmed.substring(0, trimmed.offsetByCodePoints(0, maxCodePoints))
    } else {
        trimmed
    }
    // A name made only of replacement underscores / dots / whitespace carries
    // no information either, so give it a usable fallback instead of "___".
    return capped.takeIf { value ->
        value.any { ch -> ch != '_' && ch != '.' && !ch.isWhitespace() }
    } ?: "file"
}
