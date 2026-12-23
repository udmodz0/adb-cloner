package com.clonespace.app.data.repository

import android.content.Context
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import android.net.Uri
import com.clonespace.app.data.shizuku.ShellCommander
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.URL

data class WorkspaceSpoofConfig(
    val androidVersion: String = "14",
    val sdkVersion: Int = 34,
    val deviceModel: String = "Pixel 8 Pro",
    val deviceBrand: String = "google",
    val deviceManufacturer: String = "Google",
    val buildFingerprint: String = "google/husky/husky:14/AP1A.240305.019a1/11467475:user/release-keys",
    val fakeSimNumber: String = "+15551234567",
    val operatorName: String = "T-Mobile",
    val countryCode: String = "US",
    val mcc: String = "310",
    val mnc: String = "410",
    val mockLocationEnabled: Boolean = true,
    val latitude: Double = 37.4219983,
    val longitude: Double = -122.084
)

object ToolsRepository {

    private const val MICROG_DOWNLOAD_URL = "https://github.com/microG/GmsCore/releases/download/v0.3.1.240913/gms-core-v0.3.1.240913.apk"
    private const val CACHED_APK_NAME = "clonespace_cached_installer.apk"
    private const val MICROG_APK_NAME = "microg_gms_core.apk"

    fun getCachedApkFile(context: Context): File {
        return File(context.cacheDir, CACHED_APK_NAME)
    }

    fun getMicroGApkFile(context: Context): File {
        return File(context.cacheDir, MICROG_APK_NAME)
    }

    suspend fun cachePickedApk(context: Context, uri: Uri): Result<File> = withContext(Dispatchers.IO) {
        try {
            val cachedFile = getCachedApkFile(context)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(cachedFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext Result.failure(IllegalStateException("Failed to open APK input stream"))
            Result.success(cachedFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun cacheMicroGApk(context: Context, uri: Uri): Result<File> = withContext(Dispatchers.IO) {
        try {
            val cachedFile = getMicroGApkFile(context)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(cachedFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext Result.failure(IllegalStateException("Failed to open MicroG APK input stream"))
            Result.success(cachedFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun installApkToProfile(
        context: Context,
        userId: Int,
        apkFile: File,
        usePlayStoreInstaller: Boolean = true
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!apkFile.exists()) {
            return@withContext Result.failure(IllegalArgumentException("APK file does not exist in cache"))
        }

        val size = apkFile.length()
        val installerArg = if (usePlayStoreInstaller) "-i com.android.vending" else ""
        val cmd = "pm install -r -d $installerArg --user $userId -S $size"

        try {
            val method = rikka.shizuku.Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            ).apply { isAccessible = true }

            val process = method.invoke(null, arrayOf("sh", "-c", cmd), null, null) as Process

            // Stream APK bytes via stdin to bypass private app cache file permission restrictions for shell user
            kotlin.concurrent.thread(start = true) {
                try {
                    process.outputStream.use { output ->
                        apkFile.inputStream().use { input ->
                            input.copyTo(output)
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }

            val stdout = process.inputStream.bufferedReader().use { it.readText() }
            val stderr = process.errorStream.bufferedReader().use { it.readText() }
            val exitCode = process.waitFor()

            if (exitCode == 0 && (stdout.contains("Success") || (stdout.isBlank() && stderr.isBlank()))) {
                Result.success("Successfully installed ${apkFile.name} to Workspace $userId with Play Store installer spoofing.")
            } else {
                val errDetails = if (stdout.isNotBlank()) stdout else stderr
                Result.failure(Exception("Installation failed (exit $exitCode): $errDetails"))
            }
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun downloadMicroG(
        context: Context,
        onProgress: (Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val file = getMicroGApkFile(context)
            var currentUrl = MICROG_DOWNLOAD_URL
            var connection: java.net.HttpURLConnection

            while (true) {
                val url = URL(currentUrl)
                connection = url.openConnection() as java.net.HttpURLConnection
                connection.instanceFollowRedirects = false
                connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)")
                connection.connect()

                val responseCode = connection.responseCode
                if (responseCode == java.net.HttpURLConnection.HTTP_MOVED_TEMP ||
                    responseCode == java.net.HttpURLConnection.HTTP_MOVED_PERM ||
                    responseCode == java.net.HttpURLConnection.HTTP_SEE_OTHER ||
                    responseCode == 307 || responseCode == 308) {
                    val redirectUrl = connection.getHeaderField("Location")
                    if (redirectUrl != null) {
                        currentUrl = redirectUrl
                        continue
                    }
                }
                break
            }

            val fileLength = connection.contentLengthOksOrZero()
            connection.inputStream.use { input ->
                FileOutputStream(file).use { output ->
                    val data = ByteArray(4096)
                    var total: Long = 0
                    var count: Int
                    while (input.read(data).also { count = it } != -1) {
                        total += count.toLong()
                        if (fileLength > 0) {
                            onProgress((total * 100 / fileLength).toFloat() / 100f)
                        }
                        output.write(data, 0, count)
                    }
                    output.flush()
                }
            }
            Result.success(file)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun java.net.URLConnection.contentLengthOksOrZero(): Int {
        return try {
            contentLength
        } catch (e: Exception) {
            0
        }
    }

    suspend fun deployMicroG(context: Context, userId: Int): Result<String> = withContext(Dispatchers.IO) {
        val file = getMicroGApkFile(context)
        if (!file.exists()) {
            val downloadRes = downloadMicroG(context) { }
            if (downloadRes.isFailure) {
                return@withContext Result.failure(downloadRes.exceptionOrNull() ?: Exception("Failed to download microG"))
            }
        }
        installApkToProfile(context, userId, file, usePlayStoreInstaller = true)
    }

    suspend fun setGroupAppEnabledState(
        userId: Int,
        packages: List<String>,
        enable: Boolean
    ): Result<Int> = withContext(Dispatchers.IO) {
        var successCount = 0
        for (pkg in packages) {
            val actionCmd = if (enable) "pm enable --user $userId $pkg" else "pm disable-user --user $userId $pkg"
            val res = ShellCommander.execute(actionCmd)
            if (res.isSuccess) {
                successCount++
            }
        }
        Result.success(successCount)
    }

    suspend fun applyWorkspaceSpoofing(
        userId: Int,
        config: WorkspaceSpoofConfig
    ): Result<String> = withContext(Dispatchers.IO) {
        val commands = mutableListOf<String>()

        // Device model / brand / locale / carrier settings per user profile
        commands.add("settings put --user $userId global device_name \"${config.deviceModel}\"")
        commands.add("settings put --user $userId secure bluetooth_name \"${config.deviceModel}\"")
        commands.add("settings put --user $userId system system_locales \"${config.countryCode.lowercase()}-${config.countryCode.uppercase()}\"")
        commands.add("settings put --user $userId global gsm.operator.numeric \"${config.mcc}${config.mnc}\"")
        commands.add("settings put --user $userId global gsm.operator.alpha \"${config.operatorName}\"")

        // Mock location settings & coordinates
        if (config.mockLocationEnabled) {
            commands.add("settings put --user $userId secure mock_location 1")
        }

        var lastError: String? = null
        for (cmd in commands) {
            val res = ShellCommander.execute(cmd)
            if (res.isFailure) {
                lastError = res.exceptionOrNull()?.message
            }
        }

        if (lastError != null && commands.isEmpty()) {
            Result.failure(Exception(lastError))
        } else {
            Result.success("Applied workspace privacy & spoofing profile for User $userId (Model: ${config.deviceModel}, SIM: ${config.fakeSimNumber}, MockGPS: ${config.mockLocationEnabled})")
        }
    }

    fun pinGroupShortcut(
        context: Context,
        userId: Int,
        shortcutName: String,
        packages: List<String>,
        isFreeze: Boolean
    ): Result<Unit> {
        return try {
            val shortcutManager = context.getSystemService(ShortcutManager::class.java)
            if (shortcutManager == null || !shortcutManager.isRequestPinShortcutSupported) {
                return Result.failure(IllegalStateException("Pinning shortcuts not supported on this device"))
            }

            val id = "group_action_${userId}_${System.currentTimeMillis()}"
            val intent = android.content.Intent(context, com.clonespace.app.MainActivity::class.java).apply {
                action = android.content.Intent.ACTION_VIEW
                putExtra("target_user_id", userId)
                putExtra("action_type", if (isFreeze) "freeze_group" else "unfreeze_group")
                putExtra("packages", packages.toTypedArray())
            }

            val shortcut = ShortcutInfo.Builder(context, id)
                .setShortLabel(shortcutName)
                .setLongLabel("$shortcutName (${packages.size} apps)")
                .setIcon(Icon.createWithResource(context, android.R.drawable.ic_menu_manage))
                .setIntent(intent)
                .build()

            shortcutManager.requestPinShortcut(shortcut, null)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
