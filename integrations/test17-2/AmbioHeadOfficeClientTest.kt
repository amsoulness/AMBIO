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
}
