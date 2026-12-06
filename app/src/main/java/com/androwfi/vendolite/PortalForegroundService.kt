package com.androwfi.vendolite

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.room.Room
import com.androwfi.vendolite.data.VendoDatabase
import com.androwfi.vendolite.data.VoucherRepository
import com.androwfi.vendolite.portal.CustomerPortalServer

/**
 * Keeps the local voucher portal alive while the app is in the background.
 * This service does not grant internet access; gateway integration is still required.
 */
class PortalForegroundService : Service() {
    private var database: VendoDatabase? = null
    private var portalServer: CustomerPortalServer? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        try {
            val db = Room.databaseBuilder(
                applicationContext,
                VendoDatabase::class.java,
                "androwfi-vendo.db"
            ).addMigrations(VendoDatabase.MIGRATION_1_2).build()
            database = db
            portalServer = CustomerPortalServer(VoucherRepository(db)).also { it.start() }
        } catch (error: Exception) {
            stopSelf()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        portalServer?.stop()
        portalServer = null
        database?.close()
        database = null
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "AndroWFi Portal",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows that the local voucher portal is running"
                setShowBadge(false)
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setContentTitle("AndroWFi Server Running")
            .setContentText("Local voucher portal • port 8088")
            .setContentIntent(openApp)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "androwfi_portal_service"
        private const val NOTIFICATION_ID = 8088
    }
}
