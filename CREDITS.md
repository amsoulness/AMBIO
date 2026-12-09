# Credits

## Mochy Music lyrics

Lyric feature-ranking weights and staged provider-search approach adapted from Mochy Music by realidkroo: https://github.com/realidkroo/Mochy-Music, commit aeda25a089012898f557cb96e4de8412e58dde86. Licensed GPL-3.0; see LICENSES/Mochy-Music-GPL-3.0.txt. Mochy credits ViviMusic and Metrolist as its foundations. AMBIO adaptation uses its existing provider/parser interfaces and adds timeline-coverage validation. This is a focused lyrics integration, not a replacement of AMBIO with Mochy or a port of its entire module/pack system.

Test 15 additionally ports the lyric parser/model, GlowLine renderer and rendering helpers, language-aware candidate selector, audio fingerprint/vocal alignment code, reading utilities, translation job management and API adapters from the pinned Mochy Music revision. The pinned source remains under upstream/mochy-music and adapted files retain attribution headers. AMBIO bridges its existing player/database/providers; the complete Mochy module/pack runtime is not embedded.
