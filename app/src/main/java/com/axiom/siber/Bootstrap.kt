package com.axiom.siber

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import java.io.File

object Bootstrap {

    fun prefixDir(ctx: Context): File {
        val dir = File(ctx.filesDir, "usr")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun setupPrefix(ctx: Context) {
        val prefix = prefixDir(ctx)
        listOf("bin", "etc", "lib", "tmp", "var", "share").forEach {
            File(prefix, it).mkdirs()
        }
        val tmp = File(prefix, "tmp")
        tmp.setWritable(true, false)
    }

    fun hasStoragePermission(ctx: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            true
        }
    }

    fun requestStoragePermission(ctx: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
                intent.data = Uri.parse("package:${ctx.packageName}")
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                ctx.startActivity(intent)
            } catch (_: Exception) {
                val fallback = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                ctx.startActivity(fallback)
            }
        }
    }

    fun sdcardPath(): String = "/storage/emulated/0"
}
