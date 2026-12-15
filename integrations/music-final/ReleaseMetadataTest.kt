package echo.music.iad1tya.ui.musicdesign

import org.junit.Assert.assertEquals
import org.junit.Test

class ReleaseMetadataTest {
    @Test fun parsesCanonicalAndLegacyReleaseCodeLabels() {
        assertEquals(310L, releaseVersionCode("Version code: 310"))
        assertEquals(307L, releaseVersionCode("versionCode: 307"))
    }

    @Test fun rejectsUnrelatedOrMalformedReleaseCodeLabels() {
        assertEquals(null, releaseVersionCode("Latest build is 307"))
        assertEquals(null, releaseVersionCode("version code: nope"))
    }
}
