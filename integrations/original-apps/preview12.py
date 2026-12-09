from pathlib import Path
import shutil
root=Path(__file__).resolve().parents[2];here=Path(__file__).parent;echo=root/'.ambient-build/echo';watch=root/'.ambient-build/synkplay'
owned=echo/'app/src/main/kotlin/com/aslns/ambientnoise'
for name in ('WatchBrowserActivity.kt','AmbientUpdateActivity.kt','BrowserSyncTiming.kt'):shutil.copyfile(here/'brand'/name,owned/name)
shutil.copyfile(here/'brand/BrowserRoomBridge.kt',watch/'shared/src/app/browser/BrowserRoomBridge.kt')
tests=echo/'core/src/test/kotlin/app/browser';tests.mkdir(parents=True,exist_ok=True)
for name in ('BrowserRoomBridge.kt','BrowserRoomBridgeTest.kt'):shutil.copyfile(here/'brand'/name,tests/name)
tests=echo/'core/src/test/kotlin/com/aslns/ambientnoise';tests.mkdir(parents=True,exist_ok=True)
for name in ('BrowserSyncTiming.kt','BrowserSyncTimingTest.kt'):shutil.copyfile(here/'brand'/name,tests/name)
p=watch/'shared/src@jvmShared/app/player/kite/OkHttpMediaIo.kt';shutil.copyfile(here/'brand/OkHttpMediaIo.kt',p)
p=watch/'shared/src@jvmShared/app/player/kite/YouTubeStream.kt';s=p.read_text(encoding='utf-8-sig')
s=s.replace('import io.github.yuroyami.kiteplayer.network.KtorMediaIo','')
s=s.replace('val label = youTubeStreamLabel(streamUrl, pageUrl) ?: return null','val label = youTubeStreamLabel(streamUrl, pageUrl)\n        ?: streamUrl.takeIf { it.startsWith("https://") || it.startsWith("http://") } ?: return null')
s=s.replace('KtorMediaIo.open(streamUrl)','OkHttpMediaIo.open(streamUrl)');p.write_text(s,encoding='utf-8')
p=watch/'shared/src@android/app/player/exo/ExoImpl.kt';s=p.read_text(encoding='utf-8-sig')
a=s.index('        val ambientHttp =');b=s.index('        val ambientSources',a)
s=s[:a]+'''        val ambientHttp = androidx.media3.datasource.okhttp.OkHttpDataSource.Factory(
            okhttp3.OkHttpClient.Builder().connectTimeout(30,java.util.concurrent.TimeUnit.SECONDS)
                .readTimeout(30,java.util.concurrent.TimeUnit.SECONDS).retryOnConnectionFailure(true).build())
            .setUserAgent("Mozilla/5.0 AMBIO")
            .setDefaultRequestProperties(mapOf("Accept-Encoding" to "identity"))
'''+s[b:];p.write_text(s,encoding='utf-8')
p=echo/'app/src/main/AndroidManifest.xml';s=p.read_text(encoding='utf-8-sig')
if 'android.intent.action.INSTALL_PACKAGE' not in s:s=s.replace('<queries>','<queries>\n<intent><action android:name="android.intent.action.INSTALL_PACKAGE"/><data android:mimeType="application/vnd.android.package-archive"/></intent>')
p.write_text(s,encoding='utf-8')
print('Compact browser timing, completed-download installer handoff, and OkHttp native byte readers integrated.')
