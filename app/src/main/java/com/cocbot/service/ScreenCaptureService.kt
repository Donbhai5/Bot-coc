package com.cocbot.service

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class ScreenCaptureService : Service() {

    companion object {
        private const val TAG = "ScreenCaptureService"
        private const val NOTIF_ID = 1001
        private const val NOTIF_CHANNEL = "screen_capture"

        // Screen dimensions Infinix Hot 40i
        var SCREEN_WIDTH = 1612
            private set
        const val SCREEN_HEIGHT = 720
        const val SCREEN_DPI = 320

        @Volatile private var instance: ScreenCaptureService? = null

        fun getInstance(): ScreenCaptureService? = instance

        fun start(context: Context, resultCode: Int, data: Intent) {
            val intent = Intent(context, ScreenCaptureService::class.java).apply {
                putExtra("resultCode", resultCode)
                putExtra("data", data)
            }
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, ScreenCaptureService::class.java))
        }
    }

    val alignment=Alignment()
    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null


    override fun onCreate() {
        super.onCreate()
        instance = this
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIF_ID, buildNotification())

        if (intent?.action == "stop" || mediaProjection != null) {
            stopSelf()
            return START_NOT_STICKY
        }
        try {
        val resultCode = intent?.getIntExtra("resultCode", Activity.RESULT_CANCELED) ?: error("Missing capture consent")
        val data = intent.getParcelableExtra<Intent>("data") ?: error("Missing capture consent")

        val projectionManager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        mediaProjection = projectionManager.getMediaProjection(resultCode, data)

        val wm = getSystemService(android.view.WindowManager::class.java)
        val size = android.graphics.Point()
        @Suppress("DEPRECATION")
        wm.defaultDisplay.getRealSize(size)
        if (size.x <= size.y || size.y <= 0 || mediaProjection == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        SCREEN_WIDTH = (720f * size.x / size.y).toInt()
        mediaProjection?.registerCallback(object : MediaProjection.Callback() {
            override fun onCapturedContentVisibilityChanged(isVisible: Boolean) {
                if (!isVisible) stopSelf()
            }
            override fun onStop() { stopSelf() }
            override fun onCapturedContentResize(width: Int, height: Int) {
                if (width <= height || kotlin.math.abs(width * 720f / height - SCREEN_WIDTH) > 3) stopSelf()
            }
        }, android.os.Handler(mainLooper))
        setupVirtualDisplay()
        check(virtualDisplay != null)
        val bot = checkNotNull(BotService.getInstance())
        bot.startBot()
        if (android.provider.Settings.canDrawOverlays(this)) FloatingWindowService.start(this)
        } catch (e: Exception) {
            Log.e(TAG, "Unable to start sharing", e)
            stopSelf()
        }

        return START_NOT_STICKY
    }

    private fun setupVirtualDisplay() {
        imageReader = ImageReader.newInstance(
            SCREEN_WIDTH,
            SCREEN_HEIGHT,
            PixelFormat.RGBA_8888,
            2
        )

        virtualDisplay = mediaProjection?.createVirtualDisplay(
            "COCBotCapture",
            SCREEN_WIDTH,
            SCREEN_HEIGHT,
            SCREEN_DPI,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            imageReader?.surface,
            null,
            null
        )

        Log.d(TAG, "VirtualDisplay berhasil dibuat: ${SCREEN_WIDTH}x${SCREEN_HEIGHT}")
    }

    /**
     * Ambil screenshot terbaru
     * Dipanggil dari BotService setiap cycle
     */
    @Synchronized fun captureScreen(): Bitmap? {
        if (AccessibilityBot.instance?.gameVisible() != true) return null
        val image = imageReader?.acquireLatestImage() ?: return null

        return try {
            val planes = image.planes
            val buffer = planes[0].buffer
            val pixelStride = planes[0].pixelStride
            val rowStride = planes[0].rowStride
            val rowPadding = rowStride - pixelStride * SCREEN_WIDTH

            val bitmap = Bitmap.createBitmap(
                SCREEN_WIDTH + rowPadding / pixelStride,
                SCREEN_HEIGHT,
                Bitmap.Config.ARGB_8888
            )
            bitmap.copyPixelsFromBuffer(buffer)

            // Crop jika ada padding
            val croppedBitmap = if (rowPadding > 0) {
                Bitmap.createBitmap(bitmap, 0, 0, SCREEN_WIDTH, SCREEN_HEIGHT)
            } else {
                bitmap
            }

            val normalized = Bitmap.createScaledBitmap(croppedBitmap, 1612, 720, true)
            if (normalized !== croppedBitmap) croppedBitmap.recycle()
            if (bitmap !== croppedBitmap) bitmap.recycle()

            alignment.correct(normalized)
        } catch (e: Exception) {
            Log.e(TAG, "Gagal capture screen", e)
            null
        } finally {
            image.close()
        }
    }

    @Synchronized override fun onDestroy() {
        BotService.getInstance()?.stopBot()
        BotService.stop(this)
        FloatingWindowService.stop(this)

        virtualDisplay?.release()
        imageReader?.close()
        imageReader = null
        mediaProjection?.stop()
        instance = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            NOTIF_CHANNEL,
            "Screen Capture",
            NotificationManager.IMPORTANCE_LOW
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        return NotificationCompat.Builder(this, NOTIF_CHANNEL)
            .setContentTitle("COC Bot")
            .setContentText("Screen sharing active")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .addAction(android.R.drawable.ic_delete, "Stop sharing", PendingIntent.getService(
                this, 0, Intent(this, ScreenCaptureService::class.java).setAction("stop"),
                PendingIntent.FLAG_IMMUTABLE))
            .setOngoing(true)
            .build()
    }
}
