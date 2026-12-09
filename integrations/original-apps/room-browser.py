from pathlib import Path
import shutil
root=Path(__file__).resolve().parents[2];echo=root/'.ambient-build/echo';watch=root/'.ambient-build/synkplay';here=Path(__file__).parent
bridge=watch/'shared/src/app/browser/BrowserRoomBridge.kt';bridge.parent.mkdir(parents=True,exist_ok=True);shutil.copyfile(here/'brand/BrowserRoomBridge.kt',bridge)
p=watch/'shared/src/app/PlatformCallback.kt';s=p.read_text(encoding='utf-8-sig');anchor='    fun launchSystemFilePicker(onResult: (String?) -> Unit)'
if 'fun launchRoomBrowser()' not in s:s=s.replace(anchor,anchor+'\n\n    fun launchRoomBrowser() {}')
p.write_text(s,encoding='utf-8')
p=watch/'shared/src@android/app/AndroidPlatformCallback.kt';s=p.read_text(encoding='utf-8-sig')
if 'override fun launchRoomBrowser()' in s:
 a=s.index('    override fun launchRoomBrowser()');b=s.rfind('\n}')
 s=s[:a]+s[b:]
if 'override fun launchRoomBrowser()' not in s:
 pos=s.rfind('\n}')
 s=s[:pos]+'''
    override fun launchRoomBrowser() {
        val a = activity ?: return
        val vm = a.roomViewmodel ?: return
        val expected = vm.protocol.session.currentRoom
        val weak = java.lang.ref.WeakReference(a)
        vm.dispatcher.controlPlayback(app.player.Playback.PAUSE, tellServer = true)
        if (vm.isSoloMode) app.browser.BrowserRoomBridge.clear()
        else app.browser.BrowserRoomBridge.attach(expected) { line ->
            val current = weak.get()?.roomViewmodel
            if (current != null && !current.isSoloMode && current.protocol.session.currentRoom == expected)
                current.dispatcher.sendMessage(line)
        }
        a.startActivity(Intent().setClassName(appContext.packageName, "com.aslns.ambientnoise.WatchBrowserActivity"))
    }
'''+s[pos:]
p.write_text(s,encoding='utf-8')
p=watch/'shared/src/app/protocol/event/RoomCallback.kt';s=p.read_text(encoding='utf-8-sig');anchor='    fun onChatReceived(chatter: String, chatmessage: String) {'
if 'BrowserRoomBridge.receive' not in s:s=s.replace(anchor,anchor+'\n        if (app.browser.BrowserRoomBridge.receive(chatter, chatmessage)) return')
p.write_text(s,encoding='utf-8')
p=watch/'shared/src/app/room/ui/rightcards/CardAddMedia.kt';s=p.read_text(encoding='utf-8-sig');anchor='                if (platform == Platform.Android) {'
if 'launchRoomBrowser()' not in s:s=s.replace(anchor,anchor+'''
                    RouteRow(Icons.Filled.Link, "Room browser", "Browse websites · Host or Follow") {
                        close()
                        platformCallback.launchRoomBrowser()
                    }
''',1)
p.write_text(s,encoding='utf-8')
shutil.copyfile(here/'brand/WatchBrowserActivity.kt',echo/'app/src/main/kotlin/com/aslns/ambientnoise/WatchBrowserActivity.kt')
p=echo/'app/src/main/AndroidManifest.xml';s=p.read_text(encoding='utf-8-sig')
if 'com.aslns.ambientnoise.WatchBrowserActivity' not in s:s=s.replace('</application>','<activity android:name="com.aslns.ambientnoise.WatchBrowserActivity" android:exported="false" android:configChanges="orientation|screenSize|keyboardHidden" />\n</application>')
p.write_text(s,encoding='utf-8')
p=watch/'shared/src/app/home/components/PopupAPropos.kt';s=p.read_text(encoding='utf-8-sig').replace('0.1.0-preview.7','0.1.0-preview.8');p.write_text(s,encoding='utf-8')
print('Experimental room browser added with local sign-in, Host/Follow page, scroll and HTML video sync.')

# Keep the room-wire regression tests reproducible with the integration build.
tests=echo/'core/src/test/kotlin/app/browser'
tests.mkdir(parents=True,exist_ok=True)
shutil.copyfile(here/'brand/BrowserRoomBridge.kt', tests/'BrowserRoomBridge.kt')
shutil.copyfile(here/'brand/BrowserRoomBridgeTest.kt', tests/'BrowserRoomBridgeTest.kt')
