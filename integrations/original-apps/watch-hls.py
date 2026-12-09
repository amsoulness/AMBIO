from pathlib import Path
import shutil
root=Path(__file__).resolve().parents[2];watch=root/'.ambient-build/synkplay';echo=root/'.ambient-build/echo';here=Path(__file__).parent
out=watch/'shared/src@jvmShared/app/player/resolver';out.mkdir(parents=True,exist_ok=True)
tests=echo/'core/src/test/kotlin/app/player/resolver';tests.mkdir(parents=True,exist_ok=True)
for name in ('HlsQuality.kt','HlsPlaylistServer.kt'):
 shutil.copyfile(here/'brand'/name,out/name);shutil.copyfile(here/'brand'/name,tests/name)
for name in ('HlsQualityTest.kt','HlsPlaylistServerTest.kt'):shutil.copyfile(here/'brand'/name,tests/name)
p=out/'NewPipeMediaResolver.kt';s=p.read_text(encoding='utf-8-sig')
s=s.replace('''                return@runCatching ResolvedMedia(
                    directUrl = "https://drive.usercontent.google.com/download?id=$id&export=download&confirm=t")''','''                val direct = "https://drive.usercontent.google.com/download?id=$id&export=download&confirm=t"
                NewPipeOkHttpDownloader.validateMedia(direct)
                return@runCatching ResolvedMedia(directUrl = direct)''')
if 'HlsPlaylistBridge.publish' not in s:
 a=s.index('            val direct = pickDirectUrl(info)');b=s.index('\n        }.onFailure',a)
 s=s[:a]+'''            val hls = info.hlsUrl?.takeIf { it.isNotBlank() }?.let { url ->
                 runCatching { NewPipeOkHttpDownloader.hlsChoices(url) }.getOrDefault(emptyList())
             }.orEmpty()
             val mapped = hls.map { choice -> choice to StreamQuality(choice.label, HlsPlaylistBridge.publish(choice.playlist)) }
             val defaults = mapped.filter { it.first.height <= 720 }.maxByOrNull { it.first.height }
                 ?: mapped.minByOrNull { it.first.height }
             val combined = info.videoStreams.orEmpty().filter { it.isUrl && it.heightPx() > 0 && !it.content.isNullOrBlank() }
                 .sortedBy { if(it.format?.suffix == "mp4") 0 else 1 }.distinctBy { it.heightPx() }
                 .sortedBy { it.heightPx() }.map { StreamQuality("${it.heightPx()}p", it.content) }
             val direct = defaults?.second?.url ?: pickDirectUrl(info) ?: return@runCatching null
             ResolvedMedia(directUrl = direct, title = info.name,
                 durationSec = info.duration.takeIf { it > 0L }?.toDouble(),
                 qualities = if(mapped.isNotEmpty())mapped.map { it.second } else combined)
 '''+s[b:]
s=s.replace('info.videoStreams.orEmpty().bestPick()?.content', 'info.videoStreams.orEmpty().filter { it.isUrl }.bestPick()?.content')
s=s.replace('        return info.audioStreams.orEmpty().maxByOrNull', '        if (info.videoOnlyStreams.orEmpty().isNotEmpty()) return null\n        return info.audioStreams.orEmpty().filter { it.isUrl }.maxByOrNull')
anchor='    override fun execute(request: NpRequest): NpResponse {'
if 'fun hlsChoices(' not in s:s=s.replace(anchor,'''    fun hlsChoices(url: String): List<HlsChoice> {
        client.newCall(OkRequest.Builder().url(url).build()).execute().use { response ->
            require(response.isSuccessful) { "Playlist request failed" }
            val source = response.body.source()
            source.request(1024L*1024+1)
            require(source.buffer.size <= 1024L*1024) { "Playlist too large" }
            return HlsQuality.parse(response.request.url.toString(), source.readUtf8())
        }
    }

    fun validateMedia(url: String) {
        client.newCall(OkRequest.Builder().url(url).header("Range", "bytes=0-511").build()).execute().use { response ->
            require(response.isSuccessful) { "The file is not accessible" }
            val type = response.body.contentType()?.toString().orEmpty().lowercase()
            val prefix = response.peekBody(512).string().trimStart().lowercase()
            require(!type.contains("text/html") && !prefix.startsWith("<!doctype html") && !prefix.startsWith("<html")) {
                "The file host returned a web page; check file access or use the room browser"
            }
        }
    }

'''+anchor)
p.write_text(s,encoding='utf-8')
p=watch/'shared/src/app/player/PlayerImpl.kt';s=p.read_text(encoding='utf-8-sig')
s=s.replace('''            val resolved = maybeResolve(input)
            val finalUrl''','''            val resolved = maybeResolve(input)
            require(resolved != null || !mediaResolver.recognises(input) || urlLooksLikeDirectMedia(input)) {
                "The website link could not be resolved into playable media"
            }
            val finalUrl''')
s=s.replace('''            val media = toMedia(source)
            withContext(Dispatchers.Main) {''','''            val media = try { toMedia(source) }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    viewmodel.dispatchWarning { "Could not resolve this link into playable media. Reload the link, check file access, or use Room browser." }
                }
                return@withLock
            }
            withContext(Dispatchers.Main) {''')
p.write_text(s,encoding='utf-8')
p=watch/'shared/src@android/app/player/exo/ExoImpl.kt';s=p.read_text(encoding='utf-8-sig')
anchor='''        val vid = MediaItem.Builder()
            .setUri(location.url)'''
s=s.replace(anchor,'''        val sourcePath = location.url.substringBefore('?').lowercase()
        val sourceMime = when {
            sourcePath.endsWith(".m3u8") || sourcePath.contains("/manifest/hls") -> MimeTypes.APPLICATION_M3U8
            sourcePath.endsWith(".mpd") || sourcePath.contains("/manifest/dash") -> MimeTypes.APPLICATION_MPD
            else -> null
        }
        val vid = MediaItem.Builder()
            .setMimeType(sourceMime)
            .setUri(location.url)''')
p.write_text(s,encoding='utf-8')
print('HLS quality choices preserve audio, default to up to 720p, and are served as bounded loopback manifests; failed website resolution no longer goes to a decoder.')

p=watch/'shared/src/app/room/ui/rightcards/CardTracks.kt';s=p.read_text(encoding='utf-8-sig').replace('Original quality · This source has no alternate resolutions.', 'Current stream only · No alternate qualities were loaded.');p.write_text(s,encoding='utf-8')
