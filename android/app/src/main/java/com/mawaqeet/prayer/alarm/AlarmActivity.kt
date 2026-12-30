package com.mawaqeet.prayer.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.mawaqeet.prayer.R
import com.mawaqeet.prayer.core.formatClockTime
import com.mawaqeet.prayer.core.formatMinutesArabic
import com.mawaqeet.prayer.data.SettingsRepository

class AlarmActivity : ComponentActivity() {

    private var closeReceiverRegistered = false

    private val closeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AlarmPlaybackService.ACTION_ALARM_CLOSED) {
                finish()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val filter = IntentFilter(AlarmPlaybackService.ACTION_ALARM_CLOSED)
        ContextCompat.registerReceiver(
            this,
            closeReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        closeReceiverRegistered = true

        val label = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_LABEL) ?: "منبه الصلاة"
        val prayerName = intent.getStringExtra(AlarmScheduler.EXTRA_PRAYER_NAME) ?: ""
        val timingDesc = intent.getStringExtra(AlarmScheduler.EXTRA_TIMING_DESC) ?: ""
        val snoozeMin = intent.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_MINUTES, 10)
        val triggerMs = intent.getLongExtra(AlarmScheduler.EXTRA_TRIGGER_MILLIS, System.currentTimeMillis())
        val flipEnabled = runCatching {
            SettingsRepository(this).loadSettings().flipToStopAdhan
        }.getOrDefault(true)

        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                val pulse = rememberInfiniteTransition(label = "alarm_pulse")
                val scale by pulse.animateFloat(
                    initialValue = 0.94f,
                    targetValue = 1.07f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(950),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "scale"
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF0A3A2E),
                                    Color(0xFF062019),
                                    Color(0xFF031410)
                                )
                            )
                        )
                        .padding(horizontal = 28.dp, vertical = 44.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "مواقيت • تذكير بالصلاة",
                                color = Color(0xFFD9B25F),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = formatClockTime(triggerMs, false),
                                color = Color.White,
                                fontSize = 44.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(148.dp)
                                    .scale(scale)
                                    .background(Color(0x22F0C96D), CircleShape)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.app_logo),
                                    contentDescription = "شعار مواقيت",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(116.dp)
                                        .clip(RoundedCornerShape(28.dp))
                                )
                            }

                            Spacer(modifier = Modifier.height(26.dp))
                            Text(
                                text = label,
                                color = Color.White,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = listOf(prayerName, timingDesc).filter { it.isNotBlank() }.joinToString(" • "),
                                color = Color(0xFFC5DDD4),
                                fontSize = 16.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Surface(
                                color = Color(0x26F0C96D),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(0.8.dp, Color(0x44F0C96D))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ScreenRotation,
                                        contentDescription = null,
                                        tint = Color(0xFFF0C96D),
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = if (flipEnabled) {
                                            "يُغلق تلقائياً بعد انتهاء الأذان أو عند قلب الهاتف"
                                        } else {
                                            "يُغلق تلقائياً فور انتهاء الملف الصوتي"
                                        },
                                        color = Color(0xFFEBDAB0),
                                        fontSize = 11.sp,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Button(
                                onClick = {
                                    startService(
                                        Intent(this@AlarmActivity, AlarmPlaybackService::class.java).apply {
                                            action = AlarmPlaybackService.ACTION_STOP
                                        }
                                    )
                                    finish()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(58.dp),
                                shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFF0C96D),
                                    contentColor = Color(0xFF0A2A21)
                                )
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.AlarmOff, contentDescription = null)
                                    Text("إيقاف الأذان", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    startService(
                                        Intent(this@AlarmActivity, AlarmPlaybackService::class.java).apply {
                                            action = AlarmPlaybackService.ACTION_SNOOZE
                                            putExtras(intent)
                                        }
                                    )
                                    finish()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp),
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, Color(0x66F0C96D)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = Color(0xFFF0C96D)
                                )
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.Snooze, contentDescription = null)
                                    Text(
                                        "غفوة لمدة ${formatMinutesArabic(snoozeMin)}",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        if (closeReceiverRegistered) {
            runCatching { unregisterReceiver(closeReceiver) }
            closeReceiverRegistered = false
        }
        super.onDestroy()
    }
}
