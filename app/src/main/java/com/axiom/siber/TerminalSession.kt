package com.axiom.siber

import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter

class TerminalSession(
    workingDir: File,
    private val onLine: (String) -> Unit
) {
    private val process: Process = ProcessBuilder("/system/bin/sh")
        .directory(workingDir)
        .redirectErrorStream(true)
        .apply {
            environment()["HOME"] = workingDir.absolutePath
            environment()["TERM"] = "xterm-256color"
            environment()["PATH"] = "/system/bin:/system/xbin:/sbin:/data/local/tmp:/su/bin"
            environment()["PS1"] = "\\u@axiom:\\w\\$ "
            environment()["LANG"] = "en_US.UTF-8"
        }
        .start()

    private val writer = OutputStreamWriter(process.outputStream)

    init {
        Thread {
            try {
                val reader = BufferedReader(InputStreamReader(process.inputStream))
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    onLine(line!!)
                }
            } catch (_: Exception) {
            }
        }.start()
    }

    fun send(cmd: String) {
        try {
            writer.write(cmd + "\n")
            writer.flush()
        } catch (e: Exception) {
            onLine("[hata: ${e.message}]")
        }
    }

    fun sendRaw(data: String) {
        try {
            writer.write(data)
            writer.flush()
        } catch (_: Exception) {
        }
    }

    fun close() {
        try {
            process.destroy()
        } catch (_: Exception) {
        }
    }
}
