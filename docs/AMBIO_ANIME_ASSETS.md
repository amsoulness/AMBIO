# AMBIO Music anime artwork

These are the six images supplied by the creator, not generated placeholders. The source PNG filenames and SHA-256 hashes are recorded in [asset-manifest.json](../integrations/music-final/asset-manifest.json). WebP files are versioned in `integrations/music-final/assets/` and copied only into the generated Music module's `res/drawable-nodpi/`.

| WebP | Bytes | Dimensions | Alpha |
| --- | ---: | --- | --- |
| `ambio_anime_chibi.webp` | 68,610 | 640 × 640 | Preserved |
| `ambio_anime_creator_banner.webp` | 51,398 | 1200 × 675 | Opaque banner |
| `ambio_anime_empty.webp` | 56,102 | 640 × 640 | Preserved |
| `ambio_anime_hero.webp` | 51,974 | 1200 × 675 | Opaque banner |
| `ambio_anime_peek.webp` | 43,070 | 640 × 427 | Preserved |
| `ambio_anime_update.webp` | 120,050 | 640 × 640 | Preserved |

**Total: 391,204 bytes.** Stickers are at most 640 pixels; banners are 1200 pixels wide. Alpha is retained for peek, update, empty and chibi.

## Controls and placements

Music Settings → Appearance → Anime Theme offers Off, Subtle and Everywhere (default), Obsidian Neon, Sakura Glass and Midnight Cyber. An optional 0.10-alpha watermark is available for Lyrics and Settings. Home/Settings and Creator Hub use banners; notices and dialogs use peek/update artwork; queue, search and missing-lyrics states use empty artwork; foreground feedback pills use a downsampled chibi.

Custom character/banner selection uses Android Photo Picker, decodes off the main thread, caps both dimensions at 1440 pixels and stores a private WebP. Restore bundled artwork removes the preference. Built-in images use Coil requests with explicit bounds; the native feedback badge uses one cached small bitmap decoded by a worker thread.

No icon pack, image-generation runtime or new native dependency is required. High-refresh performance must be measured on an actual device; the build does not assert guaranteed 120 Hz on every phone.
