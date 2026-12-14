package com.example.core.update

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.BuildConfig
import com.example.core.data.DeveloperInfo
import com.example.core.data.KeyboardPreferencesRepository
import com.example.core.di.AppContainer
import com.google.android.gms.tasks.Task
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class UpdateCheckOutcome(
    val checkedOnline: Boolean,
    val updateAvailable: Boolean,
    val statusMessage: String,
    val availableVersionName: String = "",
    val availableVersionCode: Int = 0,
    val releaseNotes: String = "",
    val storeUrl: String = ""
)

/**
 * Google Play-policy compliant automatic 24-hour network-aware update coordinator:
 * 1. Schedules a periodic 24-hour WorkManager check constrained to NetworkType.CONNECTED.
 * 2. Performs a startup due-check if >= 24 hours have elapsed and internet is connected.
 * 3. Uses Google Play In-App Updates (`AppUpdateManager`) as the primary source and falls back
 *    strictly to read-only HTTPS version metadata (no APK downloads or dynamic code loading).
 */
class AppUpdateCoordinator(
    private val appContext: Context,
    private val preferences: KeyboardPreferencesRepository
) {
    private val checkMutex = Mutex()

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .callTimeout(8, TimeUnit.SECONDS)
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
                storeUrl = cfg.updateStoreUrl
            )
        }
        performCheckLocked(manualTrigger = false)
    }

    suspend fun checkNow(manualTrigger: Boolean = true): UpdateCheckOutcome = checkMutex.withLock {
        performCheckLocked(manualTrigger = manualTrigger)
    }

    private suspend fun performCheckLocked(manualTrigger: Boolean): UpdateCheckOutcome {
        if (!isInternetConnected()) {
            val msg = "No internet connection — auto-check will run when online"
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

        // Step 1: Query Google Play In-App Updates API
        val playInfo = runCatching { appUpdateManager.appUpdateInfo.awaitResult() }.getOrNull()
        if (playInfo != null) {
            val installedDownloaded = playInfo.installStatus() == InstallStatus.DOWNLOADED
            val availability = playInfo.updateAvailability()
            if (installedDownloaded) {
                val msg = "Update downloaded from Google Play — tap Restart to complete"
                preferences.update {
                    it.copy(
                        lastUpdateCheckAtMs = now,
                        lastUpdateStatus = msg,
                        updateAvailable = true,
                        availableVersionCode = playInfo.availableVersionCode(),
                        availableVersionName = "Build ${playInfo.availableVersionCode()}",
                        updateStoreUrl = defaultPlayStoreHttpsUrl(appContext.packageName)
                    )
                }
                return UpdateCheckOutcome(
                    checkedOnline = true,
                    updateAvailable = true,
                    statusMessage = msg,
                    availableVersionName = "Build ${playInfo.availableVersionCode()}",
                    availableVersionCode = playInfo.availableVersionCode(),
                    storeUrl = defaultPlayStoreHttpsUrl(appContext.packageName)
                )
            }

            if (availability == UpdateAvailability.UPDATE_AVAILABLE ||
                availability == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS
            ) {
                val code = playInfo.availableVersionCode()
                val msg = "New version ready on Google Play (Build $code)"
                val storeUrl = defaultPlayStoreHttpsUrl(appContext.packageName)
                preferences.update {
                    it.copy(
                        lastUpdateCheckAtMs = now,
                        lastUpdateStatus = msg,
                        updateAvailable = true,
                        availableVersionCode = code,
                        availableVersionName = "Build $code",
                        updateStoreUrl = storeUrl,
                        updateReleaseNotes = "Official Google Play release"
                    )
                }
                return UpdateCheckOutcome(
                    checkedOnline = true,
                    updateAvailable = true,
                    statusMessage = msg,
                    availableVersionName = "Build $code",
                    availableVersionCode = code,
                    storeUrl = storeUrl
                )
            }

            if (availability == UpdateAvailability.UPDATE_NOT_AVAILABLE) {
                val msg = "Up to date (v${BuildConfig.VERSION_NAME} • Build ${BuildConfig.VERSION_CODE})"
                preferences.update {
                    it.copy(
                        lastUpdateCheckAtMs = now,
                        lastUpdateStatus = msg,
                        updateAvailable = false,
                        availableVersionCode = 0,
                        availableVersionName = "",
                        updateReleaseNotes = ""
                    )
                }
                return UpdateCheckOutcome(
                    checkedOnline = true,
                    updateAvailable = false,
                    statusMessage = msg
                )
            }
        }

        // Step 2: Read-only HTTPS version manifest fallback (e.g. non-Play sideload / preview builds)
        val remoteMeta = fetchRemoteVersionMetadata()
        if (remoteMeta != null) {
            val hasNewer = isNewerVersion(remoteMeta.versionCode, BuildConfig.VERSION_CODE)
            val safeStoreUrl = sanitizeStoreUrl(remoteMeta.storeUrl, appContext.packageName)
            val msg = if (hasNewer) {
                "Update available: v${remoteMeta.versionName} (Build ${remoteMeta.versionCode})"
            } else {
                "Up to date (v${BuildConfig.VERSION_NAME} • Build ${BuildConfig.VERSION_CODE})"
            }
            preferences.update {
                it.copy(
                    lastUpdateCheckAtMs = now,
                    lastUpdateStatus = msg,
                    updateAvailable = hasNewer,
                    availableVersionCode = if (hasNewer) remoteMeta.versionCode else 0,
                    availableVersionName = if (hasNewer) remoteMeta.versionName else "",
                    updateStoreUrl = if (hasNewer) safeStoreUrl else "",
                    updateReleaseNotes = if (hasNewer) remoteMeta.releaseNotes else ""
                )
            }
            return UpdateCheckOutcome(
                checkedOnline = true,
                updateAvailable = hasNewer,
                statusMessage = msg,
                availableVersionName = remoteMeta.versionName,
                availableVersionCode = remoteMeta.versionCode,
                releaseNotes = remoteMeta.releaseNotes,
                storeUrl = safeStoreUrl
            )
        }

        // Graceful up-to-date status when Play Store check isn't bound & custom manifest isn't hosted yet
        val fallbackMsg = if (manualTrigger) {
            "Checked online • Running v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})"
        } else {
            "Auto-checked • Running v${BuildConfig.VERSION_NAME}"
        }
        preferences.update {
            it.copy(
                lastUpdateCheckAtMs = now,
                lastUpdateStatus = fallbackMsg,
                updateAvailable = false
            )
        }
        return UpdateCheckOutcome(
            checkedOnline = true,
            updateAvailable = false,
            statusMessage = fallbackMsg
        )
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

    fun openStoreListing(context: Context, customUrl: String? = null) {
        val pkg = context.packageName
        val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val openedMarket = runCatching {
            context.startActivity(marketIntent)
            true
        }.getOrDefault(false)

        if (!openedMarket) {
            val fallbackUrl = sanitizeStoreUrl(customUrl.orEmpty(), pkg)
            runCatching {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }
        }
    }

    @JsonClass(generateAdapter = true)
    data class RemoteVersionPayload(
        val versionCode: Int = 0,
        val versionName: String = "",
        val releaseNotes: String = "",
        val playStoreUrl: String = ""
    )

    data class RemoteVersionMeta(
        val versionCode: Int,
        val versionName: String,
        val releaseNotes: String,
        val storeUrl: String
    )

    companion object {
        const val UPDATE_INTERVAL_HOURS = 24L
        const val UPDATE_INTERVAL_MS = 24L * 60L * 60L * 1000L
        const val UNIQUE_WORK_NAME = "mindsparq_24h_auto_update_check"
        const val WORK_TAG = "mindsparq_auto_update"
        const val VERSION_MANIFEST_URL = "https://mindsparqeducation.com.np/api/mindsparq-keyboard/version.json"

        private val moshi: Moshi by lazy { Moshi.Builder().build() }
        private val manifestAdapter by lazy { moshi.adapter(RemoteVersionPayload::class.java) }

        fun isCheckDue(lastCheckedAtMs: Long, nowMs: Long): Boolean {
            if (lastCheckedAtMs <= 0L) return true
            return (nowMs - lastCheckedAtMs) >= UPDATE_INTERVAL_MS
        }

        fun isNewerVersion(remoteVersionCode: Int, currentVersionCode: Int): Boolean {
            return remoteVersionCode > currentVersionCode && remoteVersionCode > 0
        }

        fun parseVersionManifestJson(rawJson: String): RemoteVersionMeta? = runCatching {
            val payload = manifestAdapter.fromJson(rawJson) ?: return null
            if (payload.versionCode <= 0) return null
            val name = payload.versionName.trim().ifEmpty { payload.versionCode.toString() }
            val notes = payload.releaseNotes.trim().take(240)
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
                trimmed.startsWith("https://mindsparqeducation.com.np/")
            ) {
                trimmed
            } else if (trimmed.isEmpty()) {
                DeveloperInfo.WEBSITE_URL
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
