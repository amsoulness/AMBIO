"""Verify the integrity and expected contents of the AMBIO Music APK."""
import sys
import zipfile
from pathlib import Path

with zipfile.ZipFile(sys.argv[1]) as apk:
    names = apk.namelist()
    manifest = apk.read('AndroidManifest.xml')
    permission = 'android.permission.REQUEST_INSTALL_PACKAGES'
    assert any(permission.encode(encoding) in manifest for encoding in ('utf-8', 'utf-16le')), 'Final APK is missing update installation permission'
    assert len(names) == len(set(names)), 'Duplicate APK entries'
    assert apk.testzip() is None, 'Corrupt APK entry'
    dex = [apk.read(n) for n in names if n.endswith('.dex')]
    watch_signatures = (
        b'Lapp/SyncplayActivity;', b'Lapp/SyncplayViewmodel;',
        b'Lapp/server/SyncplayServerService;', b'WatchBrowserActivity',
        b'watchTogetherEnabled', b'inWatchRoom', b'watchRoomKey', b'watch_together',
    )
    for signature in watch_signatures:
        assert not any(signature in data for data in dex), f'Retired Watch Together runtime remains: {signature!r}'
    watch_assets = [n for n in names if any(term in n.lower() for term in ('syncplay', 'synkplay', 'watch_together'))]
    assert not watch_assets, f'Retired Watch Together assets remain: {watch_assets[:5]}'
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
        b'Lcom/aslns/ambientnoise/AmbientInstallResultReceiver;',
        b'Lecho/music/iad1tya/lyrics/MochyLyricsRanking;',
        b'Lecho/music/iad1tya/listentogether/ParticipantControlBridge;',
    ):
        assert any(name in data for data in dex), f'Missing class: {name!r}'
    assert any(b'VideoFrameProgressWatchdog' in data for data in dex), 'Missing native video-frame stall recovery'
    master = (Path(__file__).resolve().parents[2] / 'assets/brand/ambio-logo.png').read_bytes()
    # AAPT optimizes resource filenames; check the actual approved bytes.
    assert any(apk.read(n) == master for n in names if n.startswith('res/') and n.endswith('.png') and apk.getinfo(n).file_size == len(master)), 'Missing Music logo'
    assert any(b'ambient.music' in data for data in dex), 'Missing Music media session ID'
    for abi in ('arm64-v8a', 'armeabi-v7a'):
        candidates = [f'lib/{abi}/libavcodec.so']
        if abi == 'armeabi-v7a':
            candidates.append(f'lib/{abi}/libavcodec_neon.so')
        assert any(n in names for n in candidates), f'Missing Music decoder library: {abi}/libavcodec.so'
    print('Music APK integrity verified.')
