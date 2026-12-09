"""Check that the combined APK actually carries both applications and watch assets."""
import sys
import zipfile
from pathlib import Path

with zipfile.ZipFile(sys.argv[1]) as apk:
    names = apk.namelist()
    manifest = apk.read('AndroidManifest.xml')
    permission = 'android.permission.REQUEST_INSTALL_PACKAGES'
    assert any(permission.encode(encoding) in manifest for encoding in ('utf-8', 'utf-16le')), 'Final APK is missing update installation permission'
    assert 'assets/cacert.pem' in names and b'BEGIN CERTIFICATE' in apk.read('assets/cacert.pem'), 'Missing Watch HTTPS certificate bundle'
    assert len(names) == len(set(names)), 'Duplicate APK entries'
    assert apk.testzip() is None, 'Corrupt APK entry'
    dex = [apk.read(n) for n in names if n.endswith('.dex')]
    for name in (
        b'Lcom/aslns/ambientnoise/CombinedLauncherActivity;',
        b'Lcom/aslns/ambientnoise/AmbientDefaultSettings;',
        b'Lcom/aslns/ambientnoise/AmbientDefaultPreferences;',
        b'Lcom/aslns/ambientnoise/ApplyRingtoneActivity;',
        b'Lcom/aslns/ambientnoise/AmbientUpdateActivity;',
        b'Lcom/aslns/ambientnoise/AmbientUpdatePrompt;',
        b'Lecho/music/iad1tya/MainActivity;',
        b'Lecho/music/iad1tya/ui/component/AmbientPlayShape;',
        b'Lecho/music/iad1tya/playback/AmbientPlaybackNotification;',
        b'Lecho/music/iad1tya/playback/AmbientHeadsetPolicy;',
        b'Lecho/music/iad1tya/utils/RingtoneSourceDownloader;',
        b'Lcom/aslns/ambientnoise/WatchBrowserActivity;',
        b'Lapp/browser/BrowserRoomBridge;',
        b'Lapp/player/resolver/PublicDriveResolver;',
        b'Lcom/aslns/ambientnoise/AmbientInstallResultReceiver;',
        b'Lecho/music/iad1tya/lyrics/MochyLyricsRanking;',
        b'Lecho/music/iad1tya/listentogether/ParticipantControlBridge;',
        b'Lapp/player/resolver/PublicDriveServer;',
        b'Lapp/player/resolver/HlsQuality;',
        b'Lapp/player/resolver/HlsPlaylistServer;',
        b'Lapp/SyncplayActivity;',
        b'Lapp/player/SyncplayMediaSessionService;',
    ):
        assert any(name in data for data in dex), f'Missing class: {name!r}'
    assert any('composeResources/syncplaymobile.shared.generated.resources/' in n for n in names)
    master = (Path(__file__).resolve().parents[2] / 'assets/brand/ambio-logo.png').read_bytes()
    watch_logo = [n for n in names if 'composeResources/' in n and n.endswith('/ambient_logo_v2.png')]
    assert len(watch_logo) == 1 and apk.read(watch_logo[0]) == master, 'Watch logo differs from approved master'
    # AAPT optimizes resource filenames; check the actual approved bytes.
    assert any(apk.read(n) == master for n in names if n.startswith('res/') and n.endswith('.png') and apk.getinfo(n).file_size == len(master)), 'Missing Music logo'
    for session in (b'ambient.music', b'ambient.watch'):
        assert any(session in data for data in dex), f'Missing distinct media session ID: {session!r}'
    for abi in ('arm64-v8a', 'armeabi-v7a', 'x86_64'):
        for library in ('libmpv.so', 'libambient_avcodec.so', 'libavcodec.so', 'libkitecodec_jni.so'):
            candidates = [f'lib/{abi}/{library}']
            if abi == 'armeabi-v7a' and library == 'libavcodec.so':
                candidates.append(f'lib/{abi}/libavcodec_neon.so')
            assert any(n in names for n in candidates), f'Missing native library: {abi}/{library}'
    print('APK integrity, both original activities, watch services/resources, and three native ABIs verified.')
