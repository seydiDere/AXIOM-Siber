package com.axiom.siber

import android.app.AlertDialog
import android.content.SharedPreferences
import android.os.Bundle
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.io.File
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private lateinit var tvOutput: TextView
    private lateinit var etInput: EditText
    private lateinit var scrollView: ScrollView
    private lateinit var session: TerminalSession
    private lateinit var prefs: SharedPreferences

    private val history = mutableListOf<String>()
    private var historyIndex = -1
    private val executor = Executors.newSingleThreadExecutor()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvOutput = findViewById(R.id.tvOutput)
        etInput = findViewById(R.id.etInput)
        scrollView = findViewById(R.id.scrollView)
        val btnSend: Button = findViewById(R.id.btnSend)
        val btnCtrlC: Button = findViewById(R.id.btnCtrlC)
        val btnCtrlL: Button = findViewById(R.id.btnCtrlL)
        val btnCtrlD: Button = findViewById(R.id.btnCtrlD)
        val btnTools: Button = findViewById(R.id.btnTools)

        prefs = getSharedPreferences("axiom", MODE_PRIVATE)
        val savedHistory = prefs.getString("history", "") ?: ""
        if (savedHistory.isNotEmpty()) {
            history.addAll(savedHistory.split("\n").filter { it.isNotBlank() })
        }

        Bootstrap.setupPrefix(this)
        val prefix = Bootstrap.prefixDir(this)
        val workDir = filesDir

        tvOutput.append(AnsiParser.parse("\u001B[36mAXIOM Siber v0.4\u001B[0m\n"))
        tvOutput.append(AnsiParser.parse("\u001B[32mKabuk:\u001B[0m /system/bin/sh\n"))
        tvOutput.append(AnsiParser.parse("\u001B[32mDizin:\u001B[0m ${workDir.absolutePath}\n"))
        tvOutput.append(AnsiParser.parse("\u001B[32mPREFIX:\u001B[0m ${prefix.absolutePath}\n"))
        tvOutput.append(AnsiParser.parse("\u001B[33mAraclar:\u001B[0m 'Araclar' butonundan yukleyebilirsin\n"))
        tvOutput.append("────────────────────────\n\n")

        session = TerminalSession(workDir) { line ->
            runOnUiThread {
                tvOutput.append(AnsiParser.parse(line + "\n"))
                scrollView.post { scrollView.fullScroll(ScrollView.FOCUS_DOWN) }
            }
        }

        btnSend.setOnClickListener { sendCommand() }

        etInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                sendCommand()
                true
            } else false
        }

        etInput.setOnKeyListener { _, keyCode, event ->
            if (event.action == KeyEvent.ACTION_DOWN) {
                when (keyCode) {
                    KeyEvent.KEYCODE_DPAD_UP -> { navigateHistory(-1); true }
                    KeyEvent.KEYCODE_DPAD_DOWN -> { navigateHistory(1); true }
                    else -> false
                }
            } else false
        }

        btnCtrlC.setOnClickListener {
            session.sendRaw("\u0003")
            tvOutput.append("^C\n")
            scrollView.post { scrollView.fullScroll(ScrollView.FOCUS_DOWN) }
        }

        btnCtrlL.setOnClickListener {
            session.sendRaw("\u000C")
            tvOutput.text = ""
            tvOutput.append(AnsiParser.parse("\u001B[36mAXIOM Siber v0.4\u001B[0m\n"))
            tvOutput.append("────────────────────────\n\n")
        }

        btnCtrlD.setOnClickListener { session.sendRaw("\u0004") }
        btnTools.setOnClickListener { showToolsDialog() }
    }

    private fun showToolsDialog() {
        val items = ToolManager.tools.map { tool ->
            val status = if (ToolManager.isInstalled(this, tool)) " [KURULU]" else ""
            "${tool.name}$status"
        }.toTypedArray()

        AlertDialog.Builder(this)
            .setTitle("Araclar")
            .setItems(items) { _, which ->
                val tool = ToolManager.tools[which]
                if (ToolManager.isInstalled(this, tool)) {
                    tvOutput.append(AnsiParser.parse("\u001B[32m${tool.name} zaten kurulu.\u001B[0m\n"))
                    scrollView.post { scrollView.fullScroll(ScrollView.FOCUS_DOWN) }
                    return@setItems
                }
                tvOutput.append(AnsiParser.parse("\u001B[33m${tool.name} kuruluyor...\u001B[0m\n"))
                executor.execute {
                    ToolManager.install(this, tool) { status ->
                        runOnUiThread {
                            tvOutput.append(AnsiParser.parse("  $status\n"))
                            scrollView.post { scrollView.fullScroll(ScrollView.FOCUS_DOWN) }
                        }
                    }
                }
            }
            .setNegativeButton("Kapat", null)
            .show()
    }

    private fun navigateHistory(direction: Int) {
        if (history.isEmpty()) return
        if (historyIndex == -1) historyIndex = history.size
        historyIndex = (historyIndex + direction).coerceIn(0, history.size)
        etInput.setText(if (historyIndex < history.size) history[historyIndex] else "")
        etInput.setSelection(etInput.text.length)
    }

    private fun sendCommand() {
        val cmd = etInput.text.toString().trim()
        if (cmd.isBlank()) return

        if (cmd == "izin") {
            tvOutput.append(AnsiParser.parse("\u001B[33mDepolama izni isteniyor...\u001B[0m\n"))
            Bootstrap.requestStoragePermission(this)
            etInput.setText("")
            scrollView.post { scrollView.fullScroll(ScrollView.FOCUS_DOWN) }
            return
        }

        tvOutput.append(AnsiParser.parse("\u001B[36m$ $cmd\u001B[0m\n"))
        session.send(cmd)
        etInput.setText("")

        if (history.lastOrNull() != cmd) {
            history.add(cmd)
            prefs.edit().putString("history", history.joinToString("\n")).apply()
        }
        historyIndex = history.size
        scrollView.post { scrollView.fullScroll(ScrollView.FOCUS_DOWN) }
    }

    override fun onDestroy() {
        super.onDestroy()
        session.close()
        executor.shutdownNow()
    }
}
