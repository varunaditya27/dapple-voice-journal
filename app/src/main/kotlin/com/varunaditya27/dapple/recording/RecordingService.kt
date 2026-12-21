package com.varunaditya27.dapple.recording

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.varunaditya27.dapple.DappleApplication
import com.varunaditya27.dapple.MainActivity
import com.varunaditya27.dapple.R
import com.varunaditya27.dapple.core.time.formatDuration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Keeps the process alive and visible while recording. All recording logic lives in
 * [RecordingManager]; this class only hosts it, shows the notification and reacts to audio focus.
 */
class RecordingService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val manager get() = (application as DappleApplication).container.recording
    private var focusRequest: AudioFocusRequest? = null
    private var running: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> begin()
            ACTION_PAUSE -> scope.launch { manager.pause() }
            ACTION_RESUME -> scope.launch { manager.resume() }
            ACTION_STOP -> scope.launch { manager.stop() }
        }
        return START_NOT_STICKY
    }

    // The type constant is inlined at compile time, and ServiceCompat ignores it before Android 10.
    @SuppressLint("InlinedApi")
    private fun begin() {
        if (running?.isActive == true) return
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            stopSelf()
            return
        }
        createChannel()
        ServiceCompat.startForeground(
            this, NOTIFICATION_ID, notification(RecordingState.Preparing), ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE,
        )
        running = scope.launch {
            requestFocus()
            manager.start()
            manager.state
                .map { it to ((it as? RecordingState.Recording)?.elapsedMs ?: (it as? RecordingState.Paused)?.elapsedMs ?: 0L) / 1000 }
                .distinctUntilChanged()
                .collect { (state, _) ->
                    if (!state.isActive) {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                        return@collect
                    }
                    getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification(state))
                }
        }
    }

    private fun requestFocus() {
        val audio = getSystemService(AudioManager::class.java)
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build(),
            )
            .setOnAudioFocusChangeListener { change ->
                if (change == AudioManager.AUDIOFOCUS_LOSS || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
                    scope.launch { manager.pause() }
                }
            }
            .build()
        focusRequest = request
        audio.requestAudioFocus(request)
    }

    private fun notification(state: RecordingState): Notification {
        val paused = state is RecordingState.Paused
        val elapsed = when (state) {
            is RecordingState.Recording -> state.elapsedMs
            is RecordingState.Paused -> state.elapsedMs
            else -> 0L
        }
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(if (paused) R.string.notif_paused else R.string.notif_recording))
            .setContentText(formatDuration(elapsed))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(activity(MainActivity.ACTION_OPEN_RECORDING, 0))
        if (state is RecordingState.Recording || paused) {
            builder
                .addAction(0, getString(if (paused) R.string.record_resume else R.string.record_pause), service(if (paused) ACTION_RESUME else ACTION_PAUSE, 1))
                .addAction(0, getString(R.string.notif_stop), service(ACTION_STOP, 2))
                .addAction(0, getString(R.string.record_discard), activity(MainActivity.ACTION_CONFIRM_DISCARD, 3))
        }
        return builder.build()
    }

    private fun service(action: String, code: Int) = PendingIntent.getService(
        this, code, Intent(this, RecordingService::class.java).setAction(action), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun activity(action: String, code: Int) = PendingIntent.getActivity(
        this, code,
        Intent(this, MainActivity::class.java).setAction(action).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun createChannel() {
        val channel = NotificationChannel(CHANNEL_ID, getString(R.string.notif_channel_recording), NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    override fun onDestroy() {
        focusRequest?.let { getSystemService(AudioManager::class.java).abandonAudioFocusRequest(it) }
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "recording"
        private const val NOTIFICATION_ID = 1
        const val ACTION_START = "com.varunaditya27.dapple.START"
        private const val ACTION_PAUSE = "com.varunaditya27.dapple.PAUSE"
        private const val ACTION_RESUME = "com.varunaditya27.dapple.RESUME"
        private const val ACTION_STOP = "com.varunaditya27.dapple.STOP"

        /** Must be called from a visible, user-initiated screen: Android blocks starting the microphone from the background. */
        fun start(context: Context) {
            ContextCompat.startForegroundService(context, Intent(context, RecordingService::class.java).setAction(ACTION_START))
        }
    }
}
