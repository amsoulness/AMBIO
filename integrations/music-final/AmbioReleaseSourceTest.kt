package echo.music.iad1tya.ui.musicdesign

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AmbioReleaseSourceTest {
  @Test fun normalizesVersionAndKeepsBuildAndReleaseAssets() {
    val value = AmbioReleaseSource.normalizeFeed(JSONObject()
      .put("versionName", "v5.0.8")
      .put("versionCode", 313)
      .put("downloadUrl", "https://github.com/amsoulness/AMBIO/releases/download/v5.0.8/AMBIO-v5.0.8.apk")
      .put("sha256", "a".repeat(64)))
    assertEquals("5.0.8", value.getString("versionName"))
    assertEquals(313, value.getInt("versionCode"))
    assertTrue(AmbioUpdatePolicy.isMainApk(value.getString("downloadUrl")))
  }

  @Test fun releaseNotesAcceptBothVersionCodeStyles() {
    assertEquals(313L, AmbioReleaseSource.releaseVersionCode("Version code: 313"))
    assertEquals(313L, AmbioReleaseSource.releaseVersionCode("versionCode: 313"))
  }

  @Test fun choosesNewestValidCandidateAcrossStaleFeedAndServerMetadata() {
    val staleFeed = JSONObject().put("versionName", "5.0.7").put("versionCode", 312)
    val server = JSONObject().put("versionName", "v5.0.8").put("versionCode", 313)
    assertEquals("v5.0.8", AmbioReleaseSource.newest(listOf(staleFeed, server))?.getString("versionName"))
  }

  @Test fun packageIdentitySeparatesLegacyBridgeFromFreshOfficialApp() {
    val legacy = JSONObject().put("versionName", "5.0.8").put("versionCode", 313)
      .put("applicationId", "com.aslns.ambientnoise")
    val fresh = JSONObject().put("versionName", "1.0.0").put("versionCode", 1)
      .put("applicationId", "com.aslns.ambio.music")
    assertEquals("5.0.8", AmbioReleaseSource.newestForApplication(listOf(legacy, fresh), "com.aslns.ambientnoise")?.getString("versionName"))
    assertEquals("1.0.0", AmbioReleaseSource.newestForApplication(listOf(legacy, fresh), "com.aslns.ambio.music")?.getString("versionName"))
  }
}
