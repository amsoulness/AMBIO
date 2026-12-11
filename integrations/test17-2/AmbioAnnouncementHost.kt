package com.music.echo

import android.content.Intent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.activity.compose.BackHandler
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import echo.music.iad1tya.BuildConfig
import echo.music.iad1tya.ui.musicdesign.AnimeArt
import org.json.JSONObject
import echo.music.iad1tya.LocalPlayerConnection

/** Native, inset-safe receiver for public announcements and version controls. */
@Composable
fun AmbioAnnouncementHost() {
  val context = LocalContext.current
  val announcement by AmbioHeadOfficeClient.announcement.collectAsState()
  val config by AmbioHeadOfficeClient.remoteConfig.collectAsState()
  val prefs = remember(context) { context.getSharedPreferences("ambio_public_announcements", 0) }
  var dismissedId by remember { mutableStateOf(prefs.getString("dismissed_id", "").orEmpty()) }
  var sessionDismissedId by remember { mutableStateOf("") }
  val required = config?.optInt("minimumVersionCode", 0) ?: 0
  val recommended = config?.optInt("recommendedVersionCode", 0) ?: 0
  val maintenanceTargets = config?.optJSONArray("maintenanceVersionCodes")
  val maintenance = config?.optBoolean("maintenance") == true &&
    (maintenanceTargets == null || maintenanceTargets.length() == 0 || (0 until maintenanceTargets.length()).any { maintenanceTargets.optInt(it, -1) == BuildConfig.VERSION_CODE })
  val forceMode = config?.optString("forceUpdateMode", "off") ?: "off"
  val blocked = config?.optJSONArray("blockedVersions")?.let { values ->
    (0 until values.length()).any { values.optInt(it, -1) == BuildConfig.VERSION_CODE }
  } == true
  val retired = blocked || required > BuildConfig.VERSION_CODE
  val hardBlock = retired && (blocked || forceMode == "hard")
  val lockScreen = maintenance || hardBlock
  val playerConnection = LocalPlayerConnection.current
  BackHandler(enabled = lockScreen) { }
  LaunchedEffect(lockScreen) { if (lockScreen) playerConnection?.player?.pause() }
  val updateUrl = config?.optString("updateUrl")?.takeIf { it.startsWith("https://") }
    ?: "https://github.com/amsoulness/AMBIO/releases"
  val item = when {
    retired -> JSONObject().put("id", "required-update-$required-${BuildConfig.VERSION_CODE}")
      .put("title", "Update Required · അപ്‌ഡേറ്റ് ആവശ്യമാണ്")
      .put("body", config?.optString("shutdownMessage")?.takeIf { it.isNotBlank() }
        ?: "This version of AMBIO is no longer supported. Please update to the latest build to continue using the app.\nAMBIO-യുടെ ഈ പതിപ്പ് ഇപ്പോൾ പിന്തുണയ്ക്കുന്നില്ല. ആപ്പ് തുടർന്നും ഉപയോഗിക്കാൻ പുതിയ അപ്‌ഡേറ്റ് ഇൻസ്റ്റാൾ ചെയ്യുക.")
      .put("severity", "Update").put("url", updateUrl).put("actionLabel", "Update AMBIO")
      .put("version", config?.optString("targetVersion", "").orEmpty()).put("dismissible", !hardBlock)
    maintenance -> JSONObject().put("id", "remote-maintenance-${config?.optInt("revision", 0)}")
      .put("title", "Under Maintenance · അറ്റകുറ്റപ്പണി നടക്കുന്നു")
      .put("body", listOfNotNull(
        config?.optString("maintenanceMessage")?.takeIf { it.isNotBlank() } ?: "AMBIO is currently under maintenance and temporarily locked while we push fixes and upgrades. Please check back shortly.\nഅറ്റകുറ്റപ്പണികൾ നടക്കുന്നതിനാൽ AMBIO താൽക്കാലികമായി ലോക്ക് ചെയ്തിരിക്കുന്നു. ദയവായി അൽപ്പസമയത്തിനു ശേഷം വീണ്ടും ശ്രമിക്കുക.",
        config?.optString("maintenanceEta")?.takeIf { it.isNotBlank() }?.let { "Status: $it" }
      ).joinToString("\n\n")).put("severity", "Maintenance").put("dismissible", false)
    announcement != null -> announcement
    recommended > BuildConfig.VERSION_CODE -> JSONObject().put("id", "recommended-update-$recommended")
      .put("title", "AMBIO update available").put("body", "A newer AMBIO build is recommended.")
      .put("severity", "Update").put("url", updateUrl).put("actionLabel", "Update AMBIO")
      .put("version", config?.optString("targetVersion", "").orEmpty()).put("dismissible", true)
    else -> null
  } ?: return
  val id = item.optString("id") + ":" + item.optString("revision", item.optString("title") + item.optString("body"))
  val showEveryTime = item.optBoolean("showEveryTime", false)
  if (!lockScreen && !shouldShowRemoteAnnouncement(
      active = item.optBoolean("enabled", item.optBoolean("active", true)),
      id = id,
      lastDismissedId = dismissedId,
      showEveryTime = showEveryTime,
      sessionDismissedId = sessionDismissedId,
    )) return
  val dismissible = item.optBoolean("dismissible", true) && !hardBlock
  val dismiss: () -> Unit = {
    if (showEveryTime) sessionDismissedId = id
    else { dismissedId = id; prefs.edit().putString("dismissed_id", id).apply() }
  }
  val transition = rememberInfiniteTransition(label = "announcement-pulse")
  val pulse by transition.animateFloat(
    initialValue = .78f, targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), repeatMode = androidx.compose.animation.core.RepeatMode.Reverse),
    label = "announcement-pulse-alpha"
  )

  Dialog(
    onDismissRequest = { if (dismissible) dismiss() },
    properties = DialogProperties(dismissOnBackPress = dismissible, dismissOnClickOutside = dismissible, usePlatformDefaultWidth = false)
  ) {
    Column(
      (if (lockScreen) Modifier.fillMaxSize() else Modifier.fillMaxWidth().padding(horizontal = 20.dp)).imePadding()
        .clip(RoundedCornerShape(28.dp))
        .background(Brush.linearGradient(listOf(Color(0xF52D2042), Color(0xF713111B), Color(0xF51B1925))))
        .padding(18.dp).verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Box(Modifier.fillMaxWidth().height(112.dp)) {
        AnimeArt(if (item.optString("severity").equals("Update", true)) "update" else "peek", Modifier.fillMaxSize())
        Box(Modifier.align(Alignment.TopStart).clip(CircleShape).background(Color(0xBB120F1C)).padding(horizontal = 10.dp, vertical = 6.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Box(Modifier.size(7.dp).graphicsLayer { alpha = pulse }.clip(CircleShape).background(Color(0xFFFFC66D)))
            Text("AMBIO  ·  ${item.optString("severity", "Info")}", color = Color(0xFFF4D99C), style = MaterialTheme.typography.labelMedium)
          }
        }
      }
      Text(item.optString("title"), color = Color.White, style = MaterialTheme.typography.titleLarge)
      Text(item.optString("body"), color = Color(0xFFE7E0EF), style = MaterialTheme.typography.bodyMedium)
      val targetVersion = item.optString("version")
      if (targetVersion.isNotBlank() && targetVersion != "null") {
        Text("${BuildConfig.VERSION_NAME}  →  $targetVersion", color = Color(0xFFCDAEFF), style = MaterialTheme.typography.labelLarge)
      }
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
        if (dismissible && !lockScreen) TextButton(onClick = dismiss) { Text("${item.optString("dismissLabel", "Dismiss")}") }
        val link = item.optString("url")
        val isUpdate = item.optString("severity").equals("Update", true)
        val actionLabel = item.optString("actionLabel", if (isUpdate) "Download & install" else "Open")
        if (isUpdate || link.startsWith("https://")) {
          Button(onClick = {
            if (isUpdate) {
              runCatching { context.startActivity(Intent(context, com.aslns.ambientnoise.AmbientUpdateActivity::class.java).putExtra("download_now", true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            } else {
              runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(link)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            }
          }) { Text(actionLabel) }
        }
      }
    }
  }
}
