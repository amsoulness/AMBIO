package com.music.echo

import android.content.Context
import android.os.Build
import echo.music.iad1tya.BuildConfig

/** Read version identity from the installed package manifest, not stale inlined BuildConfig values. */
data class InstalledAppVersion(val name: String, val code: Int)

internal fun selectInstalledAppVersion(name: String?, code: Long, fallbackName: String, fallbackCode: Int): InstalledAppVersion =
  InstalledAppVersion(
    name = name?.takeIf(String::isNotBlank) ?: fallbackName,
    code = code.takeIf { it in 1..Int.MAX_VALUE.toLong() }?.toInt() ?: fallbackCode,
  )

internal fun requiresUpdateLock(installedCode: Int, minimumCode: Int, blockedCodes: Set<Int>): Boolean =
  installedCode in blockedCodes || (minimumCode > 0 && installedCode < minimumCode)

@Suppress("DEPRECATION")
fun Context.installedAppVersion(): InstalledAppVersion = runCatching {
  val info = packageManager.getPackageInfo(packageName, 0)
  selectInstalledAppVersion(info.versionName,if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong(),BuildConfig.VERSION_NAME,BuildConfig.VERSION_CODE)
}.getOrElse { InstalledAppVersion(BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE) }
