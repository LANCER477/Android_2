package dev.project.app3

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.WallpaperManager
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import kotlinx.coroutines.flow.MutableStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

data class WallpaperPreset(
    val title: String,
    val subtitle: String,
    val topColor: Int,
    val bottomColor: Int,
    val orbPrimary: Int,
    val orbSecondary: Int
)

class WallpaperChangerService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private var executor: ExecutorService? = null
    private var nextIndex = 0
    private var totalChanges = 0

    private val wallpaperRunnable = object : Runnable {
        override fun run() {
            if (!isRunning.value) return

            val indexToApply = nextIndex % WALLPAPER_PRESETS.size
            nextIndex = (indexToApply + 1) % WALLPAPER_PRESETS.size
            val preset = WALLPAPER_PRESETS[indexToApply]

            executor?.execute {
                applyWallpaperPreset(indexToApply, preset)
            }

            handler.postDelayed(this, CHANGE_INTERVAL_MS)
        }
    }

    override fun onCreate() {
        super.onCreate()
        executor = Executors.newSingleThreadExecutor()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopServiceProperly()
                return START_NOT_STICKY
            }

            ACTION_START, null -> {
                if (isRunning.value) {
                    Log.d(TAG, "Сервіс зміни шпалер уже працює")
                    return START_STICKY
                }

                isRunning.value = true
                totalChanges = 0
                changeCount.value = 0

                val initialNotification = createNotification(
                    statusText = "Запуск сервісу... зміна шпалер кожні 10 сек"
                )
                startForegroundCompat(initialNotification)

                handler.removeCallbacks(wallpaperRunnable)
                handler.post(wallpaperRunnable)
                Log.d(TAG, "Сервіс зміни шпалер запущено")
            }
        }
        return START_STICKY
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun applyWallpaperPreset(index: Int, preset: WallpaperPreset) {
        try {
            val wallpaperManager = WallpaperManager.getInstance(applicationContext)
            val displayMetrics = resources.displayMetrics
            val width = displayMetrics.widthPixels.coerceIn(720, 1440)
            val height = displayMetrics.heightPixels.coerceIn(1280, 3120)

            val bitmap = renderWallpaperBitmap(width, height, index, preset)
            try {
                wallpaperManager.setBitmap(
                    bitmap,
                    null,
                    true,
                    WallpaperManager.FLAG_SYSTEM
                )
            } finally {
                bitmap.recycle()
            }

            totalChanges += 1
            currentIndex.value = index
            currentThemeName.value = preset.title
            changeCount.value = totalChanges

            val timeStr = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
            val status = "Шпалери #${index + 1}/${WALLPAPER_PRESETS.size}: ${preset.title} ($timeStr)"
            updateNotification(status)
            Log.d(TAG, "Встановлено шпалери: $status (зміна #$totalChanges)")
        } catch (e: Exception) {
            Log.e(TAG, "Помилка при зміні шпалер", e)
            updateNotification("Помилка зміни шпалер: ${e.localizedMessage ?: "невідома"}")
        }
    }

    private fun renderWallpaperBitmap(
        width: Int,
        height: Int,
        index: Int,
        preset: WallpaperPreset
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // 1. Базовый градиентный фон
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                preset.topColor,
                preset.bottomColor,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // 2. Светящиеся декоративные сферы (aurora orbs)
        val orb1X = width * (0.22f + (index % 3) * 0.25f)
        val orb1Y = height * (0.24f + (index % 2) * 0.14f)
        val orb1Radius = width * 0.65f
        val orb1Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                orb1X, orb1Y, orb1Radius,
                preset.orbPrimary,
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(orb1X, orb1Y, orb1Radius, orb1Paint)

        val orb2X = width * (0.82f - (index % 3) * 0.2f)
        val orb2Y = height * (0.72f - (index % 2) * 0.12f)
        val orb2Radius = width * 0.7f
        val orb2Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                orb2X, orb2Y, orb2Radius,
                preset.orbSecondary,
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(orb2X, orb2Y, orb2Radius, orb2Paint)

        // 3. Тонкие декоративные кольца и звёздочки
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.argb(45, 255, 255, 255)
        }
        canvas.drawCircle(width * 0.5f, height * 0.45f, width * 0.34f, ringPaint)
        canvas.drawCircle(width * 0.5f, height * 0.45f, width * 0.46f, ringPaint)

        val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(130, 255, 255, 255)
        }
        for (i in 0 until 28) {
            val sx = ((i * 193 + index * 97) % 100) / 100f * width
            val sy = ((i * 271 + index * 131) % 100) / 100f * height
            val r = 2f + (i % 4) * 1.6f
            canvas.drawCircle(sx, sy, r, starPaint)
        }

        // 4. Аккуратный текстовый бейдж в центре для наглядности смены обоев
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = width * 0.082f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            setShadowLayer(16f, 0f, 6f, Color.argb(120, 0, 0, 0))
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(215, 255, 255, 255)
            textSize = width * 0.038f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(175, 255, 255, 255)
            textSize = width * 0.032f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        val timeText = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        canvas.drawText(
            "WISHLIST WALLPAPER #${index + 1}",
            width / 2f,
            height * 0.41f,
            badgePaint
        )
        canvas.drawText(
            preset.title,
            width / 2f,
            height * 0.46f,
            titlePaint
        )
        canvas.drawText(
            "${preset.subtitle} • $timeText",
            width / 2f,
            height * 0.505f,
            subtitlePaint
        )

        return bitmap
    }

    private fun createNotification(statusText: String): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, WallpaperChangerService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_gallery)
            .setContentTitle("Автошпалери • Кожні 10 сек")
            .setContentText(statusText)
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openAppPendingIntent)
            .addAction(
                android.R.drawable.ic_media_pause,
                "Зупинити",
                stopPendingIntent
            )
            .build()
    }

    private fun updateNotification(statusText: String) {
        val manager = getSystemService(NotificationManager::class.java)
        manager?.notify(NOTIFICATION_ID, createNotification(statusText))
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Сервіс зміни шпалер",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Фоновий сервіс, який змінює шпалери робочого столу кожні 10 секунд"
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
        }
        val manager = getSystemService(NotificationManager::class.java)
        manager?.createNotificationChannel(channel)
    }

    private fun stopServiceProperly() {
        isRunning.value = false
        handler.removeCallbacks(wallpaperRunnable)
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
        Log.d(TAG, "Сервіс зміни шпалер зупинено")
    }

    override fun onDestroy() {
        isRunning.value = false
        handler.removeCallbacks(wallpaperRunnable)
        executor?.shutdownNow()
        executor = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val TAG = "WallpaperChangerService"
        private const val CHANNEL_ID = "wallpaper_changer_service_channel"
        private const val NOTIFICATION_ID = 2027
        const val CHANGE_INTERVAL_MS = 10_000L

        const val ACTION_START = "dev.project.app3.action.START_WALLPAPER_SERVICE"
        const val ACTION_STOP = "dev.project.app3.action.STOP_WALLPAPER_SERVICE"

        val isRunning = MutableStateFlow(false)
        val currentIndex = MutableStateFlow(0)
        val currentThemeName = MutableStateFlow("Очікування запуску")
        val changeCount = MutableStateFlow(0)

        val WALLPAPER_PRESETS = listOf(
            WallpaperPreset(
                title = "Космічний Неон",
                subtitle = "Глибокий індиго та сяйво",
                topColor = Color.parseColor("#0F0C29"),
                bottomColor = Color.parseColor("#302B63"),
                orbPrimary = Color.argb(180, 168, 85, 247),
                orbSecondary = Color.argb(170, 56, 189, 248)
            ),
            WallpaperPreset(
                title = "Смарагдова Аврора",
                subtitle = "Північне сяйво мрій",
                topColor = Color.parseColor("#042F2E"),
                bottomColor = Color.parseColor("#0F172A"),
                orbPrimary = Color.argb(185, 16, 185, 129),
                orbSecondary = Color.argb(165, 34, 211, 238)
            ),
            WallpaperPreset(
                title = "Вогняний Захід",
                subtitle = "Теплий бурштин і корал",
                topColor = Color.parseColor("#450A0A"),
                bottomColor = Color.parseColor("#7C2D12"),
                orbPrimary = Color.argb(190, 251, 146, 60),
                orbSecondary = Color.argb(175, 244, 63, 94)
            ),
            WallpaperPreset(
                title = "Новий Рік 2027",
                subtitle = "Нічне золото та святковий блиск",
                topColor = Color.parseColor("#1E1B4B"),
                bottomColor = Color.parseColor("#090D16"),
                orbPrimary = Color.argb(190, 250, 204, 21),
                orbSecondary = Color.argb(165, 99, 102, 241)
            ),
            WallpaperPreset(
                title = "Кіберпанк Хвиля",
                subtitle = "Маджента та електрик ціан",
                topColor = Color.parseColor("#18042E"),
                bottomColor = Color.parseColor("#091E3A"),
                orbPrimary = Color.argb(190, 236, 72, 153),
                orbSecondary = Color.argb(180, 6, 182, 212)
            )
        )
    }
}
