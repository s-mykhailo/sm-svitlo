package com.savchenko.smsvitlo.work

import android.app.DownloadManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings as AndroidSettings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.FileProvider
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.savchenko.smsvitlo.BuildConfig
import com.savchenko.smsvitlo.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit

/** Перевірка оновлень через GitHub Releases і завантаження/встановлення APK. */
object Updater {
    private const val API = "https://api.github.com/repos/s-mykhailo/sm-svitlo/releases/latest"

    data class Release(val tag: String, val version: String, val notes: String, val apkUrl: String)

    private fun prefs(c: Context) = c.getSharedPreferences("updates", Context.MODE_PRIVATE)

    /** Доступне оновлення, якщо воно новіше за встановлену версію і не відхилене. */
    fun pending(c: Context): Release? {
        val pr = prefs(c)
        val tag = pr.getString("tag", null) ?: return null
        if (pr.getString("dismissed", null) == tag) return null
        val version = pr.getString("version", null) ?: return null
        val url = pr.getString("url", null) ?: return null
        if (!isNewer(version, BuildConfig.VERSION_NAME)) return null
        return Release(tag, version, pr.getString("notes", "") ?: "", url)
    }

    fun dismiss(c: Context, tag: String) = prefs(c).edit().putString("dismissed", tag).apply()

    /** Порівняння "1.3" > "1.2", "1.2.1" > "1.2" тощо, по частинах. */
    private fun isNewer(remote: String, local: String): Boolean {
        val r = remote.removePrefix("v").split(".", "-").mapNotNull { it.toIntOrNull() }
        val l = local.removePrefix("v").split(".", "-").mapNotNull { it.toIntOrNull() }
        for (i in 0 until maxOf(r.size, l.size)) {
            val a = r.getOrElse(i) { 0 }
            val b = l.getOrElse(i) { 0 }
            if (a != b) return a > b
        }
        return false
    }

    /** Мовчки перевіряє релізи; жодних помилок користувачу не показує - лише зберігає, якщо знайшла APK. */
    suspend fun check(c: Context) = withContext(Dispatchers.IO) {
        try {
            val conn = (URL(API).openConnection() as HttpURLConnection).apply {
                connectTimeout = 12000
                readTimeout = 15000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "SM-Svitlo-Android")
            }
            if (conn.responseCode != 200) return@withContext
            val o = JSONObject(conn.inputStream.bufferedReader().readText())
            val tag = o.optString("tag_name")
            if (tag.isBlank()) return@withContext
            val assets = o.optJSONArray("assets") ?: return@withContext
            var apkUrl: String? = null
            for (i in 0 until assets.length()) {
                val a = assets.getJSONObject(i)
                if (a.optString("name").endsWith(".apk")) {
                    apkUrl = a.optString("browser_download_url")
                    break
                }
            }
            if (apkUrl == null) return@withContext
            prefs(c).edit()
                .putString("tag", tag)
                .putString("version", tag.removePrefix("v"))
                .putString("notes", o.optString("body"))
                .putString("url", apkUrl)
                .apply()
        } catch (_: Exception) {
            // немає зв'язку або ліміт API - спробуємо знову при наступній перевірці
        }
    }

    fun canInstall(c: Context) = Build.VERSION.SDK_INT < 26 || c.packageManager.canRequestPackageInstalls()

    fun requestInstallPermission(c: Context) {
        c.startActivity(
            Intent(AndroidSettings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${c.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    private fun apkFile(c: Context) = File(c.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "update.apk")

    fun download(c: Context, release: Release) {
        apkFile(c).delete()
        val req = DownloadManager.Request(Uri.parse(release.apkUrl))
            .setTitle("SM Світло ${release.version}")
            .setDescription("Завантаження оновлення")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationUri(Uri.fromFile(apkFile(c)))
            .setAllowedOverMetered(true)
        val dm = c.getSystemService(DownloadManager::class.java)
        val id = dm.enqueue(req)
        prefs(c).edit().putLong("downloadId", id).apply()
    }

    private fun installIntent(c: Context): Intent {
        val uri = FileProvider.getUriForFile(c, "${c.packageName}.fileprovider", apkFile(c))
        return Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    class DownloadReceiver : BroadcastReceiver() {
        override fun onReceive(c: Context, intent: Intent) {
            val id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L)
            if (id == -1L || id != prefs(c).getLong("downloadId", -2L)) return
            if (!apkFile(c).exists()) return
            val pi = PendingIntent.getActivity(
                c, 0, installIntent(c), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val n = NotificationCompat.Builder(c, Notifier.CH_UPDATE)
                .setSmallIcon(R.drawable.ic_bolt)
                .setContentTitle("Оновлення завантажено")
                .setContentText("Натисніть, щоб встановити")
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build()
            if (Notifier.canPost(c)) try { NotificationManagerCompat.from(c).notify(7002, n) } catch (_: SecurityException) { }
        }
    }
}

class UpdateCheckWorker(c: Context, p: WorkerParameters) : CoroutineWorker(c, p) {
    override suspend fun doWork(): Result {
        Updater.check(applicationContext)
        return Result.success()
    }

    companion object {
        fun schedule(c: Context) {
            val req = PeriodicWorkRequestBuilder<UpdateCheckWorker>(1, TimeUnit.DAYS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(c).enqueueUniquePeriodicWork("updateCheck", ExistingPeriodicWorkPolicy.KEEP, req)
        }
    }
}
