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
  fun previouslyDismissedIdsAndInstalledUpdateTargetsStayHidden() {
    val saved = setOf("notice-1", "notice-2")
    assertFalse(shouldShowRemoteAnnouncement(true, "notice-1", saved, 0, 300))
    assertFalse(shouldShowRemoteAnnouncement(true, "notice-3", saved, 300, 300))
    assertFalse(shouldShowRemoteAnnouncement(false, "notice-3", saved, 301, 300))
    assertTrue(shouldShowRemoteAnnouncement(true, "notice-3", saved, 301, 300))
  }
}
