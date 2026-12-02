package com.bpareja.pomodorotec.pomodoro

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.CountDownTimer
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.bpareja.pomodorotec.notifications.PomodoroNotifier
import com.bpareja.pomodorotec.utils.DataSyncManager

enum class Phase {
    FOCUS,
    BREAK
}

class PomodoroViewModel(application: Application) : AndroidViewModel(application) {

    init {
        instance = this
    }

    companion object {
        internal var instance: PomodoroViewModel? = null

        fun skipBreak() {
            instance?.startFocusSession()
        }
    }

    private val context = getApplication<Application>().applicationContext

    private val _timeLeft = MutableLiveData("25:00")
    val timeLeft: LiveData<String> = _timeLeft

    private val _isRunning = MutableLiveData(false)
    val isRunning: LiveData<Boolean> = _isRunning

    private val _currentPhase = MutableLiveData(Phase.FOCUS)
    val currentPhase: LiveData<Phase> = _currentPhase

    private val _isSkipBreakButtonVisible = MutableLiveData(false)
    val isSkipBreakButtonVisible: LiveData<Boolean> = _isSkipBreakButtonVisible

    private val _progress = MutableLiveData(0f)
    val progress: LiveData<Float> = _progress

    private val _completedPomodoros = MutableLiveData(0)
    val completedPomodoros: LiveData<Int> = _completedPomodoros

    private var countDownTimer: CountDownTimer? = null
    private var totalTimeInMillis: Long = 25 * 60 * 1000L
    private var timeRemainingInMillis: Long = 25 * 60 * 1000L

    fun startFocusSession() {
        countDownTimer?.cancel()

        _currentPhase.value = Phase.FOCUS
        timeRemainingInMillis = 25 * 60 * 1000L
        totalTimeInMillis = timeRemainingInMillis
        _timeLeft.value = "25:00"
        _progress.value = 0f
        _isSkipBreakButtonVisible.value = false

        updateWidgetData()
        startTimer()
    }

    private fun startBreakSession() {
        _currentPhase.value = Phase.BREAK
        timeRemainingInMillis = 5 * 60 * 1000L
        totalTimeInMillis = timeRemainingInMillis
        _timeLeft.value = "05:00"
        _progress.value = 0f
        _isSkipBreakButtonVisible.value = true

        updateWidgetData()
        startTimer()
    }

    fun startTimer() {
        countDownTimer?.cancel()

        _isRunning.value = true
        refreshNotification()

        countDownTimer = object : CountDownTimer(timeRemainingInMillis, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                timeRemainingInMillis = millisUntilFinished

                val minutes = (millisUntilFinished / 1000) / 60
                val seconds = (millisUntilFinished / 1000) % 60

                _timeLeft.value = String.format("%02d:%02d", minutes, seconds)
                _progress.value =
                    1f - (millisUntilFinished.toFloat() / totalTimeInMillis.toFloat())

                updateWidgetData()
                refreshNotification()
            }

            override fun onFinish() {
                _isRunning.value = false
                _progress.value = 1f

                when (_currentPhase.value) {
                    Phase.FOCUS -> {
                        _completedPomodoros.value =
                            (_completedPomodoros.value ?: 0) + 1

                        PomodoroNotifier.showPhaseFinishedNotification(
                            context = context,
                            finishedPhase = Phase.FOCUS,
                            completedPomodoros = _completedPomodoros.value ?: 0
                        )

                        startBreakSession()
                    }

                    Phase.BREAK -> {
                        PomodoroNotifier.showPhaseFinishedNotification(
                            context = context,
                            finishedPhase = Phase.BREAK,
                            completedPomodoros = _completedPomodoros.value ?: 0
                        )

                        startFocusSession()
                    }

                    null -> Unit
                }
            }
        }.start()
    }

    fun updateDurations(sessionDuration: Int, breakDuration: Int) {
        DataSyncManager.sendPomodoroData(
            context = getApplication<Application>(),
            sessionDuration = sessionDuration,
            breakDuration = breakDuration
        )
    }

    fun updateTimerData() {
        DataSyncManager.sendPomodoroData(
            context = getApplication<Application>(),
            sessionDuration = 25,
            breakDuration = 5
        )
    }

    fun pauseTimer() {
        countDownTimer?.cancel()

        _isRunning.value = false

        updateWidgetData()
        refreshNotification()
    }

    fun resetTimer() {
        countDownTimer?.cancel()

        _isRunning.value = false
        _currentPhase.value = Phase.FOCUS
        timeRemainingInMillis = 25 * 60 * 1000L
        totalTimeInMillis = timeRemainingInMillis
        _timeLeft.value = "25:00"
        _progress.value = 0f
        _isSkipBreakButtonVisible.value = false

        PomodoroNotifier.cancelProgressNotification(context)
        updateWidgetData()
    }

    private fun refreshNotification() {
        PomodoroNotifier.updateProgressNotification(
            context = context,
            phase = _currentPhase.value ?: Phase.FOCUS,
            timeLeft = _timeLeft.value ?: "25:00",
            progress = _progress.value ?: 0f,
            isRunning = _isRunning.value == true,
            completedPomodoros = _completedPomodoros.value ?: 0
        )
    }

    private fun updateWidgetData() {
        val prefs = context.getSharedPreferences("pomodoro_prefs", Context.MODE_PRIVATE)

        prefs.edit().apply {
            putString(
                "phase",
                _currentPhase.value?.let {
                    if (it == Phase.FOCUS) "Concentración" else "Descanso"
                } ?: "Concentración"
            )
            putString("timeLeft", _timeLeft.value ?: "25:00")
            putInt(
                "progress",
                ((1f - (timeRemainingInMillis.toFloat() / totalTimeInMillis.toFloat())) * 100)
                    .toInt()
            )
            apply()
        }

        val intent = Intent(
            context,
            com.bpareja.pomodorotec.PomodoroWidgetProvider::class.java
        )
        intent.action = AppWidgetManager.ACTION_APPWIDGET_UPDATE

        val ids = AppWidgetManager.getInstance(context)
            .getAppWidgetIds(
                ComponentName(
                    context,
                    com.bpareja.pomodorotec.PomodoroWidgetProvider::class.java
                )
            )

        intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
        context.sendBroadcast(intent)
    }
}
