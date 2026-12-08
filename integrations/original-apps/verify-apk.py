"""Check that the combined APK actually carries both applications and watch assets."""
import sys
import zipfile

with zipfile.ZipFile(sys.argv[1]) as apk:
    names = apk.namelist()
    assert len(names) == len(set(names)), 'Duplicate APK entries'
    assert apk.testzip() is None, 'Corrupt APK entry'
    dex = [apk.read(n) for n in names if n.endswith('.dex')]
    for name in (
        b'Lcom/aslns/ambientnoise/CombinedLauncherActivity;',
        b'Lecho/music/iad1tya/MainActivity;',
        b'Lecho/music/iad1tya/ui/component/AmbientPlayShape;',
        b'Lapp/SyncplayActivity;',
        b'Lapp/player/SyncplayMediaSessionService;',
    ):
        assert any(name in data for data in dex), f'Missing class: {name!r}'
    assert any('composeResources/syncplaymobile.shared.generated.resources/' in n for n in names)
    for session in (b'ambient.music', b'ambient.watch'):
        assert any(session in data for data in dex), f'Missing distinct media session ID: {session!r}'
    for abi in ('arm64-v8a', 'armeabi-v7a', 'x86_64'):
        for library in ('libmpv.so', 'libambient_avcodec.so', 'libavcodec.so', 'libkitecodec_jni.so'):
            candidates = [f'lib/{abi}/{library}']
            if abi == 'armeabi-v7a' and library == 'libavcodec.so':
                candidates.append(f'lib/{abi}/libavcodec_neon.so')
            assert any(n in names for n in candidates), f'Missing native library: {abi}/{library}'
    print('APK integrity, both original activities, watch services/resources, and three native ABIs verified.')
