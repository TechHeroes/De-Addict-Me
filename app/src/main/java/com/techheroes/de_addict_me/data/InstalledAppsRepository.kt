package com.techheroes.de_addict_me.data

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import com.techheroes.de_addict_me.domain.model.BlockedApp
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Reads the list of installed apps so the App Picker can show them.
 * Filters out the launcher's own pre-installed system apps that the user
 * cannot meaningfully "block" (we still include browsers etc. — they have launchers).
 */
@Singleton
class InstalledAppsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    suspend fun loadUserVisibleApps(selected: Set<String>): List<BlockedApp> =
        withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val launchableIntent = android.content.Intent(android.content.Intent.ACTION_MAIN)
                .addCategory(android.content.Intent.CATEGORY_LAUNCHER)

            val resolved = pm.queryIntentActivities(launchableIntent, 0)
            resolved
                .asSequence()
                .map { it.activityInfo.applicationInfo }
                .distinctBy { it.packageName }
                .filter { it.packageName != context.packageName } // don't let user block ourselves
                .map { info ->
                    BlockedApp(
                        packageName = info.packageName,
                        label = pm.getApplicationLabel(info).toString(),
                        icon = runCatching { pm.getApplicationIcon(info) }.getOrNull(),
                        isSystemApp = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                        isSelected = info.packageName in selected,
                    )
                }
                .sortedBy { it.label.lowercase() }
                .toList()
        }
}
