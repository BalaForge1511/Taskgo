package com.taskgo.app

import android.app.NotificationManager
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

class CallActivity : ComponentActivity() {
    private val timer = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handle(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    private fun handle(i: Intent) {
        val id = i.data?.lastPathSegment?.toIntOrNull() ?: return finish()
        fun end(answer: Boolean) {
            getSystemService(NotificationManager::class.java)
                .cancel(ReminderWorker.CALL_ID + id)
            if (answer) startActivity(
                Intent(this, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            finish()
        }
        if (i.action == "ANSWER") return end(true)
        if (i.action == "DECLINE") return end(false)

        timer.removeCallbacksAndMessages(null)
        timer.postDelayed({ finish() }, 30_000)
        val title = i.getStringExtra("title").orEmpty()

        setContent {
            MaterialTheme(darkColorScheme(background = Color(0xFF0D1026))) {
                Surface(Modifier.fillMaxSize()) {
                    Column(
                        Modifier.safeDrawingPadding().padding(32.dp),
                        Arrangement.SpaceBetween,
                        Alignment.CenterHorizontally
                    ) {
                        Text("TaskGo reminder", color = Color(0xFFD4AF5A))
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            TGLogo(Modifier.size(120.dp))
                            Text(
                                title,
                                style = MaterialTheme.typography.headlineLarge,
                                textAlign = TextAlign.Center
                            )
                            Text("This task is overdue. You can finish it.")
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                            Button(
                                onClick = { end(false) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFD64550),
                                    contentColor = Color.White)
                            ) { Text("Decline") }
                            Button(
                                onClick = { end(true) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF2E9E62),
                                    contentColor = Color.White)
                            ) { Text("Answer") }
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        timer.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
