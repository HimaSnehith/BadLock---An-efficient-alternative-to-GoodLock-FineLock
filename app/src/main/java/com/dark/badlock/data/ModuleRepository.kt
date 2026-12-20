package com.dark.badlock.data

import android.content.Context
import android.util.Log
import com.dark.badlock.logic.LaunchHelper
import com.dark.badlock.logic.UpdateChecker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlin.random.Random

class ModuleRepository(
    private val context: Context,
    private val cacheManager: CacheManager,
) {
    fun getCachedState(): ModuleState.Success? = cacheManager.load(context)

    fun clearCache() {
        cacheManager.clear()
    }

    suspend fun loadData(forceRefresh: Boolean = false): ModuleState = withContext(Dispatchers.IO) {
        val packageManager = context.packageManager
        val semaphore = Semaphore(4)
        val oldState = cacheManager.load(context)
        val oldModulesMap = oldState?.modules?.values?.flatten()?.associateBy { it.packageName }.orEmpty()
        val currentTime = System.currentTimeMillis()
        val installedThreshold = 3 * 24 * 60 * 60 * 1000L // 3 days for installed apps

        // Single PackageManager query for all installed packages instead of per-module lookups
        val installedPackages = try {
            packageManager.getInstalledPackages(0).associateBy { it.packageName }
        } catch (e: Exception) {
            Log.e("BadlockLoad", "Failed querying installed packages", e)
            emptyMap()
        }

        try {
            val allModules = coroutineScope {
                GoodLockModules.modules.map { moduleInfo ->
                    async {
                        val pkgInfo = installedPackages[moduleInfo.packageName]
                        val isInstalled = pkgInfo != null
                        val installedVersion = pkgInfo?.versionName
                        val oldModule = oldModulesMap[moduleInfo.packageName]

                        val needsUpdateCheck = isInstalled && (
                            forceRefresh ||
                                oldModule == null ||
                                oldModule.latestVersion == null ||
                                (currentTime - oldModule.lastChecked) > installedThreshold
                            )

                        var versionResult = VersionFetchResult(
                            version = oldModule?.latestVersion,
                            url = oldModule?.latestVersionUrl,
                            variantUrl = oldModule?.latestVariantUrl,
                            minAndroidVersion = oldModule?.minAndroidVersion,
                        )
                        var lastCheckedTime = oldModule?.lastChecked ?: 0L

                        if (isInstalled && needsUpdateCheck) {
                            semaphore.withPermit {
                                Log.d("BadlockLoad", "Checking updates for ${moduleInfo.name} (force=$forceRefresh)")
                                delay(Random.nextLong(40, 120))

                                // RSS feed first (faster, lighter, matches documented behavior); HTML fallback second.
                                var fetched = try {
                                    UpdateChecker.fetchLatestVersionFromRssFeed(moduleInfo.apkMirrorMainPage)
                                } catch (e: Exception) {
                                    Log.w("BadlockFetch", "RSS failed for ${moduleInfo.name}, falling back to HTML", e)
                                    VersionFetchResult()
                                }

                                if (fetched.version == null) {
                                    fetched = UpdateChecker.fetchLatestVersionFromHtmlFallback(moduleInfo.apkMirrorMainPage)
                                }

                                // Only advance lastCheckedTime when we actually got a valid result so failures retry later.
                                if (fetched.version != null) {
                                    versionResult = fetched
                                    lastCheckedTime = System.currentTimeMillis()
                                }
                            }
                        }

                        // Compute launch intent ONCE, and ONLY when installed (fixes double/wasted PM query bug).
                        val launchIntent = if (isInstalled) {
                            LaunchHelper.getBestLaunchIntent(context, moduleInfo.packageName, moduleInfo.name)
                        } else {
                            null
                        }

                        val updateAvailable = UpdateChecker.isUpdateAvailable(installedVersion, versionResult.version)

                        InstalledModule(
                            name = moduleInfo.name,
                            packageName = moduleInfo.packageName,
                            versionName = installedVersion,
                            latestVersion = versionResult.version,
                            latestVersionUrl = versionResult.url,
                            latestVariantUrl = versionResult.variantUrl,
                            minAndroidVersion = versionResult.minAndroidVersion,
                            launchIntent = launchIntent,
                            isInstalled = isInstalled,
                            isUpdateAvailable = updateAvailable,
                            category = moduleInfo.category,
                            apkMirrorMainPage = moduleInfo.apkMirrorMainPage,
                            iconResId = null,
                            lastChecked = lastCheckedTime,
                            description = moduleInfo.description,
                        )
                    }
                }.awaitAll()
            }

            val groupedAndSorted = allModules.groupBy { it.category }
                .mapValues { entry ->
                    entry.value.sortedWith(
                        compareByDescending<InstalledModule> { it.isUpdateAvailable }
                            .thenByDescending { it.isInstalled }
                            .thenBy { it.name },
                    )
                }
            val successState = ModuleState.Success(groupedAndSorted)
            cacheManager.save(successState)
            successState
        } catch (e: Exception) {
            // Preserve previously cached modules instead of replacing a usable screen with an error.
            if (oldState != null) {
                Log.w("BadlockLoad", "Network refresh failed, keeping cached data", e)
                return@withContext oldState
            }
            when (e) {
                is UnknownHostException, is SocketTimeoutException ->
                    ModuleState.Error("Could not connect to server. Please check your internet connection.")
                else -> {
                    Log.e("BadlockLoad", "Unexpected error during data load", e)
                    ModuleState.Error("An unexpected error occurred while loading modules.")
                }
            }
        }
    }
}
