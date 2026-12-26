package com.example.engine

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build

data class LauncherCapability(
    val packageName: String,
    val displayName: String,
    val supportsDirectApply: Boolean,
    val note: String,
)

object LauncherApplyHelper {

    private val knownThirdPartyLaunchers = listOf(
        "com.teslacoilsw.launcher" to "Nova Launcher",
        "app.lawnchair" to "Lawnchair",
        "ch.deletescape.lawnchair.plah" to "Lawnchair Legacy",
        "bitpit.launcher" to "Niagara Launcher",
        "ginlemon.flowerfree" to "Smart Launcher",
        "com.actionlauncher.playstore" to "Action Launcher",
        "projekt.launcher" to "Hyperion",
        "com.anddoes.launcher" to "Apex Launcher",
    )

    fun detectCurrentDefaultLauncher(context: Context): LauncherCapability {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.resolveActivity(intent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            }
        } catch (_: Exception) {
            null
        }
        val pkg = resolved?.activityInfo?.packageName.orEmpty()
        val label = try {
            resolved?.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        } ?: pkg.ifBlank { "System Launcher" }

        return when {
            pkg == context.packageName -> LauncherCapability(
                packageName = pkg,
                displayName = "Obsidian Home",
                supportsDirectApply = true,
                note = "1-click instant switching is live for all apps.",
            )
            pkg.contains("sec.android.app.launcher", ignoreCase = true) -> LauncherCapability(
                packageName = pkg,
                displayName = "One UI Home",
                supportsDirectApply = false,
                note = "Samsung locks direct icon swaps. Switch to Obsidian Home for 1-click changes, or export PNGs for Theme Park.",
            )
            knownThirdPartyLaunchers.any { it.first == pkg } -> {
                val friendly = knownThirdPartyLaunchers.first { it.first == pkg }.second
                LauncherCapability(
                    packageName = pkg,
                    displayName = friendly,
                    supportsDirectApply = false,
                    note = "External icon-pack APKs apply in $friendly settings; Obsidian Home switches packs in 1 click directly.",
                )
            }
            else -> LauncherCapability(
                packageName = pkg,
                displayName = label,
                supportsDirectApply = false,
                note = "Android prevents apps from overwriting another launcher's icons. Use Obsidian Home for true 1-click switching.",
            )
        }
    }

    fun isSamsungDevice(): Boolean =
        Build.MANUFACTURER.equals("samsung", ignoreCase = true) ||
            Build.BRAND.equals("samsung", ignoreCase = true)

    fun openThemeParkOrGoodLock(context: Context): Boolean {
        val pm = context.packageManager
        val candidates = listOf(
            "com.samsung.android.themedesigner", // Good Lock Theme Park
            "com.samsung.android.goodlock",      // Good Lock
        )
        for (pkg in candidates) {
            val launch = pm.getLaunchIntentForPackage(pkg)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                return try {
                    context.startActivity(launch)
                    true
                } catch (_: Exception) {
                    false
                }
            }
        }
        return false
    }

    fun openLauncherSettings(context: Context, packageName: String): Boolean {
        val pm = context.packageManager
        val intent = pm.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
