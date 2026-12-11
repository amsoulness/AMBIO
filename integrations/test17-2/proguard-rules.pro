# Test 17.7 verified integration entry-point keep rules.
# Preserve reviewed public integration entry points that are discovered by the package manifest,
# pending intents, or the combined APK integrity contract.
-keep class com.aslns.ambientnoise.CombinedLauncherActivity { *; }
-keep class com.aslns.ambientnoise.AmbientDefaultSettings { *; }
-keep class com.aslns.ambientnoise.AmbientDefaultPreferences { *; }
-keep class com.aslns.ambientnoise.ApplyRingtoneActivity { *; }
-keep class com.aslns.ambientnoise.AmbientUpdateActivity { *; }
-keep class com.aslns.ambientnoise.AmbientUpdatePrompt { *; }
-keep class com.aslns.ambientnoise.WatchBrowserActivity { *; }
-keep class com.aslns.ambientnoise.AmbientInstallResultReceiver { *; }
-keep class app.browser.BrowserRoomBridge { *; }
-keep class app.player.resolver.PublicDriveResolver { *; }
-keep class app.player.resolver.PublicDriveServer { *; }
-keep class app.player.resolver.HlsQuality { *; }
-keep class app.player.resolver.HlsPlaylistServer { *; }
-keep class app.SyncplayActivity { *; }
-keep class app.AndroidPlatformCallback { *; }
-keep class app.player.RoomMediaSessionHolder { *; }
-keep class app.player.SyncplayMediaSessionService { *; }
-keep class echo.music.iad1tya.MainActivity { *; }
-keep class echo.music.iad1tya.ui.component.AmbientPlayShape { *; }
-keep class echo.music.iad1tya.playback.AmbientPlaybackNotification { *; }
-keep class echo.music.iad1tya.playback.AmbientHeadsetPolicy { *; }
-keep class echo.music.iad1tya.utils.RingtoneSourceDownloader { *; }
-keep class echo.music.iad1tya.lyrics.MochyLyricsRanking { *; }
-keep class echo.music.iad1tya.listentogether.ParticipantControlBridge { *; }
