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
import echo.music.iad1tya.ui.musicdesign.AnimeArt
import org.json.JSONObject
import echo.music.iad1tya.LocalPlayerConnection

/** Native, inset-safe receiver for public announcements and version controls. */
@Composable
fun AmbioAnnouncementHost() {
  val context = LocalContext.current
  val installed = remember(context) { context.installedAppVersion() }
  val config by AmbioHeadOfficeClient.remoteConfig.collectAsState()
  val prefs = remember(context) { context.getSharedPreferences("ambio_public_announcements", 0) }
  fun dismissedIds(): Set<String> = prefs.getStringSet("dismissed_ids", emptySet()).orEmpty() +
    listOfNotNull(prefs.getString("dismissed_id", null)?.substringBefore(':'))
  var dismissed by remember(prefs) { mutableStateOf(dismissedIds()) }
  DisposableEffect(prefs) {
    val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> dismissed = dismissedIds() }
    prefs.registerOnSharedPreferenceChangeListener(listener)
    dismissed = dismissedIds()
    onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
  }
  val announcement = config?.optJSONArray("announcements")?.let { values ->
    (0 until values.length()).mapNotNull { values.optJSONObject(it) }.firstOrNull { row ->
      shouldShowRemoteAnnouncement(row.optBoolean("enabled",row.optBoolean("active")),row.optString("id"),
        dismissed,if (row.optString("severity")=="Update") row.optInt("targetVersionCode") else 0,installed.code)
    }
  }
  val required = config?.optInt("minimumVersionCode", 0) ?: 0
  val targetApplicationId = config?.optString("targetApplicationId").orEmpty()
  val freshInstallRequired = requiresFreshInstall(context.packageName, targetApplicationId)
  val recommended = config?.optInt("recommendedVersionCode", 0) ?: 0
  val maintenanceTargets = config?.optJSONArray("maintenanceVersionCodes")
  val maintenance = config?.optBoolean("maintenance") == true &&
    (maintenanceTargets == null || maintenanceTargets.length() == 0 || (0 until maintenanceTargets.length()).any { maintenanceTargets.optInt(it, -1) == installed.code })
  val forceMode = config?.optString("forceUpdateMode", "off") ?: "off"
  val blockedVersions = config?.optJSONArray("blockedVersions")?.let { values ->
    (0 until values.length()).mapNotNull { values.optInt(it, -1).takeIf { code -> code >= 0 } }.toSet()
  }.orEmpty()
  val blocked = installed.code in blockedVersions
  val retired = requiresUpdateLock(installed.code, required, blockedVersions)
  val hardBlock = freshInstallRequired || (retired && (blocked || forceMode == "hard"))
  val lockScreen = maintenance || hardBlock
  val playerConnection = LocalPlayerConnection.current
  BackHandler(enabled = lockScreen) { }
  LaunchedEffect(lockScreen) { if (lockScreen) playerConnection?.player?.pause() }
  val updateUrl = config?.optString("updateUrl")?.takeIf { it.startsWith("https://") }
    ?: "https://github.com/amsoulness/AMBIO/releases"
  val item = when {
    freshInstallRequired || retired -> JSONObject().put("id", "required-update-$required-${installed.code}")
      .put("title", "Update Required · അപ്‌ഡേറ്റ് ആവശ്യമാണ്")
      .put("body", config?.optString("shutdownMessage")?.takeIf { it.isNotBlank() }
        ?: "This version of AMBIO is no longer supported. Install the new AMBIO Music app to continue.\nAMBIO-യുടെ ഈ പതിപ്പ് പിന്തുണയ്ക്കുന്നില്ല. തുടരാൻ പുതിയ AMBIO Music ആപ്പ് ഇൻസ്റ്റാൾ ചെയ്യുക.")
      .put("severity", if (freshInstallRequired) "Critical" else "Update").put("url", updateUrl)
      .put("actionLabel", if (freshInstallRequired) "Get AMBIO Music" else "Update AMBIO")
      .put("version", config?.optString("targetVersion", "").orEmpty()).put("dismissible", !hardBlock)
    maintenance -> JSONObject().put("id", "remote-maintenance-${config?.optInt("revision", 0)}")
      .put("title", config?.optString("maintenanceHeadline")?.takeIf { it.isNotBlank() } ?: "Under Maintenance · അറ്റകുറ്റപ്പണി നടക്കുന്നു")
      .put("body", listOfNotNull(
        config?.optString("maintenanceMessage")?.takeIf { it.isNotBlank() } ?: "AMBIO is currently under maintenance and temporarily locked while we push fixes and upgrades. Please check back shortly.\nഅറ്റകുറ്റപ്പണികൾ നടക്കുന്നതിനാൽ AMBIO താൽക്കാലികമായി ലോക്ക് ചെയ്തിരിക്കുന്നു. ദയവായി അൽപ്പസമയത്തിനു ശേഷം വീണ്ടും ശ്രമിക്കുക.",
        config?.optString("maintenanceEta")?.takeIf { it.isNotBlank() }?.let { "Status: $it" }
      ).joinToString("\n\n")).put("severity", "Maintenance").put("dismissible", false)
    announcement != null -> announcement
    recommended > installed.code -> JSONObject().put("id", "recommended-update-$recommended")
      .put("title", "AMBIO update available").put("body", "A newer AMBIO build is recommended.")
      .put("severity", "Update").put("url", updateUrl).put("actionLabel", "Update AMBIO")
      .put("version", config?.optString("targetVersion", "").orEmpty()).put("dismissible", true)
    else -> null
  } ?: return
  val id = item.optString("id")
  if (!lockScreen && id in dismissed) return
  val dismissible = item.optBoolean("dismissible", true) && !lockScreen
  val dismiss: () -> Unit = {
    synchronized(prefs) {
      dismissed = dismissedIds() + id
      prefs.edit().putStringSet("dismissed_ids", dismissed).apply()
    }
  }
  val severity = item.optString("severity")
  val accent = when (severity) {
    "Warning" -> Color(0xFFFFBE59)
    "Critical" -> Color(0xFFFF586E)
    "Update" -> Color(0xFF69DECD)
    "Maintenance" -> Color(0xFF83ABFF)
    else -> Color(0xFFCDAEFF)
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
      if (severity == "Maintenance") {
        Spacer(Modifier.height(48.dp))
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = accent)
        Text("SERVICE STATUS", color = accent, style = MaterialTheme.typography.labelLarge)
        OutlinedButton(onClick = { AmbioHeadOfficeClient.refresh(context) }) { Text("Refresh status") }
      }
      when (severity) {
        "Critical" -> Column(Modifier.fillMaxWidth().background(accent.copy(alpha=.2f)).padding(14.dp)) {
          Text("!   Critical notice",color=accent,style=MaterialTheme.typography.titleMedium)
          HorizontalDivider(Modifier.fillMaxWidth().graphicsLayer { alpha=pulse },color=accent)
        }
        "Warning" -> Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
          Box(Modifier.width(4.dp).height(44.dp).graphicsLayer { alpha=pulse }.background(accent))
          Text("△   Service warning",color=accent,style=MaterialTheme.typography.titleMedium)
        }
        "Update" -> Box(Modifier.fillMaxWidth().height(112.dp)) {
          AnimeArt("update",Modifier.fillMaxSize())
          Text("↓   Software update",Modifier.align(Alignment.BottomStart).background(Color.Black.copy(alpha=.8f)).padding(8.dp),color=accent)
        }
        "Maintenance" -> Spacer(Modifier.height(18.dp))
        else -> Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
          AnimeArt("peek",Modifier.size(64.dp).clip(CircleShape))
          Text("From AMBIO",color=accent,style=MaterialTheme.typography.labelLarge)
        }
      }
      Text(item.optString("title"), color = Color.White, style = MaterialTheme.typography.titleLarge)
      Text(item.optString("body"), color = Color(0xFFE7E0EF), style = MaterialTheme.typography.bodyMedium)
      val targetVersion = item.optString("version")
      if (targetVersion.isNotBlank() && targetVersion != "null") {
        Text("${installed.name}  →  $targetVersion", color = Color(0xFFCDAEFF), style = MaterialTheme.typography.labelLarge)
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

internal fun requiresFreshInstall(currentApplicationId: String, targetApplicationId: String): Boolean =
  targetApplicationId.isNotBlank() && currentApplicationId != targetApplicationId
