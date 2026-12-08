// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.service

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.gabrielepiccione.onda.MainActivity
import com.gabrielepiccione.onda.OndaApp
import com.gabrielepiccione.onda.R
import com.gabrielepiccione.onda.data.DigestStore
import com.gabrielepiccione.onda.data.ScheduledDigest
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

/**
 * Consegna del riepilogo programmato: all'orario previsto, se ci sono notifiche trattenute, Onda ne pubblica una
 * sola con l'elenco per app. Toccandola si apre la home con il riepilogo. Poi si riprogramma per l'orario dopo.
 */
class DigestWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    @SuppressLint("MissingPermission")
    override suspend fun doWork(): Result {
        val app = applicationContext as OndaApp
        val settings = app.settings.current
        if (settings.digestApps.isEmpty()) return Result.success()
        DigestStore.load(app)
        val now = System.currentTimeMillis()
        val zone = ZoneId.systemDefault()
        val slots = ScheduledDigest.slots(settings.digestTimesPerDay)
        val held = DigestStore.held.value
        if (ScheduledDigest.isDue(held.size, DigestStore.lastDelivered, now, zone, slots)) {
            if (UsageReminderEngine.canNotify(app)) post(app, held.size)
            DigestStore.markDelivered(app, now)
        }
        schedule(app, settings.digestTimesPerDay)
        return Result.success()
    }

    @SuppressLint("MissingPermission")
    private fun post(app: OndaApp, count: Int) {
        val pm = app.packageManager
        fun label(pkg: String) = runCatching { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg)
        val lines = ScheduledDigest.summaryLines(DigestStore.held.value, ::label)
        val manager = NotificationManagerCompat.from(app)
        manager.createNotificationChannel(NotificationChannel(CHANNEL_ID, app.getString(R.string.digest_channel), NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(
            app, 0,
            Intent(app, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_OPEN_DIGEST, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val title = app.resources.getQuantityString(R.plurals.digest_title, count, count)
        val style = NotificationCompat.InboxStyle().setBigContentTitle(title)
        lines.take(MAX_LINES).forEach { style.addLine(it) }
        manager.notify(
            NOTIFICATION_ID,
            NotificationCompat.Builder(app, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText(lines.firstOrNull().orEmpty())
                .setStyle(style)
                .setNumber(count)
                .setContentIntent(open)
                .setAutoCancel(true)
                .build(),
        )
    }

    companion object {
        private const val CHANNEL_ID = "scheduled_digest"
        const val NOTIFICATION_ID = 7302
        private const val WORK_NAME = "onda-scheduled-digest"
        private const val MAX_LINES = 6

        /** Programma la prossima consegna (o la toglie se il riepilogo è spento). */
        fun sync(context: Context, enabled: Boolean, timesPerDay: Int) {
            if (enabled) schedule(context, timesPerDay) else WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }

        private fun schedule(context: Context, timesPerDay: Int) {
            val now = ZonedDateTime.now()
            // Un minuto dopo l'orario, così la consegna cade sempre dopo lo scoccare dell'ora
            val delay = ScheduledDigest.nextDelivery(now, ScheduledDigest.slots(timesPerDay)).toInstant().toEpochMilli() - now.toInstant().toEpochMilli() + 60_000L
            WorkManager.getInstance(context).enqueueUniqueWork(
                WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<DigestWorker>().setInitialDelay(delay, TimeUnit.MILLISECONDS).build(),
            )
        }

        /** Toglie la notifica di consegna (riepilogo aperto o svuotato). */
        fun dismiss(context: Context) = NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }
}
