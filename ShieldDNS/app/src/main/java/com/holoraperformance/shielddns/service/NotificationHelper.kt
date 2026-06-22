package com.holoraperformance.shielddns.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.holoraperformance.shielddns.MainActivity
import com.holoraperformance.shielddns.R
import com.holoraperformance.shielddns.util.Constants
import java.util.concurrent.atomic.AtomicLong

/**
 * Owns notification channels and builders. Threat notifications are rate-limited
 * to at most one per 30s to avoid spamming the user during a burst.
 */
class NotificationHelper(private val context: Context) {

    private val nm = context.getSystemService(NotificationManager::class.java)
    private val lastThreatNotifMs = AtomicLong(0)
    private var threatIdCounter = Constants.NOTIF_ID_THREAT_BASE

    fun createChannels() {
        val protection = NotificationChannel(
            Constants.CHANNEL_PROTECTION,
            context.getString(R.string.channel_protection_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.channel_protection_desc)
            setShowBadge(false)
            setSound(null, null)
        }
        val threats = NotificationChannel(
            Constants.CHANNEL_THREATS,
            context.getString(R.string.channel_threats_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply { description = context.getString(R.string.channel_threats_desc) }
        val updates = NotificationChannel(
            Constants.CHANNEL_UPDATES,
            context.getString(R.string.channel_updates_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply { description = context.getString(R.string.channel_updates_desc) }
        nm.createNotificationChannels(listOf(protection, threats, updates))
    }

    private fun openAppIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        return PendingIntent.getActivity(
            context, 0, intent, pendingFlags()
        )
    }

    private fun actionIntent(action: String, domain: String? = null, uid: Int? = null, requestCode: Int): PendingIntent {
        val intent = Intent(context, NotificationActionReceiver::class.java).apply {
            this.action = action
            domain?.let { putExtra(Constants.EXTRA_DOMAIN, it) }
            uid?.let { putExtra(Constants.EXTRA_UID, it) }
        }
        return PendingIntent.getBroadcast(context, requestCode, intent, pendingFlags())
    }

    private fun pendingFlags(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M)
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        else PendingIntent.FLAG_UPDATE_CURRENT

    /** Persistent foreground notification. Compact, low importance. */
    fun buildProtectionNotification(blockedToday: Long): Notification {
        return NotificationCompat.Builder(context, Constants.CHANNEL_PROTECTION)
            .setSmallIcon(R.drawable.ic_shield_notification)
            .setContentTitle(context.getString(R.string.notif_protected_title))
            .setContentText(context.getString(R.string.notif_protected_blocked, formatCount(blockedToday)))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(openAppIntent())
            .addAction(0, context.getString(R.string.notif_action_pause),
                actionIntent(Constants.ACTION_PAUSE_1H, requestCode = 10))
            .addAction(0, context.getString(R.string.notif_action_open), openAppIntent())
            .build()
    }

    fun updateProtection(blockedToday: Long) {
        nm.notify(Constants.NOTIF_ID_PROTECTION, buildProtectionNotification(blockedToday))
    }

    /** Threat / quarantine alert, rate-limited. Returns true if shown. */
    fun showThreat(domain: String, score: Int, appLabel: String, uid: Int?): Boolean {
        val now = System.currentTimeMillis()
        val last = lastThreatNotifMs.get()
        if (now - last < Constants.THREAT_NOTIF_RATE_LIMIT_MS) return false
        if (!lastThreatNotifMs.compareAndSet(last, now)) return false

        val id = threatIdCounter++
        val notif = NotificationCompat.Builder(context, Constants.CHANNEL_THREATS)
            .setSmallIcon(R.drawable.ic_shield_notification)
            .setContentTitle(context.getString(R.string.notif_quarantine_title, domain))
            .setContentText(context.getString(R.string.notif_quarantine_text, score, appLabel))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ERROR)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent())
            .addAction(0, context.getString(R.string.notif_action_block),
                actionIntent(Constants.ACTION_NOTIF_BLOCK, domain, uid, requestCode = id))
            .addAction(0, context.getString(R.string.notif_action_allow_once),
                actionIntent(Constants.ACTION_NOTIF_ALLOW_ONCE, domain, uid, requestCode = id + 100_000))
            .build()
        nm.notify(id, notif)
        return true
    }

    fun showBatteryWarning() {
        val notif = NotificationCompat.Builder(context, Constants.CHANNEL_UPDATES)
            .setSmallIcon(R.drawable.ic_shield_notification)
            .setContentTitle(context.getString(R.string.notif_battery_title))
            .setContentText(context.getString(R.string.notif_battery_text))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent())
            .build()
        nm.notify(Constants.NOTIF_ID_BATTERY, notif)
    }

    fun showLearning() {
        val notif = NotificationCompat.Builder(context, Constants.CHANNEL_UPDATES)
            .setSmallIcon(R.drawable.ic_shield_notification)
            .setContentTitle(context.getString(R.string.notif_learning_title))
            .setContentText(context.getString(R.string.notif_learning_text))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setTimeoutAfter(30L * 60L * 1000L)
            .setAutoCancel(true)
            .build()
        nm.notify(Constants.NOTIF_ID_LEARNING, notif)
    }

    fun cancelLearning() = nm.cancel(Constants.NOTIF_ID_LEARNING)

    fun showKillSwitchActive() {
        val notif = NotificationCompat.Builder(context, Constants.CHANNEL_PROTECTION)
            .setSmallIcon(R.drawable.ic_shield_notification)
            .setContentTitle(context.getString(R.string.notif_protected_title))
            .setContentText(context.getString(R.string.notif_killswitch_active))
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
        nm.notify(Constants.NOTIF_ID_PROTECTION + 50, notif)
    }

    private fun formatCount(n: Long): String =
        if (n < 1000) n.toString() else String.format("%,d", n)
}
