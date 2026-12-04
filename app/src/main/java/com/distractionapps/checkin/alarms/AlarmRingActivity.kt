package com.distractionapps.checkin.alarms

import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.distractionapps.checkin.ui.common.AppButton
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinText
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinTheme
import com.distractionapps.checkin.ui.theme.CheckinType
import dagger.hilt.android.AndroidEntryPoint
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** UI de alarma a pantalla completa: suena incluso con el móvil bloqueado o en silencio. */
@AndroidEntryPoint
class AlarmRingActivity : ComponentActivity() {

    private var alarmId: String = ""
    private val dismissReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.getStringExtra(AlarmForegroundService.EXTRA_ALARM_ID) == alarmId) finish()
        }
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showOverLockScreen()

        alarmId = intent.getStringExtra(AlarmForegroundService.EXTRA_ALARM_ID) ?: ""
        val label = intent.getStringExtra(AlarmForegroundService.EXTRA_LABEL) ?: "Alarma"

        val filter = IntentFilter(AlarmForegroundService.ACTION_DISMISS_RING)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(dismissReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(dismissReceiver, filter)
        }

        setContent {
            CheckinTheme {
                AlarmRingScreen(
                    label = label,
                    onStop = { ContextCompat.startForegroundService(this, AlarmForegroundService.stopIntent(this, alarmId)) },
                    onSnooze = { ContextCompat.startForegroundService(this, AlarmForegroundService.snoozeIntent(this, alarmId)) },
                )
            }
        }
    }

    private fun showOverLockScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            (getSystemService(KEYGUARD_SERVICE) as? KeyguardManager)?.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    android.view.WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    android.view.WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD,
            )
        }
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(dismissReceiver) }
        super.onDestroy()
    }
}

@Composable
private fun AlarmRingScreen(label: String, onStop: () -> Unit, onSnooze: () -> Unit) {
    val time = remember { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()) }
    Column(
        modifier = Modifier.fillMaxSize().padding(CheckinSpacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(time, style = CheckinType.title.copy(fontSize = 64.sp, color = CheckinText))
        Text(label, style = CheckinType.heading.copy(color = CheckinTextMuted), modifier = Modifier.padding(top = CheckinSpacing.sm))
        Spacer(Modifier.height(CheckinSpacing.xxl))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.lg)) {
            AppButton(label = "Posponer 9 min", onClick = onSnooze, modifier = Modifier.weight(1f), variant = com.distractionapps.checkin.ui.common.ButtonVariant.SECONDARY)
            AppButton(label = "Detener", onClick = onStop, modifier = Modifier.weight(1f))
        }
    }
}
