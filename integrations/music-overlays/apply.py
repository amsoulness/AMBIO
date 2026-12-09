from pathlib import Path
import json,shutil,re
root=Path(__file__).resolve().parents[2]
echo=root/'.ambient-build/echo'
base=echo/'app/src/main/kotlin/com/music/echo'
here=Path(__file__).parent
out=base/'ui/musicdesign';out.mkdir(parents=True,exist_ok=True)
frozen=set(json.loads((here/'frozen-watch-shared.sha256.json').read_text(encoding='utf-8')))
for p in here.glob('*.kt'):
 if not p.name.endswith('Test.kt'):shutil.copyfile(p,out/p.name)
# Additive Music flavour manifest: original shared manifest is untouched.
p=echo/'app/src/universalFoss/AndroidManifest.xml';p.parent.mkdir(parents=True,exist_ok=True)
manifest='<manifest xmlns:android="http://schemas.android.com/apk/res/android">\n <uses-permission android:name="android.permission.SYSTEM_ALERT_WINDOW"/>\n <application>\n  <provider android:name="echo.music.iad1tya.ui.musicdesign.MusicOverlayInitializer" android:authorities="${applicationId}.music.feedback.init" android:exported="false" android:initOrder="10"/>\n </application>\n</manifest>\n'
if p.exists(): assert p.read_text(encoding='utf-8')==manifest,'Existing flavour manifest differs'
p.write_text(manifest,encoding='utf-8')
changed=[]
for p in base.rglob('*.kt'):
 if 'musicdesign' in p.parts or str(p.relative_to(root)) in frozen:continue
 text=p.read_text(encoding='utf-8');s=text
 # Replace actual call sites and imports; fully qualified platform Toast calls too.
 if 'Toast.makeText' in s or 'android.widget.Toast' in s:
  s=s.replace('import android.widget.Toast','import echo.music.iad1tya.ui.musicdesign.AmbioToast as Toast')
  s=s.replace('android.widget.Toast.','echo.music.iad1tya.ui.musicdesign.AmbioToast.')
 for name in ['AlertDialog','DropdownMenu','SnackbarHost']:
  if not re.search(r'(?<![A-Za-z0-9_])'+name+r'\s*\(',s):continue
  target={'AlertDialog':'AmbioAlertDialog','DropdownMenu':'AmbioDropdownMenu','SnackbarHost':'AmbioSnackbarHost'}[name]
  s=s.replace('androidx.compose.material3.'+name+'(', 'echo.music.iad1tya.ui.musicdesign.'+target+'(')
  imp='import androidx.compose.material3.'+name+'\n'
  alias='import echo.music.iad1tya.ui.musicdesign.'+target+' as '+name+'\n'
  if imp in s:s=s.replace(imp,alias)
  elif alias not in s:s=s.replace('\nimport ', '\n'+alias+'import ',1)
 if '.showSnackbar(' in s:
  s=s.replace('.showSnackbar(','.showMusicSnackbar(')
  if 'import echo.music.iad1tya.ui.musicdesign.showMusicSnackbar' not in s:s=s.replace('\nimport ','\nimport echo.music.iad1tya.ui.musicdesign.showMusicSnackbar\nimport ',1)
 if s!=text:p.write_text(s,encoding='utf-8');changed.append(str(p.relative_to(base)))
print('Music call-site files updated:',len(changed))

p=base/'playback/AmbientPlaybackNotification.kt';s=p.read_text(encoding='utf-8')
if 'var lyricLine:String?' not in s:
 s=s.replace('  fun update(session: MediaSession, player: Player) {','  var lyricLine:String?=null\n\n  fun update(session: MediaSession, player: Player) {',1)
 s=s.replace('.setContentText(metadata.artist ?: metadata.albumArtist)', '.setContentText(lyricLine ?: metadata.artist ?: metadata.albumArtist)\n      .setTicker(lyricLine)')
 s=s.replace('.putString(android.media.MediaMetadata.METADATA_KEY_ARTIST, metadata.artist?.toString().orEmpty())','.putString(android.media.MediaMetadata.METADATA_KEY_ARTIST, metadata.artist?.toString().orEmpty())\n      .putString(android.media.MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE, lyricLine ?: metadata.artist?.toString().orEmpty())')
p.write_text(s,encoding='utf-8')
p=base/'playback/MusicService.kt';s=p.read_text(encoding='utf-8')
if 'private var musicLiveLyrics' not in s:
 marker='  private val ambientNotification by lazy'
 start=s.index(marker)
 s=s[:start]+'  private var musicLiveLyrics:echo.music.iad1tya.ui.musicdesign.MusicLiveLyrics?=null\n  private fun ensureMusicLiveLyrics() {\n    if(musicLiveLyrics!=null || !::player.isInitialized)return\n    musicLiveLyrics=echo.music.iad1tya.ui.musicdesign.MusicLiveLyrics(this,scope,{player},{currentSong.value?.song?.lyricsOffset?.toLong()?:0L}) {line->\n      ambientNotification.lyricLine=line\n      if(::mediaSession.isInitialized && !isSessionReleased)ambientNotification.update(mediaSession,player)\n    }\n  }\n\n'+s[start:]
 # A player event is the first safe point to bind the initialized player and service scope.
 anchor='      ambientNotification.update(mediaSession, player)'
 pos=s.index(anchor,s.index('  override fun onEvents('))
 s=s[:pos]+'      ensureMusicLiveLyrics()\n'+s[pos:]
 anchor='      .collectLatest(scope) { (metadata, lyrics) ->\n        if (metadata == null) return@collectLatest'
 replacement='      .collectLatest(scope) { (metadata, lyrics) ->\n        ensureMusicLiveLyrics()\n        musicLiveLyrics?.lyrics(lyrics)\n        if (metadata == null) return@collectLatest'
 assert anchor in s,'Lyric metadata collector changed'
 s=s.replace(anchor,replacement,1)
 s=s.replace('  override fun onDestroy() {','  override fun onDestroy() {\n    musicLiveLyrics?.close()\n    musicLiveLyrics=null',1)
p.write_text(s,encoding='utf-8')
p=base/'ui/menu/LyricsMenu.kt';s=p.read_text(encoding='utf-8')
if 'MusicLiveLyricsSettings()' not in s:
 anchor='    item { echo.music.iad1tya.ui.player.MochyLyricsTools() }'
 assert anchor in s,'Lyrics settings anchor changed'
 s=s.replace(anchor,anchor+'\n    item { echo.music.iad1tya.ui.musicdesign.MusicLiveLyricsSettings() }',1)
p.write_text(s,encoding='utf-8')

p=base/'ui/utils/ShowOffsetDialog.kt';s=p.read_text(encoding='utf-8')
if 'Text("−100 ms")' not in s:
 anchor='    Spacer(modifier = Modifier.height(16.dp))'
 pos=s.index(anchor,s.index('fun ShowOffsetDialog('))
 buttons='    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {\n      androidx.compose.material3.TextButton(onClick={lyricsOffset=(lyricsOffset-100).coerceAtLeast(-9999);textFieldValue=lyricsOffset.toString()}){Text("−100 ms")}\n      androidx.compose.material3.TextButton(onClick={lyricsOffset=0;textFieldValue="0"}){Text("Reset")}\n      androidx.compose.material3.TextButton(onClick={lyricsOffset=(lyricsOffset+100).coerceAtMost(9999);textFieldValue=lyricsOffset.toString()}){Text("+100 ms")}\n    }\n'
 s=s[:pos]+buttons+s[pos:]
p.write_text(s,encoding='utf-8')
p=base/'ui/component/Lyrics.kt';s=p.read_text(encoding='utf-8')
s=s.replace('blurStage = if (mochyReducedMotion || isActiveLine || !isSynced)', 'blurStage = if (!isAutoScrollEnabled || mochyReducedMotion || isActiveLine || !isSynced)')
s=s.replace('              suppressEffects = isSelectionModeActive,','              suppressEffects = isSelectionModeActive,\n              suppressEffectsProvider = { isSelectionModeActive || lazyListState.isScrollInProgress || !isAutoScrollEnabled },',1) if 'suppressEffectsProvider = { isSelectionModeActive' not in s else s
s=s.replace('Text(text = stringResource(R.string.auto_scroll))','Text(text = "Back to Sync")')
if 'AmbioQuickLyricMenu()' not in s:
 anchor='    Box(modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp)) {'
 s=s.replace(anchor,'    Box(Modifier.align(Alignment.TopEnd).padding(12.dp)) { echo.music.iad1tya.ui.musicdesign.AmbioQuickLyricMenu() }\n\n'+anchor,1)
if 'AmbioInstrumentalPulse(' not in s:
 anchor='              },\n            )\n          }\n        }\n      }\n    }\n\n    Box'
 # Use the unambiguous end of the lyric renderer, not another lazy-list item.
 start=s.index('            echo.music.iad1tya.ui.player.LyricsGlowLine(')
 end=s.index('\n          }\n        }\n      }\n    }',start)
 insertion='\n            val gapStart=echo.music.iad1tya.lyrics.LyricsUtils.lineEndMs(lines,index)\n            val gapEnd=lines.getOrNull(index+1)?.time?:gapStart\n            if(isSynced && gapEnd-gapStart>=5000) echo.music.iad1tya.ui.musicdesign.AmbioInstrumentalPulse(\n              gapStart,gapEnd,{(sliderPositionProvider()?:playerConnection.player.currentPosition)+lyricsOffset},{playerConnection.player.isPlaying})\n'
 s=s[:end]+insertion+s[end:]
p.write_text(s,encoding='utf-8')

p=base/'ui/utils/ShowMediaInfo.kt';s=p.read_text(encoding='utf-8')
if 'AmbioStreamActions(videoId)' not in s:
 anchor='    item {\n      Box('
 assert anchor in s,'Stream info anchor changed'
 s=s.replace(anchor,'    item { echo.music.iad1tya.ui.musicdesign.AmbioStreamActions(videoId) }\n\n'+anchor,1)
p.write_text(s,encoding='utf-8')
p=base/'ui/component/BottomSheetMenu.kt';s=p.read_text(encoding='utf-8')
a=s.index('    dragHandle = {',s.index('fun BottomSheetMenu('));b=s.index('    modifier = modifier.fillMaxHeight',a)
s=s[:a]+'    dragHandle = { echo.music.iad1tya.ui.musicdesign.AmbioMusicHandle() },\n'+s[b:]
p.write_text(s,encoding='utf-8')
p=base/'ui/component/BottomSheet.kt';s=p.read_text(encoding='utf-8')
s=s.replace('collapse(SpringSpec())','collapse(spring(dampingRatio=0.94f,stiffness=320f))').replace('expand(SpringSpec())','expand(spring(dampingRatio=0.94f,stiffness=320f))')
s=s.replace('spring(stiffness = Spring.StiffnessMediumLow)','spring(dampingRatio=0.94f,stiffness=320f)')
p.write_text(s,encoding='utf-8')

p=base/'playback/MusicService.kt';s=p.read_text(encoding='utf-8')
if 'musicLiveLyrics?.playbackChanged()' not in s:
 pos=s.index('      ensureMusicLiveLyrics()',s.index('  override fun onEvents('))
 end=pos+len('      ensureMusicLiveLyrics()')
 s=s[:end]+'\n      musicLiveLyrics?.playbackChanged()'+s[end:]
p.write_text(s,encoding='utf-8')
p=base/'ui/player/MiniPlayer.kt';s=p.read_text(encoding='utf-8')
if 'val musicMiniModifier=' not in s:
 s=s.replace('import androidx.compose.ui.Modifier','import echo.music.iad1tya.ui.musicdesign.musicHairlineProgress\nimport androidx.compose.ui.Modifier',1)
 start=s.index('fun MiniPlayer(');end=s.index('\n@Composable',start)
 body=s[start:end]
 marker='  val progressState = remember { ProgressState(positionState, durationState) }'
 assert marker in body,'Mini progress anchor changed'
 body=body.replace(marker,marker+'\n  val musicMiniModifier=modifier.musicHairlineProgress { progressState.progress }',1)
 body=body.replace('modifier = modifier,','modifier = musicMiniModifier,').replace('modifier = modifier.fillMaxWidth()', 'modifier = musicMiniModifier.fillMaxWidth()')
 s=s[:start]+body+s[end:]
p.write_text(s,encoding='utf-8')

p=base/'ui/component/BottomSheetPage.kt';s=p.read_text(encoding='utf-8')
a=s.index('    dragHandle = {',s.index('fun BottomSheetPage('));b=s.index('    modifier = modifier.fillMaxHeight',a)
s=s[:a]+'    dragHandle = { echo.music.iad1tya.ui.musicdesign.AmbioMusicHandle() },\n'+s[b:]
s=s.replace('modifier = modifier.fillMaxHeight(),','modifier = modifier.fillMaxHeight(0.88f),')
p.write_text(s,encoding='utf-8')
p=base/'ui/component/BottomSheetMenu.kt';s=p.read_text(encoding='utf-8').replace('modifier = modifier.fillMaxHeight(),','modifier = modifier.fillMaxHeight(0.88f),');p.write_text(s,encoding='utf-8')
p=base/'ui/player/Player.kt';s=p.read_text(encoding='utf-8').replace('.musicOverlayDepth(menuState.isVisible)', '.musicOverlayDepth(menuState.isVisible || bottomSheetPageState.isVisible)');p.write_text(s,encoding='utf-8')

tests=echo/'core/src/test/kotlin/echo/music/iad1tya/ui/musicdesign';tests.mkdir(parents=True,exist_ok=True)
for name in ['MusicNotificationLineGate.kt','MusicNotificationLineGateTest.kt']:shutil.copyfile(here/name,tests/name)

p=base/'ui/component/BottomSheet.kt';s=p.read_text(encoding='utf-8')
if 'private fun AmbioBottomSheetBody(' not in s:
 start=s.index('fun BottomSheet(');body=s.index('  val density = LocalDensity.current',start)
 signature=s[start:body]
 wrapper=signature+'  echo.music.iad1tya.ui.musicdesign.MusicArtworkTransition(state) {\n    AmbioBottomSheetBody(state,modifier,background,onDismiss,collapsedContent,isExpandable,content)\n  }\n}\n\n@Composable\n'
 s=s[:start]+wrapper+s[start:].replace('fun BottomSheet(', 'private fun AmbioBottomSheetBody(',1)
p.write_text(s,encoding='utf-8')
p=base/'ui/player/Thumbnail.kt';s=p.read_text(encoding='utf-8')
if 'import echo.music.iad1tya.ui.musicdesign.musicSharedArtwork' not in s:
 s=s.replace('import androidx.compose.ui.Modifier','import echo.music.iad1tya.ui.musicdesign.musicSharedArtwork\nimport androidx.compose.ui.Modifier',1)
 a=s.index('private fun ThumbnailImage(');b=s.index('\n@Composable',a)
 body=s[a:b].replace('modifier = Modifier.fillMaxSize(),','modifier = Modifier.fillMaxSize().musicSharedArtwork(sharedMediaId,full=true),',1)
 body=body.replace('  artworkUri: String?,','  artworkUri: String?,\n  sharedMediaId:String?=null,',1)
 s=s[:a]+body+s[b:]
s=s.replace('ThumbnailImage(artworkUri = artworkUriToUse?.resize(1200, 1200), cropArtwork = cropAlbumArt)', 'ThumbnailImage(artworkUri = artworkUriToUse?.resize(1200, 1200), cropArtwork = cropAlbumArt, sharedMediaId=if(isCurrentItem)item.mediaId else null)')
p.write_text(s,encoding='utf-8')
p=base/'ui/player/MiniPlayer.kt';s=p.read_text(encoding='utf-8')
if 'StableMusicArtwork(' not in s and 'musicSharedArtwork(metadata.id' not in s:
 s=s.replace('import androidx.compose.ui.Modifier','import echo.music.iad1tya.ui.musicdesign.musicSharedArtwork\nimport androidx.compose.ui.Modifier',1)
 a=s.index('private fun NewMiniPlayerThumbnail(');b=s.index('\n@Composable',a)
 body=s[a:b].replace('modifier = Modifier.fillMaxSize().clip(CircleShape),','modifier = Modifier.fillMaxSize().musicSharedArtwork(metadata.id,full=false).clip(CircleShape),',1)
 s=s[:a]+body+s[b:]
p.write_text(s,encoding='utf-8')

p=base/'ui/player/MiniPlayer.kt';s=p.read_text(encoding='utf-8')
if 'StableMusicArtwork(' not in s:s=s.replace('modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(ThumbnailCornerRadius)),','modifier = Modifier.fillMaxSize().musicSharedArtwork(mediaMetadata.id,full=false).clip(RoundedCornerShape(ThumbnailCornerRadius)),',1)
p.write_text(s,encoding='utf-8')

p=base/'ui/player/FloatingMiniPlayer.kt';s=p.read_text(encoding='utf-8')
if 'musicSharedArtwork(mediaMetadata?.id' not in s:
 s=s.replace('import androidx.compose.ui.Modifier','import echo.music.iad1tya.ui.musicdesign.musicSharedArtwork\nimport androidx.compose.ui.Modifier',1)
 s=s.replace('Modifier.size(artSize)\n            .clip', 'Modifier.size(artSize).musicSharedArtwork(mediaMetadata?.id ?: currentItem?.mediaId,full=false)\n            .clip',1)
p.write_text(s,encoding='utf-8')

p=echo/'app/src/test/kotlin/echo/music/iad1tya/listentogether/ListenTogetherServersTest.kt';s=p.read_text(encoding='utf-8')
s=s.replace('assertEquals("wss://metroserverx.meowery.eu/ws", store.defaultServerUrl)', 'assertEquals("wss://devilmi-vivi-music-listen-together.hf.space", store.defaultServerUrl)')
p.write_text(s,encoding='utf-8')

p=base/'playback/MusicService.kt';s=p.read_text(encoding='utf-8')
if '"Playback stopped",actionLabel="Retry"' not in s:
 anchor='      Timber.tag(TAG).d("Stopping playback due to unrecoverable error")\n      stopOnError()'
 assert anchor in s,'Playback terminal error anchor changed'
 replacement=anchor+'\n      echo.music.iad1tya.ui.musicdesign.AmbioPillFeedback.show(this,"Playback stopped",actionLabel="Retry") {\n        if(player.currentMediaItem?.mediaId==mediaId && !isSessionReleased) {\n          mediaId?.let(::resetRetryCount)\n          player.prepare()\n          player.play()\n        }\n      }'
 s=s.replace(anchor,replacement,1)
p.write_text(s,encoding='utf-8')

p=echo/'audio-dsp/src/test/kotlin/echo/music/dsp/controller/DspControllerTest.kt';s=p.read_text(encoding='utf-8')
s=s.replace('assertEquals(3, controller.getAudioProcessors().size)', 'assertEquals(4, controller.getAudioProcessors().size)')
p.write_text(s,encoding='utf-8')

p=base/'playback/MusicService.kt';s=p.read_text(encoding='utf-8')
if 'fun musicStreamSourceLabel(' not in s:
 marker='  private fun isPlayingFromAddon(mediaId: String): Boolean ='
 getter='  fun musicStreamSourceLabel(mediaId:String):String = when {\n    mediaId.startsWith("navidrome_") -> "Navidrome"\n    mediaId.startsWith("jellyfin_") -> "Jellyfin"\n    mediaId.isLocalMediaId() -> "Local file"\n    isPlayingFromAddon(mediaId) -> "Source extension"\n    mediaId.matches(Regex("[A-Za-z0-9_-]{11}")) -> "YouTube"\n    else -> "Current player source"\n  }\n\n'
 assert marker in s,'Source label anchor changed'
 s=s.replace(marker,getter+marker,1)
p.write_text(s,encoding='utf-8')

p=echo/"app/src/test/kotlin/echo/music/iad1tya/listentogether/ListenTogetherServersTest.kt";s=p.read_text(encoding="utf-8")
s=s.replace('store.findByUrl("wss://metroserverx.meowery.eu/ws")','store.findByUrl("wss://devilmi-vivi-music-listen-together.hf.space")')
p.write_text(s,encoding="utf-8")

# Music Settings already routes here; Watch About and its links remain frozen.
p=base/'ui/screens/settings/AboutScreen.kt'
p.write_text("""package echo.music.iad1tya.ui.screens.settings
import androidx.compose.runtime.Composable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.navigation.NavController
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(navController:NavController,scrollBehavior:TopAppBarScrollBehavior,onBack:(()->Unit)?=null,highlightKey:String?=null) {
 echo.music.iad1tya.ui.musicdesign.AmbioCreatorHub(scrollBehavior) { onBack?.invoke() ?: navController.navigateUp() }
}
""",encoding='utf-8')

# Root only the Music theme, never the frozen activity or Watch theme.
p=base/'ui/theme/Theme.kt';s=p.read_text(encoding='utf-8')
s=s.replace('    content = content,','    content = { echo.music.iad1tya.ui.musicdesign.MusicArtworkRoot(content) },',1)
p.write_text(s,encoding='utf-8')
for p in base.rglob('*.kt'):
 if str(p.relative_to(root)) in frozen:continue
 if p.name=='AmbioMenuItem.kt':continue
 s=p.read_text(encoding='utf-8')
 s=s.replace('import androidx.compose.material3.DropdownMenuItem','import echo.music.iad1tya.ui.musicdesign.AmbioDropdownMenuItem as DropdownMenuItem')
 s=s.replace('androidx.compose.material3.DropdownMenuItem(', 'echo.music.iad1tya.ui.musicdesign.AmbioDropdownMenuItem(')
 # Star-import users inside our original Music components also use the bridge.
 if 'DropdownMenuItem(' in s and 'AmbioDropdownMenuItem(' not in s and ' as DropdownMenuItem' not in s:
  s=s.replace('import androidx.compose.material3.*','import androidx.compose.material3.*\nimport echo.music.iad1tya.ui.musicdesign.AmbioDropdownMenuItem as DropdownMenuItem')
 p.write_text(s,encoding='utf-8')

p=base/'ui/component/FloatingNavBar.kt';s=p.read_text(encoding='utf-8')
if 'MusicArtworkSource(' not in s:
 s=s.replace('{ accessoryModifier, _ ->','{ accessoryModifier, accessoryVisibility ->\n        echo.music.iad1tya.ui.musicdesign.MusicArtworkSource(accessoryVisibility.transition.targetState == androidx.compose.animation.EnterExitState.Visible) {')
 s=s.replace('modifier = accessoryModifier.then(tabBarContentModifier),\n        )','modifier = accessoryModifier.then(tabBarContentModifier),\n        )\n        }')
 s=s.replace('modifier = accessoryModifier.fillMaxWidth().then(tabBarContentModifier),\n        )','modifier = accessoryModifier.fillMaxWidth().then(tabBarContentModifier),\n        )\n        }')
p.write_text(s,encoding='utf-8')

# Queue uses the generic BottomSheet too; only the full player owns artwork state.
p=base/'ui/component/BottomSheet.kt';s=p.read_text(encoding='utf-8')
s=s.replace('  echo.music.iad1tya.ui.musicdesign.MusicArtworkTransition(state) {\n    AmbioBottomSheetBody(state,modifier,background,onDismiss,collapsedContent,isExpandable,content)\n  }', '  AmbioBottomSheetBody(state,modifier,background,onDismiss,collapsedContent,isExpandable,content)')
p.write_text(s,encoding='utf-8')
p=base/'ui/player/Player.kt';s=p.read_text(encoding='utf-8')
if 'MusicArtworkTransition(state) {}' not in s:
 s=s.replace('  BottomSheet(\n    state = state,','  echo.music.iad1tya.ui.musicdesign.MusicArtworkTransition(state) {}\n  BottomSheet(\n    state = state,',1)
p.write_text(s,encoding='utf-8')

# Persistent image remains visible after shared overlay handoff, even if gates/keys change.
p=base/'ui/player/Thumbnail.kt';s=p.read_text(encoding='utf-8')
a=s.index('private fun ThumbnailImage(');b=s.index('\n@Composable',a)
s=s[:a]+"""private fun ThumbnailImage(artworkUri:String?,sharedMediaId:String?=null,cropArtwork:Boolean,modifier:Modifier=Modifier) {
 echo.music.iad1tya.ui.musicdesign.StableMusicArtwork(artworkUri,sharedMediaId,true,modifier.fillMaxSize(),if(cropArtwork)ContentScale.Crop else ContentScale.Fit)
}
"""+s[b:];p.write_text(s,encoding='utf-8')
p=base/'ui/player/FloatingMiniPlayer.kt';s=p.read_text(encoding='utf-8')
if 'model = resolvedArtwork,' in s:
 a=s.index('      AsyncImage(\n        model = resolvedArtwork,');b=s.index('\n\n      Spacer(',a)
 s=s[:a]+"""      echo.music.iad1tya.ui.musicdesign.StableMusicArtwork(
         resolvedArtwork,currentItem?.mediaId ?: mediaMetadata?.id,false,
         Modifier.size(artSize).clip(RoundedCornerShape(artCornerRadius)))"""+s[b:]
p.write_text(s,encoding='utf-8')
p=base/'ui/player/MiniPlayer.kt';s=p.read_text(encoding='utf-8')
# Replace the two shared mini image endpoints, leaving unrelated image controls unchanged.
for key in ['metadata.id','mediaMetadata.id']:
 marker='.musicSharedArtwork('+key+',full=false)'
 if marker not in s:continue
 pos=s.index(marker);a=s.rfind('AsyncImage(',0,pos);end=s.index('\n',pos)
 # balanced parenthesis spans compose call, not a following control.
 depth=0;b=a
 for b in range(a+len('AsyncImage'),len(s)):
  if s[b]=='(':depth+=1
  elif s[b]==')':
   depth-=1
   if depth==0:break
 call=s[a:b+1]
 import re
 model='metadata.thumbnailUrl' if key=='metadata.id' else 'mediaMetadata.thumbnailUrl'
 modifier=re.search(r'modifier = (.*),\n',call,re.S).group(1).replace(marker,'')
 canonical='echo.music.iad1tya.LocalPlayerConnection.current?.player?.currentMediaItem?.mediaId ?: '+key
 s=s[:a]+'echo.music.iad1tya.ui.musicdesign.StableMusicArtwork('+model+','+canonical+',false,modifier='+modifier+')'+s[b+1:]
p.write_text(s,encoding='utf-8')

# Preserve the legacy mini-player Crop/Fit preference in the persistent-image endpoint.
p=base/'ui/player/MiniPlayer.kt';s=p.read_text(encoding='utf-8')
s=s.replace('false,modifier=Modifier.fillMaxSize().clip(RoundedCornerShape(ThumbnailCornerRadius)))','false,modifier=Modifier.fillMaxSize().clip(RoundedCornerShape(ThumbnailCornerRadius)),contentScale=if(cropAlbumArt)ContentScale.Crop else ContentScale.Fit)')
p.write_text(s,encoding='utf-8')
