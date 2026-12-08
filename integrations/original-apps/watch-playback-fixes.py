from pathlib import Path
root=Path(__file__).resolve().parents[2];watch=root/'.ambient-build/synkplay'
p=watch/'shared/src@jvmShared/app/player/resolver/NewPipeMediaResolver.kt';s=p.read_text(encoding='utf-8-sig')
s=s.replace('''        if (extractYtId(url) != null) return true''','''        if (extractYtId(url) != null || publicDriveId(url) != null) return true''')
s=s.replace('''            ensureInit()
            val info = StreamInfo.getInfo(url)''','''            publicDriveId(url)?.let { id ->
                return@runCatching ResolvedMedia(
                    directUrl = "https://drive.usercontent.google.com/download?id=$id&export=download&confirm=t")
            }
            ensureInit()
            val normalized = extractYtId(url)?.let { "https://www.youtube.com/watch?v=$it" } ?: url.trim()
            val info = StreamInfo.getInfo(normalized)''')
s=s.replace('''        // SoundCloud and Bandcamp have no video streams''','''        // Some YouTube videos expose only adaptive video/audio manifests.
        info.hlsUrl?.takeIf { it.isNotBlank() }?.let { return it }
        info.dashMpdUrl?.takeIf { it.isNotBlank() }?.let { return it }
        // SoundCloud and Bandcamp have no video streams''')
if 'private fun publicDriveId' not in s:s+='''
/** Public share URLs only; Google still enforces file access and quota. */
private fun publicDriveId(url: String): String? = runCatching {
    val parsed = java.net.URI(url.trim())
    if (parsed.host?.lowercase() !in setOf("drive.google.com", "www.drive.google.com")) return@runCatching null
    val pathId = Regex("/file/d/([A-Za-z0-9_-]+)").find(parsed.path.orEmpty())?.groupValues?.get(1)
    pathId ?: parsed.rawQuery.orEmpty().split('&').firstOrNull { it.startsWith("id=") }
        ?.substringAfter("id=")?.takeIf { it.matches(Regex("[A-Za-z0-9_-]+")) }
}.getOrNull()
'''
p.write_text(s,encoding='utf-8')
p=watch/'shared/src@android/app/player/exo/ExoImpl.kt';s=p.read_text(encoding='utf-8-sig')
s=s.replace('val minBufferMs = options.minBuffer','val minBufferMs = options.minBuffer.coerceIn(2_000, 15_000)').replace('val maxBufferMs = maxOf(options.maxBuffer, minBufferMs)','val maxBufferMs = options.maxBuffer.coerceIn(minBufferMs, 30_000)').replace('minOf(options.playbackBuffer, minBufferMs)','options.playbackBuffer.coerceIn(250, minBufferMs)').replace('minOf(options.playbackBuffer + 500, minBufferMs)','(options.playbackBuffer.toLong() + 500).coerceIn(250L, minBufferMs.toLong()).toInt()')
if '.setTargetBufferBytes(48 * 1024 * 1024)' not in s:s=s.replace('val loadControl = DefaultLoadControl.Builder()','val loadControl = DefaultLoadControl.Builder()\n            .setTargetBufferBytes(48 * 1024 * 1024)\n            .setPrioritizeTimeOverSizeThresholds(false)')
s=s.replace('if (glassEnabledNow()) "exoview" else "exoview_surface"','"exoview_surface"')
p.write_text(s,encoding='utf-8')
p=watch/'shared/src@android/app/player/mpv/MpvImpl.kt';s=p.read_text(encoding='utf-8-sig').replace('surfaceType = if (glassEnabledNow()) SurfaceType.Texture else SurfaceType.Surface','surfaceType = SurfaceType.Surface');p.write_text(s,encoding='utf-8')
print('Added public Drive share handling, YouTube URL normalization/adaptive manifest fallback and bounded video buffers/surfaces.')
