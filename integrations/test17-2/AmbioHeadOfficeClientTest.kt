package com.music.echo

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AmbioHeadOfficeClientTest {
  @Test
  fun telemetryRequiresUserConsentAndAConfiguredEndpoint() {
    assertTrue(shouldSendTelemetry(consentEnabled = true, configuredApiUrl = "https://control.example"))
    assertFalse(shouldSendTelemetry(consentEnabled = false, configuredApiUrl = "https://control.example"))
    assertFalse(shouldSendTelemetry(consentEnabled = true, configuredApiUrl = ""))
  }

  @Test
  fun repeatableAnnouncementsShowAfterDismissalOnNextLaunchButNotTwiceInOneSession() {
    assertTrue(shouldShowRemoteAnnouncement(true, "notice-2:1", "notice-2:1", true, ""))
    assertFalse(shouldShowRemoteAnnouncement(true, "notice-2:1", "notice-2:1", true, "notice-2:1"))
    assertFalse(shouldShowRemoteAnnouncement(true, "notice-2:1", "notice-2:1", false, ""))
    assertFalse(shouldShowRemoteAnnouncement(false, "notice-3", "", true, ""))
  }
}
