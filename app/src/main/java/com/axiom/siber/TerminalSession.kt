package com.axiom.siber

import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter

class TerminalSession(private val onLine: (String) -> Unit) {

    private val process: Process = ProcessBuilder("/system/bin/sh")
        .redirectErrorStream(true)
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

    fun close() {
        try {
            process.destroy()
        } catch (_: Exception) {
        }
    }
}
