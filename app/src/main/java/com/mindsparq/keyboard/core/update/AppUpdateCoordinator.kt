package com.mindsparq.keyboard.core.update

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.mindsparq.keyboard.BuildConfig
import com.mindsparq.keyboard.core.data.DeveloperInfo
import com.mindsparq.keyboard.core.data.KeyboardPreferencesRepository
import com.mindsparq.keyboard.core.di.AppContainer
import com.google.android.gms.tasks.Task
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

enum class UpdateSource(val id: String, val label: String) {
    NONE("none", "Up to date"),
    PLAY_STORE("play_store", "Google Play Store"),
    GITHUB_RELEASE("github_release", "GitHub Releases"),
    WEBSITE_MANIFEST("website_manifest", "MindSparQ Official")
}

data class UpdateCheckOutcome(
    val checkedOnline: Boolean,
    val updateAvailable: Boolean,
    val statusMessage: String,
    val availableVersionName: String = "",
    val availableVersionCode: Int = 0,
    val releaseNotes: String = "",
    val storeUrl: String = "",
    val source: UpdateSource = UpdateSource.NONE
)

/**
 * Reactive online auto-update coordinator combining:
 * 1. Google Play In-App Updates API (`AppUpdateManager`) for Play Store installs.
 * 2. Official GitHub Releases API (`releases/latest`) for direct / GitHub builds.
 * 3. Read-only HTTPS version manifest fallback on `mindsparqeducation.com.np`.
 *
 * Strictly read-only metadata checks — zero silent APK sideloading or dynamic code loading.
 */
class AppUpdateCoordinator(
    private val appContext: Context,
    private val preferences: KeyboardPreferencesRepository
) {
    private val checkMutex = Mutex()

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(7, TimeUnit.SECONDS)
            .readTimeout(7, TimeUnit.SECONDS)
            .callTimeout(10, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
    }

    val appUpdateManager: AppUpdateManager by lazy {
        AppUpdateManagerFactory.create(appContext)
    }

    fun schedulePeriodic24HourCheck() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val periodicRequest = PeriodicWorkRequestBuilder<AppUpdateCheckWorker>(
            UPDATE_INTERVAL_HOURS,
            TimeUnit.HOURS
        )
            .setConstraints(constraints)
            .addTag(WORK_TAG)
            .build()

        WorkManager.getInstance(appContext).enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            periodicRequest
        )
    }

    fun cancelPeriodicCheck() {
        WorkManager.getInstance(appContext).cancelUniqueWork(UNIQUE_WORK_NAME)
    }

    fun isInternetConnected(): Boolean {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET))
    }

    /**
     * Emits `true` whenever a validated internet-capable default network becomes available,
     * enabling instant auto-update checks as soon as the user goes online.
     */
    fun observeOnlineEvents(): Flow<Boolean> = callbackFlow {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        if (cm == null) {
            trySend(false)
            close()
            return@callbackFlow
        }

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(true)
            }

            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                val validated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                if (validated) {
                    trySend(true)
                }
            }

            override fun onLost(network: Network) {
                trySend(isInternetConnected())
            }
        }

        val registered = runCatching {
            cm.registerDefaultNetworkCallback(callback)
            true
        }.getOrDefault(false)

        if (!registered) {
            trySend(isInternetConnected())
        }

        awaitClose {
            if (registered) {
                runCatching { cm.unregisterNetworkCallback(callback) }
            }
        }
    }.distinctUntilChanged()

    private fun isInstalledFromPlayStore(): Boolean {
        return runCatching {
            val installer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                appContext.packageManager.getInstallSourceInfo(appContext.packageName).installingPackageName
            } else {
                @Suppress("DEPRECATION")
                appContext.packageManager.getInstallerPackageName(appContext.packageName)
            }
            installer == PLAY_STORE_PACKAGE
        }.getOrDefault(false)
    }

    suspend fun checkOnBecameOnline(): UpdateCheckOutcome = checkMutex.withLock {
        val cfg = preferences.configFlow.first()
        if (!cfg.autoUpdateCheckEnabled) {
            return UpdateCheckOutcome(
                checkedOnline = false,
                updateAvailable = cfg.updateAvailable,
                statusMessage = "Auto-update check is paused"
            )
        }
        val now = System.currentTimeMillis()
        if (!isOnlineReconnectCheckDue(cfg.lastUpdateCheckAtMs, now)) {
            return UpdateCheckOutcome(
                checkedOnline = false,
                updateAvailable = cfg.updateAvailable,
                statusMessage = cfg.lastUpdateStatus,
                availableVersionName = cfg.availableVersionName,
                availableVersionCode = cfg.availableVersionCode,
                releaseNotes = cfg.updateReleaseNotes,
                storeUrl = cfg.updateStoreUrl,
                source = UpdateSource.entries.find { it.id == cfg.updateSource } ?: UpdateSource.NONE
            )
        }
        performCheckLocked(manualTrigger = false)
    }

    suspend fun checkIfDueOnLaunchOrWorker(): UpdateCheckOutcome = checkMutex.withLock {
        val cfg = preferences.configFlow.first()
        if (!cfg.autoUpdateCheckEnabled) {
            return UpdateCheckOutcome(
                checkedOnline = false,
                updateAvailable = cfg.updateAvailable,
                statusMessage = "Auto-update check is paused"
            )
        }
        val now = System.currentTimeMillis()
        if (!isCheckDue(cfg.lastUpdateCheckAtMs, now)) {
            return UpdateCheckOutcome(
                checkedOnline = false,
                updateAvailable = cfg.updateAvailable,
                statusMessage = cfg.lastUpdateStatus,
                availableVersionName = cfg.availableVersionName,
                availableVersionCode = cfg.availableVersionCode,
                releaseNotes = cfg.updateReleaseNotes,
                storeUrl = cfg.updateStoreUrl,
                source = UpdateSource.entries.find { it.id == cfg.updateSource } ?: UpdateSource.NONE
            )
        }
        performCheckLocked(manualTrigger = false)
    }

    suspend fun checkNow(manualTrigger: Boolean = true): UpdateCheckOutcome = checkMutex.withLock {
        performCheckLocked(manualTrigger = manualTrigger)
    }

    private suspend fun performCheckLocked(manualTrigger: Boolean): UpdateCheckOutcome {
        if (!isInternetConnected()) {
            val msg = "No internet connection — will check automatically when online"
            preferences.update {
                it.copy(lastUpdateStatus = msg)
            }
            return UpdateCheckOutcome(
                checkedOnline = false,
                updateAvailable = false,
                statusMessage = msg
            )
        }

        val now = System.currentTimeMillis()
        val fromPlay = isInstalledFromPlayStore()

        // Step 1: Query Google Play In-App Updates API
        val playInfo = runCatching { appUpdateManager.appUpdateInfo.awaitResult() }.getOrNull()
        if (playInfo != null) {
            val installedDownloaded = playInfo.installStatus() == InstallStatus.DOWNLOADED
            val availability = playInfo.updateAvailability()
            if (installedDownloaded) {
                val code = playInfo.availableVersionCode()
                val versionLabel = "Build $code"
                val storeUrl = defaultPlayStoreHttpsUrl(appContext.packageName)
                val msg = "Update downloaded from Google Play — tap Restart to complete"
                persistUpdateState(now, msg, true, versionLabel, code, storeUrl, "Official Google Play release", UpdateSource.PLAY_STORE)
                return UpdateCheckOutcome(true, true, msg, versionLabel, code, "Official Google Play release", storeUrl, UpdateSource.PLAY_STORE)
            }

            if (availability == UpdateAvailability.UPDATE_AVAILABLE ||
                availability == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS
            ) {
                val code = playInfo.availableVersionCode()
                val versionLabel = "Build $code"
                val storeUrl = defaultPlayStoreHttpsUrl(appContext.packageName)
                val msg = "New version ready on Google Play ($versionLabel)"
                persistUpdateState(now, msg, true, versionLabel, code, storeUrl, "Official Google Play release", UpdateSource.PLAY_STORE)
                return UpdateCheckOutcome(true, true, msg, versionLabel, code, "Official Google Play release", storeUrl, UpdateSource.PLAY_STORE)
            }

            if (availability == UpdateAvailability.UPDATE_NOT_AVAILABLE && fromPlay) {
                val msg = "Up to date (v${BuildConfig.VERSION_NAME} • Build ${BuildConfig.VERSION_CODE})"
                persistUpdateState(now, msg, false, "", 0, "", "", UpdateSource.PLAY_STORE)
                return UpdateCheckOutcome(true, false, msg, source = UpdateSource.PLAY_STORE)
            }
        }

        // Step 2: Query Official GitHub Releases API (for direct/GitHub builds or when Play isn't bound)
        val githubMeta = fetchGitHubLatestRelease()
        if (githubMeta != null) {
            val hasNewer = isNewerVersionName(githubMeta.versionName, BuildConfig.VERSION_NAME)
            val safeUrl = sanitizeStoreUrl(githubMeta.storeUrl, appContext.packageName)
            val msg = if (hasNewer) {
                "New release available on GitHub: v${githubMeta.versionName.removePrefix("v").removePrefix("V")}"
            } else {
                "Up to date (v${BuildConfig.VERSION_NAME} • GitHub latest: ${githubMeta.versionName})"
            }
            persistUpdateState(
                nowMs = now,
                status = msg,
                available = hasNewer,
                versionName = if (hasNewer) githubMeta.versionName else "",
                versionCode = 0,
                storeUrl = if (hasNewer) safeUrl else "",
                releaseNotes = if (hasNewer) githubMeta.releaseNotes else "",
                source = UpdateSource.GITHUB_RELEASE
            )
            return UpdateCheckOutcome(
                checkedOnline = true,
                updateAvailable = hasNewer,
                statusMessage = msg,
                availableVersionName = if (hasNewer) githubMeta.versionName else "",
                availableVersionCode = 0,
                releaseNotes = if (hasNewer) githubMeta.releaseNotes else "",
                storeUrl = if (hasNewer) safeUrl else "",
                source = UpdateSource.GITHUB_RELEASE
            )
        }

        // Step 3: Read-only HTTPS version manifest fallback on mindsparqeducation.com.np
        val remoteMeta = fetchRemoteVersionMetadata()
        if (remoteMeta != null) {
            val hasNewer = isNewerVersion(remoteMeta.versionCode, BuildConfig.VERSION_CODE) ||
                isNewerVersionName(remoteMeta.versionName, BuildConfig.VERSION_NAME)
            val safeStoreUrl = sanitizeStoreUrl(remoteMeta.storeUrl, appContext.packageName)
            val msg = if (hasNewer) {
                "Update available: v${remoteMeta.versionName} (Build ${remoteMeta.versionCode})"
            } else {
                "Up to date (v${BuildConfig.VERSION_NAME} • Build ${BuildConfig.VERSION_CODE})"
            }
            persistUpdateState(
                nowMs = now,
                status = msg,
                available = hasNewer,
                versionName = if (hasNewer) remoteMeta.versionName else "",
                versionCode = if (hasNewer) remoteMeta.versionCode else 0,
                storeUrl = if (hasNewer) safeStoreUrl else "",
                releaseNotes = if (hasNewer) remoteMeta.releaseNotes else "",
                source = UpdateSource.WEBSITE_MANIFEST
            )
            return UpdateCheckOutcome(
                checkedOnline = true,
                updateAvailable = hasNewer,
                statusMessage = msg,
                availableVersionName = if (hasNewer) remoteMeta.versionName else "",
                availableVersionCode = if (hasNewer) remoteMeta.versionCode else 0,
                releaseNotes = if (hasNewer) remoteMeta.releaseNotes else "",
                storeUrl = if (hasNewer) safeStoreUrl else "",
                source = UpdateSource.WEBSITE_MANIFEST
            )
        }

        val fallbackMsg = if (manualTrigger) {
            "Checked online • Running v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})"
        } else {
            "Auto-checked online • Running v${BuildConfig.VERSION_NAME}"
        }
        persistUpdateState(now, fallbackMsg, false, "", 0, "", "", UpdateSource.NONE)
        return UpdateCheckOutcome(
            checkedOnline = true,
            updateAvailable = false,
            statusMessage = fallbackMsg,
            source = UpdateSource.NONE
        )
    }

    private suspend fun persistUpdateState(
        nowMs: Long,
        status: String,
        available: Boolean,
        versionName: String,
        versionCode: Int,
        storeUrl: String,
        releaseNotes: String,
        source: UpdateSource
    ) {
        preferences.update {
            it.copy(
                lastUpdateCheckAtMs = nowMs,
                lastUpdateStatus = status,
                updateAvailable = available,
                availableVersionName = versionName,
                availableVersionCode = versionCode,
                updateStoreUrl = storeUrl,
                updateReleaseNotes = releaseNotes,
                updateSource = source.id
            )
        }
    }

    private suspend fun fetchGitHubLatestRelease(): RemoteVersionMeta? = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url(BuildConfig.GITHUB_RELEASES_API_URL)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "MindSparQ-Keyboard/${BuildConfig.VERSION_NAME}")
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@runCatching null
                val body = response.body?.string()?.take(32_768) ?: return@runCatching null
                parseGitHubReleaseJson(body)
            }
        }.getOrNull()
    }

    private suspend fun fetchRemoteVersionMetadata(): RemoteVersionMeta? = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url(VERSION_MANIFEST_URL)
                .header("Accept", "application/json")
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@runCatching null
                val body = response.body?.string()?.take(16_384) ?: return@runCatching null
                parseVersionManifestJson(body)
            }
        }.getOrNull()
    }

    suspend fun tryLaunchPlayInAppUpdate(
        launcher: ActivityResultLauncher<IntentSenderRequest>,
        preferImmediateIfHighPriority: Boolean = true
    ): Boolean {
        val info = runCatching { appUpdateManager.appUpdateInfo.awaitResult() }.getOrNull()
            ?: return false
        val isAvailable = info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE ||
            info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS
        if (!isAvailable) return false

        val updateType = if (
            preferImmediateIfHighPriority &&
            info.updatePriority() >= 4 &&
            info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)
        ) {
            AppUpdateType.IMMEDIATE
        } else if (info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)) {
            AppUpdateType.FLEXIBLE
        } else if (info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)) {
            AppUpdateType.IMMEDIATE
        } else {
            return false
        }

        return runCatching {
            appUpdateManager.startUpdateFlowForResult(
                info,
                launcher,
                AppUpdateOptions.newBuilder(updateType).build()
            )
            true
        }.getOrDefault(false)
    }

    fun openUpdateDestination(context: Context, customUrl: String? = null, sourceId: String = "") {
        val pkg = context.packageName
        val safeUrl = sanitizeStoreUrl(customUrl.orEmpty(), pkg)
        val openDirectWeb = sourceId == UpdateSource.GITHUB_RELEASE.id ||
            safeUrl.startsWith(GITHUB_RELEASES_ALLOWED_PREFIX) ||
            (sourceId == UpdateSource.WEBSITE_MANIFEST.id && safeUrl.startsWith("https://mindsparqeducation.com.np/"))

        if (!openDirectWeb) {
            val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val openedMarket = runCatching {
                context.startActivity(marketIntent)
                true
            }.getOrDefault(false)
            if (openedMarket) return
        }

        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
    }

    fun openStoreListing(context: Context, customUrl: String? = null) {
        openUpdateDestination(context, customUrl, "")
    }

    @JsonClass(generateAdapter = true)
    data class RemoteVersionPayload(
        val versionCode: Int = 0,
        val versionName: String = "",
        val releaseNotes: String = "",
        val playStoreUrl: String = ""
    )

    @JsonClass(generateAdapter = true)
    data class GitHubReleasePayload(
        @Json(name = "tag_name") val tagName: String = "",
        val name: String = "",
        val body: String = "",
        @Json(name = "html_url") val htmlUrl: String = "",
        val draft: Boolean = false,
        val prerelease: Boolean = false
    )

    data class RemoteVersionMeta(
        val versionCode: Int,
        val versionName: String,
        val releaseNotes: String,
        val storeUrl: String
    )

    companion object {
        const val PLAY_STORE_PACKAGE = "com.android.vending"
        const val UPDATE_INTERVAL_HOURS = 24L
        const val UPDATE_INTERVAL_MS = 24L * 60L * 60L * 1000L
        const val ONLINE_RECONNECT_THROTTLE_MS = 15L * 60L * 1000L
        const val UNIQUE_WORK_NAME = "mindsparq_24h_auto_update_check"
        const val WORK_TAG = "mindsparq_auto_update"
        const val VERSION_MANIFEST_URL = "https://mindsparqeducation.com.np/api/mindsparq-keyboard/version.json"
        const val GITHUB_RELEASES_ALLOWED_PREFIX = "https://github.com/MindSparQ-EcoSystem/MindSparQ-Keyboard/"

        private val moshi: Moshi by lazy { Moshi.Builder().build() }
        private val manifestAdapter by lazy { moshi.adapter(RemoteVersionPayload::class.java) }
        private val githubReleaseAdapter by lazy { moshi.adapter(GitHubReleasePayload::class.java) }

        fun isCheckDue(lastCheckedAtMs: Long, nowMs: Long): Boolean {
            if (lastCheckedAtMs <= 0L) return true
            return (nowMs - lastCheckedAtMs) >= UPDATE_INTERVAL_MS
        }

        fun isOnlineReconnectCheckDue(lastCheckedAtMs: Long, nowMs: Long): Boolean {
            if (lastCheckedAtMs <= 0L) return true
            return (nowMs - lastCheckedAtMs) >= ONLINE_RECONNECT_THROTTLE_MS
        }

        fun isNewerVersion(remoteVersionCode: Int, currentVersionCode: Int): Boolean {
            return remoteVersionCode > currentVersionCode && remoteVersionCode > 0
        }

        /**
         * Compares dotted semantic version names (e.g. "v1.2.0" vs "1.1.9").
         */
        fun isNewerVersionName(remoteVersion: String, currentVersion: String): Boolean {
            val remoteParts = parseSemverParts(remoteVersion) ?: return false
            val currentParts = parseSemverParts(currentVersion) ?: return false
            val maxLen = maxOf(remoteParts.size, currentParts.size)
            for (i in 0 until maxLen) {
                val r = remoteParts.getOrElse(i) { 0 }
                val c = currentParts.getOrElse(i) { 0 }
                if (r != c) return r > c
            }
            return false
        }

        private fun parseSemverParts(raw: String): List<Int>? {
            val cleaned = raw.trim()
                .removePrefix("v")
                .removePrefix("V")
                .substringBefore('-')
                .substringBefore('+')
                .trim()
            if (cleaned.isEmpty()) return null
            val parts = cleaned.split('.').map { token ->
                token.toIntOrNull() ?: return null
            }
            return if (parts.isEmpty()) null else parts
        }

        fun parseGitHubReleaseJson(rawJson: String): RemoteVersionMeta? = runCatching {
            val payload = githubReleaseAdapter.fromJson(rawJson) ?: return null
            if (payload.draft || payload.prerelease) return null
            val tag = payload.tagName.trim()
            if (parseSemverParts(tag) == null) return null
            val notes = payload.body.trim().ifEmpty { payload.name.trim() }.take(400)
            val url = payload.htmlUrl.trim().ifEmpty { DeveloperInfo.GITHUB_RELEASES_URL }
            RemoteVersionMeta(
                versionCode = 0,
                versionName = tag.removePrefix("v").removePrefix("V"),
                releaseNotes = notes,
                storeUrl = url
            )
        }.getOrNull()

        fun parseVersionManifestJson(rawJson: String): RemoteVersionMeta? = runCatching {
            val payload = manifestAdapter.fromJson(rawJson) ?: return null
            if (payload.versionCode <= 0 && parseSemverParts(payload.versionName) == null) return null
            val name = payload.versionName.trim().ifEmpty { payload.versionCode.toString() }
            val notes = payload.releaseNotes.trim().take(400)
            val store = payload.playStoreUrl.trim()
            RemoteVersionMeta(
                versionCode = payload.versionCode,
                versionName = name,
                releaseNotes = notes,
                storeUrl = store
            )
        }.getOrNull()

        fun defaultPlayStoreHttpsUrl(packageName: String): String =
            "https://play.google.com/store/apps/details?id=$packageName"

        fun sanitizeStoreUrl(candidate: String, packageName: String): String {
            val trimmed = candidate.trim()
            return if (trimmed.startsWith("https://play.google.com/") ||
                trimmed.startsWith(GITHUB_RELEASES_ALLOWED_PREFIX) ||
                trimmed.startsWith("https://mindsparqeducation.com.np/")
            ) {
                trimmed
            } else if (trimmed.isEmpty()) {
                defaultPlayStoreHttpsUrl(packageName)
            } else {
                defaultPlayStoreHttpsUrl(packageName)
            }
        }
    }
}

class AppUpdateCheckWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return runCatching {
            val container = AppContainer.get(applicationContext)
            container.updateCoordinator.checkIfDueOnLaunchOrWorker()
            runCatching { container.aiGateway.syncAllCatalogsIfDue(container.preferences, force = false) }
            Result.success()
        }.getOrElse {
            Result.retry()
        }
    }
}

private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { result ->
        if (cont.isActive) cont.resume(result)
    }
    addOnFailureListener { exc ->
        if (cont.isActive) cont.resumeWithException(exc)
    }
    addOnCanceledListener {
        cont.cancel()
    }
}
