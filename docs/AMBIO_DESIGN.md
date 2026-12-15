# AMBIO design reference

Reference: [Apple Music UI Kit, Community](https://www.figma.com/design/kkEHkEQ1kEgfqmOpm2TcZM/Apple-Music-UI-Kit--Community-).
Inspected nodes include `1:20527` (music home), `1:20602` (browse list), `1:107404` (track row)
and `1:20738` (now playing).

| Token or pattern | Reference value | Application implementation |
| --- | --- | --- |
| Dark ground | #000000 | `Palette.ambient()` |
| Pink accent | #FF375F | `Palette.ambient()` |
| Player and navigation surface | #222222 | `Palette.ambient()` |
| Secondary text | #EBEBF5 at 60% | `Palette.ambient()` |
| Page title | 34 / 41, bold | `AmbientType.title` |
| Section heading | 22 / 28, bold | `AmbientType.section` |
| Body text | 17 / 22 | `AmbientType.body` |
| Footnote | 13 / 16 | `AmbientType.footnote` |
| Track thumbnail | 48 square | `AmbientTrackRow` |
| Track gutters | 16 | Main list and player |
| Player artwork | Square, prominent | `MusicPlayerPanel` |

The implementation uses Compose and the existing focus-aware drawn controls. The platform sans
font replaces the kit's Apple-specific font. Navigation uses platform-native icon equivalents.
Artwork and blurred player backdrops come from the current track, so the kit's sample albums are
not hardcoded. Android supplies its own status and navigation bars.

Phone navigation is at the bottom. Wider layouts retain a sidebar for future platform releases.
Music controls share the same palette and rounded surfaces, with artwork and playback controls
remaining visually consistent across the player and listening screens.

`AmbientDesignTest` renders the phone navigation and track rows at 360 and 390 dp with normal and
large text. These renders verify shared UI layout, not real-device Android behavior.
