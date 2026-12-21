package com.axiom.siber

import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

object Downloader {

    fun download(url: String, dest: File, onProgress: (Int) -> Unit = {}): String? {
        return try {
            dest.parentFile?.mkdirs()
            var currentUrl = url
            var redirects = 0
            var conn: HttpURLConnection

            while (true) {
                conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 30000
                    readTimeout = 60000
                    instanceFollowRedirects = false
                    setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) AXIOM-Siber/1.0")
                    setRequestProperty("Accept", "*/*")
                }
                conn.connect()
                val code = conn.responseCode
                if (code in 300..399) {
                    val loc = conn.getHeaderField("Location")
                    conn.disconnect()
                    if (loc.isNullOrEmpty() || redirects > 10) return "Redirect hatasi ($code)"
                    currentUrl = if (loc.startsWith("http")) loc else URL(URL(currentUrl), loc).toString()
                    redirects++
                    continue
                }
                break
            }

            val code = conn.responseCode
            if (code !in 200..299) {
                onProgress(-1)
                val err = conn.errorStream?.bufferedReader()?.use { it.readText() }?.take(200) ?: ""
                conn.disconnect()
                return "HTTP $code $err"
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
            conn.disconnect()
            onProgress(100)
            null
        } catch (e: Exception) {
            onProgress(-1)
            "${e.javaClass.simpleName}: ${e.message}"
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
