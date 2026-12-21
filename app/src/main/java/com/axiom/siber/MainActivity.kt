package com.axiom.siber

import android.os.Bundle
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var tvOutput: TextView
    private lateinit var etInput: EditText
    private lateinit var scrollView: ScrollView
    private lateinit var session: TerminalSession

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvOutput = findViewById(R.id.tvOutput)
        etInput = findViewById(R.id.etInput)
        scrollView = findViewById(R.id.scrollView)
        val btnSend: Button = findViewById(R.id.btnSend)

        val workDir = filesDir
        tvOutput.append("AXIOM Siber v0.1\n")
        tvOutput.append("Kabuk: /system/bin/sh\n")
        tvOutput.append("Dizin: ${workDir.absolutePath}\n")
        tvOutput.append("────────────────────────\n\n")

        session = TerminalSession(workDir) { line ->
            runOnUiThread {
                tvOutput.append(line + "\n")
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
    }

    private fun sendCommand() {
        val cmd = etInput.text.toString()
        if (cmd.isBlank()) return
        tvOutput.append("$ $cmd\n")
        session.send(cmd)
        etInput.setText("")
        scrollView.post { scrollView.fullScroll(ScrollView.FOCUS_DOWN) }
    }

    override fun onDestroy() {
        super.onDestroy()
        session.close()
    }
}
