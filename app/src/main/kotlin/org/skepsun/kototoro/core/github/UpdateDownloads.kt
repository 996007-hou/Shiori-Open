package org.skepsun.kototoro.core.github

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import androidx.core.net.toUri
import dagger.hilt.android.qualifiers.ApplicationContext
import org.skepsun.kototoro.core.prefs.AppSettings
import java.io.File
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UpdateDownloads @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settings: AppSettings,
) {
    private val manager = context.getSystemService(DownloadManager::class.java)!!
    private val prefs get() = settings.prefs

    @Synchronized
    fun enqueue(version: AppVersion, automatic: Boolean): Long {
        val previous = prefs.getLong("update_job", -1)
        if (previous >= 0) {
            if (prefs.getString("update_digest", null) == version.digest) {
                manager.query(DownloadManager.Query().setFilterById(previous))?.use {
                    if (it.moveToFirst()) {
                        val status = it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                        if (status != DownloadManager.STATUS_FAILED &&
                            (automatic || status != DownloadManager.STATUS_PAUSED)) return previous
                    }
                }
            }
            manager.remove(previous)
        }
        val request = DownloadManager.Request(version.apkUrl.toUri())
            .setTitle("Shiori " + version.name)
            .setDestinationInExternalFilesDir(context, null, "updates/" + version.digest.takeLast(64) + ".apk")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE)
        if (automatic && prefs.getBoolean("update_wifi", true)) {
            request.setAllowedNetworkTypes(DownloadManager.Request.NETWORK_WIFI)
        }
        val id = manager.enqueue(request)
        prefs.edit().putLong("update_job", id).putString("update_digest", version.digest).apply()
        return id
    }

    @Suppress("DEPRECATION")
    fun verifiedInstaller(id: Long, version: AppVersion): Intent {
        val dir = File(context.cacheDir, "verified-updates").apply { mkdirs() }
        val temp = File.createTempFile("pending", ".apk", dir)
        try {
            val uri = checkNotNull(manager.getUriForDownloadedFile(id))
            val digest = MessageDigest.getInstance("SHA-256")
            context.contentResolver.openInputStream(uri)!!.use { input ->
                temp.outputStream().use { out ->
                    val buffer = ByteArray(65536)
                    var bytes = 0L
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        bytes += count
                        check(bytes <= version.apkSize)
                        digest.update(buffer, 0, count)
                        out.write(buffer, 0, count)
                    }
                    check(bytes == version.apkSize)
                }
            }
            val hash = digest.digest().joinToString("") { "%02x".format(it) }
            check(version.digest.equals("sha256:$hash", true))
            val pm = context.packageManager
            val flags = PackageManager.GET_SIGNATURES
            val apk = checkNotNull(pm.getPackageArchiveInfo(temp.path, flags))
            val installed = pm.getPackageInfo(context.packageName, flags)
            check(apk.packageName == context.packageName && apk.versionName == version.name)
            check(PackageInfoCompat.getLongVersionCode(apk) > PackageInfoCompat.getLongVersionCode(installed))
            val signatures = apk.signatures.orEmpty()
            check(signatures.isNotEmpty() && signatures.toSet() == installed.signatures.orEmpty().toSet())
            val file = File(dir, "$hash.apk")
            check(temp.renameTo(file))
            dir.listFiles()?.filter { it != file && it.name.length == 68 }?.forEach { it.delete() }
            return Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(FileProvider.getUriForFile(context, context.packageName + ".files", file),
                    "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } catch (e: Exception) {
            manager.remove(id)
            throw e
        } finally {
            temp.delete()
        }
    }
}
