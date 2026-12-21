package com.axiom.siber

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

object Downloader {

    fun download(url: String, dest: File, onProgress: (Int) -> Unit = {}): Boolean {
        return try {
            dest.parentFile?.mkdirs()
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 30000
                readTimeout = 60000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "AXIOM-Siber/1.0")
            }
            conn.connect()
            if (conn.responseCode !in 200..299) {
                onProgress(-1)
                return false
            }
            val total = conn.contentLengthLong
            var read = 0L
            conn.inputStream.use { input ->
                FileOutputStream(dest).use { output ->
                    val buf = ByteArray(8192)
                    var n: Int
                    while (input.read(buf).also { n = it } > 0) {
                        output.write(buf, 0, n)
                        read += n
                        if (total > 0) onProgress(((read * 100) / total).toInt())
                    }
                }
            }
            onProgress(100)
            true
        } catch (e: Exception) {
            onProgress(-1)
            false
        }
    }

    fun chmodExec(file: File) {
        try {
            Runtime.getRuntime().exec(arrayOf("chmod", "755", file.absolutePath)).waitFor()
        } catch (_: Exception) {
        }
    }

    fun extractTarGz(archive: File, destDir: File): Boolean {
        return try {
            destDir.mkdirs()
            val pb = ProcessBuilder("tar", "xzf", archive.absolutePath, "-C", destDir.absolutePath)
            pb.redirectErrorStream(true)
            val p = pb.start()
            p.waitFor() == 0
        } catch (_: Exception) {
            false
        }
    }
}
