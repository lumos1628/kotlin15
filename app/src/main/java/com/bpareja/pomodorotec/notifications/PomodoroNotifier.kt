package com.bpareja.pomodorotec.notifications

import android.annotation.SuppressLint
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.graphics.Color
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.bpareja.pomodorotec.MainActivity
import com.bpareja.pomodorotec.PomodoroReceiver
import com.bpareja.pomodorotec.R
import com.bpareja.pomodorotec.pomodoro.Phase
import kotlin.math.roundToInt

object PomodoroNotifier {

    private const val PROGRESS_MAX = 100

    private const val REQUEST_CONTENT = 20
    private const val REQUEST_ALERT_CONTENT = 21
    private const val REQUEST_PAUSE = 30
    private const val REQUEST_RESUME = 31
    private const val REQUEST_STOP = 32
    private const val REQUEST_SKIP = 33

    private val FOCUS_COLOR = Color.rgb(178, 34, 34)
    private val BREAK_COLOR = Color.rgb(46, 139, 87)

    fun updateProgressNotification(
        context: Context,
        phase: Phase,
        timeLeft: String,
        progress: Float,
        isRunning: Boolean,
        completedPomodoros: Int
    ) {
        val builder = NotificationCompat.Builder(context, MainActivity.CHANNEL_ID_PROGRESS)
            .setSmallIcon(smallIconFor(phase))
            .setContentTitle(titleFor(phase, isRunning))
            .setContentText("Restan $timeLeft")
            .setSubText("🍅 Pomodoros completados: $completedPomodoros")
            .setContentIntent(activityPendingIntent(context, REQUEST_CONTENT))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setAutoCancel(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setColor(colorFor(phase))
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setProgress(PROGRESS_MAX, progressPercent(progress), false)

        if (isRunning) {
            builder.addAction(
                R.drawable.baseline_pause_circle_24,
                "Pausar",
                broadcastPendingIntent(context, REQUEST_PAUSE, "PAUSE_TIMER")
            )
        } else {
            builder.addAction(
                R.drawable.ic_resume,
                "Reanudar",
                broadcastPendingIntent(context, REQUEST_RESUME, "RESUME_TIMER")
            )
        }

        builder.addAction(
            R.drawable.ic_stop,
            "Terminar",
            broadcastPendingIntent(context, REQUEST_STOP, "END_TIMER")
        )

        if (phase == Phase.BREAK) {
            builder.addAction(
                R.drawable.ic_skip,
                "Saltar descanso",
                broadcastPendingIntent(context, REQUEST_SKIP, "SKIP_BREAK")
            )
        }

        notifySafely(context, MainActivity.NOTIFICATION_ID, builder.build())
    }

    fun showPhaseFinishedNotification(
        context: Context,
        finishedPhase: Phase,
        completedPomodoros: Int
    ) {
        val focusFinished = finishedPhase == Phase.FOCUS

        val title = if (focusFinished) {
            "✅ ¡Pomodoro #$completedPomodoros completado!"
        } else {
            "⏰ Se acabó el descanso"
        }

        val message = if (focusFinished) {
            "Tómate 5 minutos de descanso ☕"
        } else {
            "Vuelve a concentrarte 🎯"
        }

        val summary = if (focusFinished) {
            "Pomodoro completado. Buen trabajo."
        } else {
            "Descanso terminado. Vuelve al enfoque."
        }

        val imageRes = if (focusFinished) {
            R.drawable.focus_image
        } else {
            R.drawable.break_image
        }

        val bitmap = BitmapFactory.decodeResource(context.resources, imageRes)
        val style = NotificationCompat.BigPictureStyle()
            .bigPicture(bitmap)
            .setSummaryText(summary)

        val builder = NotificationCompat.Builder(context, MainActivity.CHANNEL_ID_ALERTS)
            .setSmallIcon(smallIconFor(finishedPhase))
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(style)
            .setContentIntent(activityPendingIntent(context, REQUEST_ALERT_CONTENT))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setColor(colorFor(finishedPhase))
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setVibrate(longArrayOf(0, 250, 150, 250))
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))

        notifySafely(context, MainActivity.NOTIFICATION_ID_ALERT, builder.build())
    }

    fun cancelProgressNotification(context: Context) {
        NotificationManagerCompat.from(context).cancel(MainActivity.NOTIFICATION_ID)
    }

    private fun titleFor(phase: Phase, isRunning: Boolean): String = when (phase) {
        Phase.FOCUS -> if (isRunning) {
            "🎯 Concentración iniciada"
        } else {
            "⏸️ Concentración en pausa"
        }

        Phase.BREAK -> if (isRunning) {
            "☕ Descanso iniciado"
        } else {
            "⏸️ Descanso en pausa"
        }
    }

    private fun smallIconFor(phase: Phase): Int = when (phase) {
        Phase.FOCUS -> R.drawable.baseline_center_focus_strong_24
        Phase.BREAK -> R.drawable.baseline_free_breakfast_24
    }

    private fun colorFor(phase: Phase): Int = when (phase) {
        Phase.FOCUS -> FOCUS_COLOR
        Phase.BREAK -> BREAK_COLOR
    }

    private fun progressPercent(progress: Float): Int =
        (progress.coerceIn(0f, 1f) * PROGRESS_MAX).roundToInt()

    private fun activityPendingIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun broadcastPendingIntent(
        context: Context,
        requestCode: Int,
        action: String
    ): PendingIntent {
        val intent = Intent(context, PomodoroReceiver::class.java).apply {
            this.action = action
        }

        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    @SuppressLint("MissingPermission")
    private fun notifySafely(context: Context, notificationId: Int, notification: Notification) {
        if (!canPostNotifications(context)) return

        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
        }
    }

    private fun canPostNotifications(context: Context): Boolean {
        val permissionGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        return permissionGranted &&
            NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
}
