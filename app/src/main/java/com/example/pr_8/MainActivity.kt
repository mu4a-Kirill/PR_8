package com.example.pr_8

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.pr_8.data.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {
    private val db by lazy { AppDatabase.getInstance(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val statusText = findViewById<TextView>(R.id.statusText)
        val runButton = findViewById<Button>(R.id.runScriptButton)

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                db.openHelper.writableDatabase
                withContext(Dispatchers.Main) {
                    statusText.setText(R.string.status_ready)
                    runButton.isEnabled = true
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    statusText.text = getString(R.string.status_error, e.message)
                }
            }
        }

        runButton.setOnClickListener {
            runButton.isEnabled = false
            statusText.setText(R.string.status_running)
            lifecycleScope.launch(Dispatchers.IO) {
                try {
                    Console(db).run(Console.verificationScript)
                    withContext(Dispatchers.Main) {
                        statusText.setText(R.string.status_done)
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        statusText.text = getString(R.string.status_error, e.message)
                    }
                } finally {
                    withContext(Dispatchers.Main) {
                        runButton.isEnabled = true
                    }
                }
            }
        }
    }
}
