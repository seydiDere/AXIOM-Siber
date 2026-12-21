package com.axiom.siber

import android.content.Context
import java.io.File

data class Tool(
    val id: String,
    val name: String,
    val url: String,
    val archive: Boolean,
    val executable: String
)

object ToolManager {

    val tools = listOf(
        Tool(
            id = "busybox",
            name = "BusyBox (temel UNIX komutlari)",
            url = "https://busybox.net/downloads/binaries/1.35.0-arm64-linux-musl/busybox",
            archive = false,
            executable = "busybox"
        ),
        Tool(
            id = "sqlmap",
            name = "SQLMap (SQL injection tarayici)",
            url = "https://github.com/sqlmapproject/sqlmap/archive/refs/heads/master.tar.gz",
            archive = true,
            executable = "sqlmap-master/sqlmap.py"
        ),
        Tool(
            id = "nmap",
            name = "Nmap (port tarayici)",
            url = "https://github.com/nmap/nmap/archive/refs/heads/master.tar.gz",
            archive = true,
            executable = "nmap-master/nmap"
        )
    )

    fun toolDir(ctx: Context): File {
        val d = File(Bootstrap.prefixDir(ctx), "opt")
        if (!d.exists()) d.mkdirs()
        return d
    }

    fun isInstalled(ctx: Context, tool: Tool): Boolean {
        return File(toolDir(ctx), tool.executable).exists()
    }

    fun install(ctx: Context, tool: Tool, onStatus: (String) -> Unit): Boolean {
        val dir = toolDir(ctx)
        val tmp = File(ctx.filesDir, "tmp_download")
        tmp.mkdirs()

        onStatus("Indiriliyor: ${tool.name}")
        val fileName = if (tool.archive) "${tool.id}.tar.gz" else tool.id
        val dest = File(tmp, fileName)

        val err = Downloader.download(tool.url, dest) { p ->
            if (p >= 0) onStatus("Indiriliyor: %$p") else onStatus("Baglanti kesildi")
        }
        if (err != null || !dest.exists() || dest.length() == 0L) {
            onStatus("Indirme basarisiz: ${err ?: "bos dosya"}")
            return false
        }

        if (tool.archive) {
            onStatus("Cikartiliyor: ${tool.name}")
            val ok2 = Downloader.extractTarGz(dest, dir)
            if (!ok2) {
                onStatus("Cikartma basarisiz")
                return false
            }
        } else {
            val target = File(dir, tool.executable)
            dest.copyTo(target, overwrite = true)
            Downloader.chmodExec(target)
        }

        dest.delete()
        onStatus("Kuruldu: ${tool.name}")
        return true
    }
}
