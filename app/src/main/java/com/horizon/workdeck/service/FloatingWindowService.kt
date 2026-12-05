package com.horizon.workdeck.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.horizon.workdeck.MainActivity
import com.horizon.workdeck.R
import com.horizon.workdeck.data.LocalStorageRepository
import com.horizon.workdeck.window.BaseFloatingWindow
import com.horizon.workdeck.window.BrowserFloatingWindow
import com.horizon.workdeck.window.CalculatorFloatingWindow
import com.horizon.workdeck.window.NotesFloatingWindow
import com.horizon.workdeck.window.ShortcutBubbleWindow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

enum class WindowType {
    BROWSER, NOTES, CALCULATOR, APP_BUBBLE
}

class FloatingWindowService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var storageRepository: LocalStorageRepository

    private val activeWindows = ConcurrentHashMap<String, BaseFloatingWindow>()

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        storageRepository = LocalStorageRepository(this)
        createNotificationChannel()
        startForegroundServiceSafely()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        when (intent?.action) {
            ACTION_OPEN_WINDOW -> {
                val typeName = intent.getStringExtra(EXTRA_WINDOW_TYPE)
                val type = runCatching { WindowType.valueOf(typeName ?: "") }.getOrNull()
                if (type != null) {
                    spawnNewWindow(type)
                }
            }

            ACTION_TOGGLE_VISIBILITY -> {
                val nextHiddenState = !_areWindowsHidden.value
                _areWindowsHidden.value = nextHiddenState
                activeWindows.values.forEach { it.setGlobalVisibility(nextHiddenState) }
                updateNotification()
            }

            ACTION_CLOSE_ALL -> {
                closeAllWindows()
                stopSelf()
            }
        }

        return START_STICKY
    }

    private fun spawnNewWindow(type: WindowType) {
        if (_areWindowsHidden.value) {
            _areWindowsHidden.value = false
            activeWindows.values.forEach { it.setGlobalVisibility(false) }
        }

        val onClosed: (String) -> Unit = { closedId ->
            activeWindows.remove(closedId)
            _activeWindowCount.value = activeWindows.size
            if (activeWindows.isEmpty()) {
                stopSelf()
            } else {
                updateNotification()
            }
        }

        val newWindow: BaseFloatingWindow = when (type) {
            WindowType.BROWSER -> BrowserFloatingWindow(this, windowManager, onClosed)
            WindowType.NOTES -> NotesFloatingWindow(this, windowManager, storageRepository, onClosed)
            WindowType.CALCULATOR -> CalculatorFloatingWindow(this, windowManager, onClosed)
            WindowType.APP_BUBBLE -> ShortcutBubbleWindow(this, windowManager, onClosed)
        }

        activeWindows[newWindow.windowId] = newWindow
        newWindow.show()
        _activeWindowCount.value = activeWindows.size
        updateNotification()
    }

    private fun closeAllWindows() {
        val snapshot = activeWindows.values.toList()
        activeWindows.clear()
        snapshot.forEach { it.close() }
        _activeWindowCount.value = 0
        _areWindowsHidden.value = false
    }

    private fun startForegroundServiceSafely() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification())
    }

    private fun buildNotification(): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val toggleIntent = PendingIntent.getBroadcast(
            this,
            1,
            Intent(this, WindowControlReceiver::class.java).apply {
                action = ACTION_TOGGLE_VISIBILITY
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val closeAllIntent = PendingIntent.getBroadcast(
            this,
            2,
            Intent(this, WindowControlReceiver::class.java).apply {
                action = ACTION_CLOSE_ALL
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val toggleLabel = if (_areWindowsHidden.value) "Tampilkan Semua" else "Sembunyikan Semua"
        val count = activeWindows.size

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_browser)
            .setContentTitle("HorizonDeck Aktif ($count Jendela)")
            .setContentText("Ketuk untuk membuka panel atau atur visibilitas jendela")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openAppIntent)
            .addAction(0, toggleLabel, toggleIntent)
            .addAction(0, "Tutup Semua", closeAllIntent)
            .build()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "HorizonDeck Background Service",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Menjaga jendela mengambang tetap stabil di latar belakang"
            setShowBadge(false)
        }
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(channel)
    }

    override fun onDestroy() {
        closeAllWindows()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_OPEN_WINDOW = "com.horizon.workdeck.ACTION_OPEN_WINDOW"
        const val ACTION_TOGGLE_VISIBILITY = "com.horizon.workdeck.ACTION_TOGGLE_VISIBILITY"
        const val ACTION_CLOSE_ALL = "com.horizon.workdeck.ACTION_CLOSE_ALL"
        const val EXTRA_WINDOW_TYPE = "extra_window_type"

        private const val CHANNEL_ID = "horizondeck_fgs_channel"
        private const val NOTIFICATION_ID = 1042

        private val _activeWindowCount = MutableStateFlow(0)
        val activeWindowCount: StateFlow<Int> = _activeWindowCount.asStateFlow()

        private val _areWindowsHidden = MutableStateFlow(false)
        val areWindowsHidden: StateFlow<Boolean> = _areWindowsHidden.asStateFlow()

        fun launchWindow(context: Context, type: WindowType) {
            val intent = Intent(context, FloatingWindowService::class.java).apply {
                action = ACTION_OPEN_WINDOW
                putExtra(EXTRA_WINDOW_TYPE, type.name)
            }
            context.startForegroundService(intent)
        }

        fun sendCommand(context: Context, actionCommand: String) {
            val intent = Intent(context, FloatingWindowService::class.java).apply {
                action = actionCommand
            }
            context.startForegroundService(intent)
        }
    }
}
