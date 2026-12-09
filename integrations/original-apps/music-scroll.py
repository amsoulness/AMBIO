"""Request appropriately sized community thumbnails rather than full cover images."""
from pathlib import Path

root = Path(__file__).resolve().parents[2]
path = root / '.ambient-build/echo/app/src/main/kotlin/com/music/echo/ui/screens/HomeScreen.kt'
source = path.read_text(encoding='utf-8')
start = source.index('fun CommunityPlaylistCard(')
end = source.index('\n@Composable', start)
card = source[start:end]
count = card.count('resize(544, 544)')
if count not in (0, 5):
    raise RuntimeError(f'Community thumbnail layout changed: {count}')
card = card.replace('resize(544, 544)', 'resize(192, 192)')
if card.count('resize(192, 192)') != 5:
    raise RuntimeError('Expected five small community thumbnails')
path.write_text(source[:start] + card + source[end:], encoding='utf-8')
print('Music community thumbnail requests sized to 192 px for 50–56 dp cells.')
