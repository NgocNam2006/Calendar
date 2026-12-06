package com.app.lichngansach

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class MediaDownloadResult(
    val title: String,
    val videoUrl: String?,
    val musicUrl: String?,
    val imageUrls: List<String>
)

object TikTokDownloader {
    suspend fun fetchMedia(rawUrl: String): Result<MediaDownloadResult> = withContext(Dispatchers.IO) {
        runCatching {
            val encoded = URLEncoder.encode(rawUrl.trim(), "UTF-8")
            val apiUrl = URL("https://www.tikwm.com/api/?url=$encoded&hd=1")
            val conn = (apiUrl.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15000
                readTimeout = 15000
                setRequestProperty("User-Agent", "Mozilla/5.0 (Android)")
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val root = JSONObject(body)
            if (root.optInt("code", -1) != 0) {
                throw IllegalStateException(root.optString("msg", "Không thể lấy dữ liệu từ link này"))
            }
            val data = root.getJSONObject("data")
            val title = data.optString("title", "video_khong_logo").ifBlank { "video_khong_logo" }
            val hdPlay = data.optString("hdplay").ifBlank { data.optString("play") }.ifBlank { null }
            val music = data.optString("music").ifBlank { null }
            val imagesJson = data.optJSONArray("images")
            val images = mutableListOf<String>()
            if (imagesJson != null) {
                for (i in 0 until imagesJson.length()) {
                    images.add(imagesJson.getString(i))
                }
            }
            MediaDownloadResult(title, hdPlay, music, images)
        }
    }

    fun enqueueDownload(context: Context, url: String, fileName: String) {
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val request = DownloadManager.Request(Uri.parse(url))
            .setTitle(fileName)
            .setDescription("Đang tải nội dung không watermark...")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
        dm.enqueue(request)
    }
}
