package com.music.echo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InstalledAppVersionTest {
  @Test fun manifestVersionOverridesStaleBuildConfig() {
    assertEquals(InstalledAppVersion("5.0.5", 310),selectInstalledAppVersion("5.0.5",310,"1.0.1",301))
  }

  @Test fun invalidManifestValuesUseBuildConfigFallback() {
    assertEquals(InstalledAppVersion("1.0.1",301),selectInstalledAppVersion(null,0,"1.0.1",301))
    assertEquals(InstalledAppVersion("5.0.5",301),selectInstalledAppVersion("5.0.5",0,"1.0.1",301))
  }

  @Test fun currentManifestBuildIsNotLockedByAnOlderMinimumFloor() {
    assertFalse(requiresUpdateLock(310,306,setOf(301,302,305)))
    assertTrue(requiresUpdateLock(301,306,setOf(301,302,305)))
    assertTrue(requiresUpdateLock(310,306,setOf(310)))
  }

  @Test fun newPackageRequiresFreshInstallInsteadOfInPlaceUpdate() {
    assertTrue(requiresFreshInstall("com.aslns.ambientnoise", "com.aslns.ambio.music"))
    assertFalse(requiresFreshInstall("com.aslns.ambio.music", "com.aslns.ambio.music"))
    assertFalse(requiresFreshInstall("com.aslns.ambientnoise", ""))
  }
}
