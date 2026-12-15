package echo.music.iad1tya.ui.musicdesign

/** Accept the canonical feed label and legacy release-note spelling. */
internal fun releaseVersionCode(body: String): Long? = Regex(
    "(?im)^\\s*(?:version\\s*code|versionCode)\\s*:\\s*(\\d+)\\s*$"
).find(body)?.groupValues?.get(1)?.toLongOrNull()
