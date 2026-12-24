package com.mohan.sashq.domain.updater

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit

class UpdateDownloader(
    context: Context
) {

    private val appContext = context.applicationContext

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun downloadUpdate(
        downloadUrl: String,
        onProgress: (Int) -> Unit = {}
    ): File = withContext(Dispatchers.IO) {

        val request = Request.Builder()
            .url(downloadUrl)
            .header("Accept", "application/octet-stream")
            .build()

        client.newCall(request).execute().use { response ->

            if (!response.isSuccessful) {
                throw IOException(
                    "Download failed: HTTP ${response.code}"
                )
            }

            val body = response.body
                ?: throw IOException("Empty APK response")

            val totalBytes = body.contentLength()

            val updateDirectory = File(
                appContext.cacheDir,
                "updates"
            ).apply {
                if (!exists() && !mkdirs()) {
                    throw IOException("Cannot create update directory")
                }
            }

            val apkFile = File(
                updateDirectory,
                "sashq-update.apk"
            )

            val temporaryFile = File(
                updateDirectory,
                "sashq-update.apk.part"
            )

            try {
                body.byteStream().use { input ->
                    FileOutputStream(temporaryFile).use { output ->

                        val buffer = ByteArray(8192)
                        var downloadedBytes = 0L
                        var lastProgress = -1

                        while (true) {
                            val count = input.read(buffer)

                            if (count == -1) break

                            output.write(buffer, 0, count)
                            downloadedBytes += count

                            if (totalBytes > 0) {
                                val progress =
                                    ((downloadedBytes * 100) / totalBytes)
                                        .toInt()
                                        .coerceIn(0, 100)

                                if (progress != lastProgress) {
                                    lastProgress = progress
                                    withContext(Dispatchers.Main) {
                                        onProgress(progress)
                                    }
                                }
                            }
                        }

                        output.fd.sync()
                    }
                }

                if (temporaryFile.length() == 0L) {
                    throw IOException("Downloaded APK is empty")
                }

                if (!temporaryFile.renameTo(apkFile)) {
                    throw IOException("Could not finalize downloaded APK")
                }

                apkFile

            } catch (exception: Exception) {
                temporaryFile.delete()
                throw exception
            }
        }
    }
}