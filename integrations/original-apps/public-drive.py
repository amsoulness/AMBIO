from pathlib import Path
import shutil,re
root=Path(__file__).resolve().parents[2];here=Path(__file__).parent;watch=root/'.ambient-build/synkplay';echo=root/'.ambient-build/echo'
out=watch/'shared/src@jvmShared/app/player/resolver'
for name in ('PublicDriveLink.kt','PublicDriveResolver.kt','PublicDriveServer.kt'):shutil.copyfile(here/'brand'/name,out/name)
p=out/'NewPipeMediaResolver.kt';s=p.read_text(encoding='utf-8-sig')
if 'publicDriveId(url)?.let' in s:
 a=s.index('            publicDriveId(url)?.let');b=s.index('            ensureInit()',a)
 s=s[:a]+'''            if (PublicDriveLink.parse(url) != null) return@runCatching PublicDriveResolver.resolve(url)
 '''+s[b:]
s=s.replace('extractYtId(url) != null || publicDriveId(url) != null','extractYtId(url) != null || PublicDriveLink.parse(url) != null')
p.write_text(s,encoding='utf-8')
tests=echo/'core/src/test/kotlin/app/player/resolver';tests.mkdir(parents=True,exist_ok=True)
for name in ('PublicDriveLink.kt','PublicDriveLinkTest.kt','PublicDriveServer.kt','PublicDriveServerTest.kt'):shutil.copyfile(here/'brand'/name,tests/name)
p=watch/'shared/src/app/room/ui/rightcards/CardAddMedia.kt';s=p.read_text(encoding='utf-8-sig')
anchor='                if (platform == Platform.Android) {'
if '"Public Google Drive"' not in s:s=s.replace(anchor,'''                RouteRow(Icons.Filled.Link, "Public Google Drive", "Paste an Anyone with the link video · No sign-in") {
                    onLinkMode(true)
                }
'''+anchor,1)
p.write_text(s,encoding='utf-8')
print('Public Drive confirmation handling and dedicated Add Media entry integrated; private OAuth drafts remain disabled.')

p=echo/'core/build.gradle.kts';s=p.read_text(encoding='utf-8-sig')
if 'testImplementation("com.squareup.okhttp3:okhttp:4.12.0")' not in s:s=s.replace('  testImplementation(libs.junit)','  testImplementation(libs.junit)\n  testImplementation("com.squareup.okhttp3:okhttp:4.12.0")')
p.write_text(s,encoding='utf-8')

p=watch/'shared/src/app/room/ui/rightcards/CardAddMedia.kt';s=p.read_text(encoding='utf-8-sig')
old='            if (trimmed.isNotBlank()) viewmodel.viewModelScope.launch { viewmodel.player.injectVideoURL(trimmed) }'
new="""            if (trimmed.isNotBlank()) viewmodel.viewModelScope.launch {
                val host = runCatching { com.eygraber.uri.Uri.parseOrNull(trimmed)?.host?.lowercase() }.getOrNull()
                val drive = host in listOf("drive.google.com", "www.drive.google.com", "docs.google.com", "drive.usercontent.google.com")
                if (drive && !viewmodel.isSoloMode && viewmodel.protocol.supportsSharedPlaylists.value) {
                    // Share the original public file URL, never this device's download cookies or loopback endpoint.
                    viewmodel.playlistManager.addURLs(listOf(trimmed))
                    val index = kotlinx.coroutines.withTimeoutOrNull(7000) {
                        while (true) {
                            val found = viewmodel.session.sharedPlaylist.indexOf(trimmed)
                            if (found >= 0) return@withTimeoutOrNull found
                            delay(100)
                        }
                        @Suppress("UNREACHABLE_CODE") -1
                    }
                    if (index != null && index >= 0) viewmodel.playlistManager.sendPlaylistSelection(index)
                    else viewmodel.dispatchWarning { "The room did not accept the Drive link. Check shared-playlist permission and retry." }
                } else viewmodel.player.injectVideoURL(trimmed)
            }"""
s=s.replace(old,new);p.write_text(s,encoding='utf-8')
