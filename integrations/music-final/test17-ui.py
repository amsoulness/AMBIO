from pathlib import Path
import json,shutil
root=Path(__file__).resolve().parents[2];base=root/'.ambient-build/echo/app/src/main/kotlin/com/music/echo'
frozen=set(json.loads((root/'integrations/music-overlays/frozen-watch-shared.sha256.json').read_text(encoding="utf-8")))
def edit(p,fn):
 assert str(p.relative_to(root)) not in frozen,p
 s=p.read_text(encoding='utf-8');p.write_text(fn(s),encoding='utf-8')
p=base/'ui/screens/ListenTogetherScreen.kt'
def listen(s):
 s=s.replace('room.playbackState.currentTrack','room.currentTrack')
 if 'ListenGlassHeader(' in s:return s
 s=s.replace('import android.content.Context','import android.content.Context\nimport echo.music.iad1tya.ui.musicdesign.*\nimport androidx.compose.foundation.BorderStroke\nimport androidx.compose.runtime.key\nimport androidx.compose.ui.hapticfeedback.HapticFeedbackType\nimport androidx.compose.ui.platform.LocalHapticFeedback')
 s=s.replace('import echo.music.iad1tya.ui.component.DefaultDialog','import echo.music.iad1tya.ui.musicdesign.ListenGlassDialog as DefaultDialog')
 s=s.replace('  ) {\n    if (connectionState == ConnectionState.CONNECTED && !isInRoom)', '  ) {\n    item(key="listen.glass.hero") { ListenGlassHeader(connectionState.name,if(isInRoom)if(isHost)"Host" else "Guest" else "Lobby",isInRoom) }\n    if (connectionState == ConnectionState.CONNECTED && !isInRoom)',1)
 s=s.replace('          RoomStatusCard(', '          RoomStatusCard(',1)
 s=s.replace('        val connectedUsers = room.users.filter', '        item(key="listen.now.playing") { ListenNowPlaying(room.currentTrack?.title,room.currentTrack?.artist,room.currentTrack?.thumbnail) }\n        val connectedUsers = room.users.filter',1)
 s=s.replace('    modifier = Modifier.fillMaxWidth(),\n    shape = RoundedCornerShape(24.dp),','    modifier = Modifier.fillMaxWidth().listenGlass(1),\n    border = BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant.copy(alpha=.38f)),\n    shape = RoundedCornerShape(24.dp),')
 s=s.replace('containerColor = MaterialTheme.colorScheme.surfaceContainer)', 'containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha=.70f))')
 s=s.replace('  var selectedTab by rememberSaveable { mutableStateOf(0) }','  var selectedTab by rememberSaveable { mutableStateOf(0) }')
 anchor='      Row(\n        modifier =\n          Modifier.fillMaxWidth()'
 pos=s.index(anchor,s.index('private fun JoinCreateRoomSection'))
 s=s[:pos]+'      AnimeArt("empty",Modifier.fillMaxWidth().height(128.dp))\n'+s[pos:]
 s=s.replace('        users.forEach { user ->\n          UserAvatar(', '        users.forEachIndexed { index,user ->\n          key(user.userId) { Box(Modifier.listenGlass(index)) { UserAvatar(')
 anchor='            onClick = { onUserClick(user.userId, user.username) },\n          )'
 s=s.replace(anchor,anchor+' } }',1)
 start=s.index('private fun RoomStatusCard(');end=s.index('private fun ConnectedUsersSection(',start)
 part=s[start:end].replace(') {\n  Card(',') {\n  val haptic=LocalHapticFeedback.current\n  Card(',1)
 part=part.replace('clipboard.setPrimaryClip(clip)','clipboard.setPrimaryClip(clip)\n              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)')
 # Existing host controls and invite URLs are retained. Add a separate guest-safe copy/share bar.
 marker='      if (isHost) {'
 extra="""      Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
       TextButton(onClick={
        (context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("Room Code",roomCode))
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove);AmbioPillFeedback.show(context,"Copied to clipboard")
       }) {Text("Copy code")}
       TextButton(onClick={try {
        context.startActivity(android.content.Intent.createChooser(android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT,"https://metroserverx.meowery.eu/listen?code=$roomCode"),"Invite to Listen Together"))
       } catch(_:RuntimeException){AmbioPillFeedback.show(context,"No app can share this invite")}}) {Text("Share invite")}
      }
"""
 part=part.replace(marker,extra+marker,1);s=s[:start]+part+s[end:]
 return s
edit(p,listen)
p=base/'ui/musicdesign/AmbioCreatorHub.kt'
def creator(s):
 s=s.replace('creatorLinks.chunked(2).forEach { pair ->','creatorLinks.chunked(2).forEachIndexed { rowIndex,pair ->')
 s=s.replace('pair.forEach { link ->','pair.forEach { link ->\n      val press=remember {androidx.compose.foundation.interaction.MutableInteractionSource()}')
 s=s.replace('Surface(Modifier.weight(1f).combinedClickable(', 'Surface(Modifier.weight(1f).musicOverlayEntrance(rowIndex.coerceAtMost(5)*18L).musicPress(press).combinedClickable(interactionSource=press,indication=null,')
 s=s.replace('Text(link.title,style=MaterialTheme.typography.titleSmall)','Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {Text(link.title,style=MaterialTheme.typography.titleSmall);Text("↗",color=MaterialTheme.colorScheme.primary)}')
 s=s.replace('dragHandle={AmbioMusicHandle()}','dragHandle={AnimePeekHandle()}')
 return s
edit(p,creator)

p=base/'ui/component/Lyrics.kt'
edit(p,lambda s:s.replace('    Box(Modifier.align(Alignment.TopEnd).padding(12.dp)) { echo.music.iad1tya.ui.musicdesign.AmbioQuickLyricMenu() }',''))
p=base/'ui/menu/LyricsMenu.kt'
edit(p,lambda s:s.replace('Text(stringResource(R.string.lyrics_offset))','Text("Lyrics Timing / Sync Offset")'))

p=base/'ui/utils/ShowOffsetDialog.kt'
edit(p,lambda s:s.replace('    Icon(\n      painter = painterResource(R.drawable.fast_forward),','    echo.music.iad1tya.ui.musicdesign.AnimeArt("peek",Modifier.fillMaxWidth().height(78.dp))\n    Icon(\n      painter = painterResource(R.drawable.fast_forward),',1) if 'AnimeArt("peek"' not in s else s)
# Structural regression checks exercise the generated endpoints, not a detached UI mock.
assert 'AmbioQuickLyricMenu()' not in (base/'ui/component/Lyrics.kt').read_text(encoding="utf-8")
assert 'onShowOffsetDialog()' in (base/'ui/menu/LyricsMenu.kt').read_text(encoding="utf-8")
assert 'Lyrics Timing / Sync Offset' in (base/'ui/menu/LyricsMenu.kt').read_text(encoding="utf-8")

owned=root/'.ambient-build/echo/app/src/main/kotlin/com/aslns/ambientnoise'
for source in [root/'integrations/original-apps/CombinedLauncherActivity.kt',root/'integrations/original-apps/brand/AmbientUpdateActivity.kt']:
 shutil.copyfile(source,owned/source.name)

# Shared Music visual primitives cover Home, Library, Search, Queue and Settings.
p=base/'ui/theme/Theme.kt'
def theme(s):
 if 'ambioObsidian' not in s:
  s=s.replace('import com.aslns.ambientnoise.ambientNight','import com.aslns.ambientnoise.ambientNight\nimport echo.music.iad1tya.ui.musicdesign.ambioObsidian')
  s=s.replace('colorScheme = if (anime.intensity=="Off"', 'colorScheme = if(anime.intensity!="Off" && darkTheme && !isMonochrome)colorScheme.ambioObsidian() else if (anime.intensity=="Off"')
 return s
edit(p,theme)
p=base/'ui/component/Items.kt'
def items(s):
 if 'musicGlassRow' in s:return s
 s=s.replace('import androidx.compose.ui.Modifier','import androidx.compose.ui.Modifier\nimport echo.music.iad1tya.ui.musicdesign.musicGlassRow\nimport echo.music.iad1tya.ui.musicdesign.musicOverlayEntrance')
 s=s.replace('Modifier.padding(vertical = verticalPadding)','Modifier.padding(vertical = verticalPadding).musicOverlayEntrance((title.hashCode().toLong() and 3L)*18L).musicGlassRow(isActive)',1)
 return s
edit(p,items)
p=base/'ui/component/EmptyPlaceholder.kt'
edit(p,lambda s:s.replace('    Image(', '    echo.music.iad1tya.ui.musicdesign.AnimeArt("empty",Modifier.size(150.dp))\n    Image(',1) if 'AnimeArt(' not in s else s)
p=base/'ui/component/SearchBar.kt'
def search(s):
 if 'musicFocusGlow' in s:return s
 s=s.replace('import androidx.compose.ui.Modifier','import androidx.compose.ui.Modifier\nimport echo.music.iad1tya.ui.musicdesign.musicFocusGlow')
 return s.replace('modifier = modifier.fillMaxWidth().height(InputFieldHeight)','modifier = modifier.fillMaxWidth().height(InputFieldHeight).musicFocusGlow(focused)')
edit(p,search)
p=base/'ui/component/FloatingNavBar.kt'
def nav(s):
 if 'musicSelectedBounce' in s:return s
 s=s.replace('import androidx.compose.ui.Modifier','import androidx.compose.ui.Modifier\nimport echo.music.iad1tya.ui.musicdesign.musicSelectedBounce')
 return s.replace('contentDescription = stringResource(screen.titleId),','contentDescription = stringResource(screen.titleId),\n            modifier = Modifier.musicSelectedBounce(isSelected),')
edit(p,nav)

p=base/'ui/screens/HomeScreen.kt'
edit(p,lambda s:s.replace('AnimeHero("AMBIO Music")','AnimeHero("AMBIO Music",scroll={lazylistState.firstVisibleItemScrollOffset.toFloat()})'))
p=base/'ui/screens/settings/SettingsScreen.kt'
edit(p,lambda s:s.replace('AnimeHero("Music Settings")','AnimeHero("Music Settings",scroll={scrollState.value.toFloat()})'))
p=base/'ui/musicdesign/AmbioCreatorHub.kt'
def parallax(s):
 if 'val creatorScroll=' not in s:
  s=s.replace(' val context=LocalContext.current',' val creatorScroll=rememberScrollState()\n val context=LocalContext.current',1).replace('.verticalScroll(rememberScrollState()).padding(20.dp)','.verticalScroll(creatorScroll).padding(20.dp)',1)
 return s.replace('AnimeHero("AMSOULNESS / ASLNS",creator=true)','AnimeHero("AMSOULNESS / ASLNS",creator=true,scroll={creatorScroll.value.toFloat()})')
edit(p,parallax)

appTests=root/'.ambient-build/echo/app/src/test/kotlin/echo/music/iad1tya/musicupgrade'
appTests.mkdir(parents=True,exist_ok=True)
shutil.copyfile(root/'integrations/music-final/AnimePreferencesTest.kt',appTests/'AnimePreferencesTest.kt')

p=base/'ui/player/FloatingMiniPlayer.kt'
def mini(s):
 if 'musicMiniProgress' in s:return s
 s=s.replace('import androidx.compose.ui.Modifier','import androidx.compose.ui.Modifier\nimport echo.music.iad1tya.ui.musicdesign.musicMiniProgress')
 return s.replace('        .clipToBounds()','        .clipToBounds().musicMiniProgress(playerConnection.player)',1)
edit(p,mini)
p=base/'ui/player/Queue.kt'
edit(p,lambda s:s.replace('modifier = Modifier.fillMaxSize().background(background),\n    ) {','modifier = Modifier.fillMaxSize().background(background),\n    ) {\n      echo.music.iad1tya.ui.musicdesign.AnimePeekHandle()',1) if 'AnimePeekHandle()' not in s else s)

edit(base/'ui/theme/Theme.kt',lambda s:s.replace('anime.intensity!="Off" && darkTheme && !isMonochrome)colorScheme','anime.intensity!="Off" && darkTheme && !isMonochrome && !pureBlack)colorScheme'))
