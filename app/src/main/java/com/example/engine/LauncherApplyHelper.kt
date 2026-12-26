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
                note = "One UI Home only accepts icon packs through Good Lock → Theme Park. Obsidian now registers as a Smoked Glass icon pack for Theme Park, or you can switch to Obsidian Home for instant 1-click swaps.",
            )
            knownThirdPartyLaunchers.any { it.first == pkg } -> {
                val friendly = knownThirdPartyLaunchers.first { it.first == pkg }.second
                LauncherCapability(
                    packageName = pkg,
                    displayName = friendly,
                    supportsDirectApply = false,
                    note = "Open $friendly settings → Look & feel → Icon style → Obsidian. Or use Obsidian Home for instant 1-click pack switching.",
                )
            }
            else -> LauncherCapability(
                packageName = pkg,
                displayName = label,
                supportsDirectApply = false,
                note = "Select Obsidian inside your launcher's icon pack settings (supports ADW/Nova format), or use Obsidian Home for instant 1-click switching.",
            )
        }
    }

    fun isSamsungDevice(): Boolean =
        Build.MANUFACTURER.equals("samsung", ignoreCase = true) ||
            Build.BRAND.equals("samsung", ignoreCase = true)

    fun isThemeParkOrGoodLockInstalled(context: Context): Boolean {
        val pm = context.packageManager
        return try {
            pm.getLaunchIntentForPackage("com.samsung.android.themedesigner") != null ||
                pm.getLaunchIntentForPackage("com.samsung.android.goodlock") != null
        } catch (_: Exception) {
            false
        }
    }

    fun openThemeParkOrGoodLock(context: Context): Boolean {
        val pm = context.packageManager
        val candidates = listOf(
            "com.samsung.android.themedesigner", // Good Lock Theme Park
            "com.samsung.android.goodlock",      // Good Lock
        )
        for (pkg in candidates) {
            val launch = try { pm.getLaunchIntentForPackage(pkg) } catch (_: Exception) { null }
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

    fun openThemeParkInStore(context: Context): Boolean {
        val uris = listOf(
            "samsungapps://ProductDetail/com.samsung.android.themedesigner",
            "samsungapps://ProductDetail/com.samsung.android.goodlock",
            "https://galaxystore.samsung.com/detail/com.samsung.android.goodlock",
        )
        for (raw in uris) {
            try {
                val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(raw)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                return true
            } catch (_: Exception) {
                // Try next fallback URI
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
