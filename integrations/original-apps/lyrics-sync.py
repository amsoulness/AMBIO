from pathlib import Path

root=Path(__file__).resolve().parents[2];echo=root/'.ambient-build/echo'

p=echo/'lyrics/src/main/kotlin/echo/music/iad1tya/lyrics/LyricsProviderRegistry.kt';s=p.read_text(encoding='utf-8')

s=s.replace('    var plainFallback: String? = null\n','')
a=s.index('    for (name in order) {',s.index('  fun chooseProvider('));b=s.index('\n  fun deserializeProviderOrder',a)

s=s[:a]+'''    var plainFallback: String? = null

    for (name in order) {

      when (outcomes[name]) {

        null -> return ProviderChoice.Pending

        ProviderOutcome.FAILED -> continue

        ProviderOutcome.SYNCED -> return ProviderChoice.Selected(name)

        ProviderOutcome.UNSYNCED -> if (plainFallback == null) plainFallback = name

      }

    }

    return plainFallback?.let { ProviderChoice.Selected(it) } ?: ProviderChoice.None

  }

'''+s[b:];p.write_text(s,encoding='utf-8')

p=echo/'lyrics/src/test/kotlin/echo/music/iad1tya/lyrics/LyricsProviderOrderTest.kt';s=p.read_text(encoding='utf-8').replace('chooseProviderPrefersEarlierUnsyncedOverLaterSynced','chooseProviderPrefersSyncedOverEarlierPlain')

a=s.index('  fun chooseProviderPrefersSyncedOverEarlierPlain');b=s.index('\n  @Test',a)

s=s[:a]+s[a:b].replace('ProviderChoice.Selected("Kugou")','ProviderChoice.Selected("LrcLib")')+s[b:]

if 'plainLyricsWaitForTimedCandidates' not in s:

 s=s[:s.rfind('}')]+'''

  @Test fun plainLyricsWaitForTimedCandidates() {

    assertEquals(ProviderChoice.Pending,LyricsProviderRegistry.chooseProvider(listOf("Kugou","LrcLib"),mapOf("Kugou" to ProviderOutcome.UNSYNCED)))

  }

  @Test fun plainLyricsRemainFallbackAfterTimedSourcesFail() {

    assertEquals(ProviderChoice.Selected("Kugou"),LyricsProviderRegistry.chooseProvider(listOf("Kugou","LrcLib"),mapOf("Kugou" to ProviderOutcome.UNSYNCED,"LrcLib" to ProviderOutcome.FAILED)))

  }

'''+s[s.rfind('}'):]

p.write_text(s,encoding='utf-8')

p=echo/'app/src/main/kotlin/com/music/echo/ui/component/Lyrics.kt';s=p.read_text(encoding='utf-8').replace('durationMs<=0 || last<=0 || last>=durationMs*65/100','durationMs<=0 || last>=durationMs*65/100');p.write_text(s,encoding='utf-8')

print('Prefer timestamped lyrics and recover cached plain provider results.')



import shutil

brand=root/'integrations/original-apps/brand'

for name in ('MochyLyricsRanking.kt','MochyLyricsRankingTest.kt'):

 target=echo/('lyrics/src/test/kotlin/echo/music/iad1tya/lyrics' if name.endswith('Test.kt') else 'lyrics/src/main/kotlin/echo/music/iad1tya/lyrics')

 target.mkdir(parents=True,exist_ok=True);shutil.copy2(brand/name,target/name)

p=echo/'lyrics/src/main/kotlin/echo/music/iad1tya/lyrics/LyricsHelper.kt';s=p.read_text(encoding='utf-8')

a=s.find('  private suspend fun fetchFirstSyncedLyrics(');b=s.find('  private suspend fun fetchLyricsFromProvider(',a)

if a >= 0 and b > a:
 s=s[:a]+'''  private suspend fun fetchFirstSyncedLyrics(mediaMetadata: MediaMetadata): LyricsWithProvider {

    val providers=resolveLyricsProviders()

    val candidates=mutableListOf<MochyLyricsRanking.Candidate>()

    val metadata=listOfNotNull(mediaMetadata.title,mediaMetadata.album?.title).joinToString(" ")

    for(wave in providers.withIndex().toList().chunked(3)) {

      val found=coroutineScope {

        wave.map { indexed -> async(Dispatchers.IO) {

          fetchLyricsFromProvider(indexed.value,mediaMetadata)?.takeIf { it.isNotBlank() && it!=LYRICS_NOT_FOUND }

            ?.let { MochyLyricsRanking.Candidate(indexed.value.name,it,indexed.index) }

        } }.mapNotNull { it.await() }

      }

      candidates.addAll(found)

      val best=kotlinx.coroutines.withContext(Dispatchers.Default) {

        MochyLyricsRanking.choose(candidates,metadata,mediaMetadata.duration)

      }

      if(best!=null) {

        val grade=kotlinx.coroutines.withContext(Dispatchers.Default) { MochyLyricsRanking.grade(best.text,metadata,mediaMetadata.duration) }

        if(grade.timed && grade.coverage && grade.scriptMatch) {

          cache.put(mediaMetadata.id,listOf(LyricsResult(best.provider,best.text)))

          return LyricsWithProvider(best.text,best.provider)

        }

      }

    }

    val best=kotlinx.coroutines.withContext(Dispatchers.Default) { MochyLyricsRanking.choose(candidates,metadata,mediaMetadata.duration) }

      ?:return LyricsWithProvider(LYRICS_NOT_FOUND,"Unknown")

    cache.put(mediaMetadata.id,listOf(LyricsResult(best.provider,best.text)))

    return LyricsWithProvider(best.text,best.provider)

  }



'''+s[b:];p.write_text(s,encoding='utf-8')
else:
 print('Current LyricsHelper uses the newer ranked lookup pipeline; keeping it intact.')



p=echo/'app/src/main/kotlin/com/music/echo/ui/menu/LyricsMenu.kt';s=p.read_text(encoding='utf-8')

if 'mochyQualityLabel' not in s:

 s=s.replace('      itemsIndexed(results) { index, result ->','''      itemsIndexed(results) { index, result ->

        val mochyQualityLabel by androidx.compose.runtime.produceState(initialValue="Checking timing…",result.lyrics) {

          value=kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {

            val grade=echo.music.iad1tya.lyrics.MochyLyricsRanking.grade(result.lyrics,searchMediaMetadata.title,searchMediaMetadata.duration)

            buildList {

              add(if(grade.wordTimed) "Word synced" else if(grade.timed) "Line synced" else "Plain lyrics · no timing")

              if(grade.duet)add("Duet")

              if(grade.background)add("Backing vocals")

            }.joinToString(" · ")

          }

        }

''')

 s=s.replace('                  text = result.providerName,', '                  text = result.providerName + " · " + mochyQualityLabel,')

 s=s.replace('if (result.lyrics.startsWith("[")) {','if (mochyQualityLabel.startsWith("Word synced") || mochyQualityLabel.startsWith("Line synced")) {')

 p.write_text(s,encoding='utf-8')

p=echo/'app/src/main/kotlin/echo/music/iad1tya/ui/screens/settings/AboutScreen.kt'
if p.exists():
 s=p.read_text(encoding='utf-8')
 if 'Lyrics ranking adapted from Mochy' not in s:
  s=s.replace('      HorizontalDivider()', '      Text("Lyrics ranking adapted from Mochy Music by realidkroo (GPL-3.0).", style = MaterialTheme.typography.bodySmall)\n      TextButton(onClick = { uri.openUri("https://github.com/realidkroo/Mochy-Music") }) { Text("Mochy Music · source credits") }\n      HorizontalDivider()')
  p.write_text(s,encoding='utf-8')
