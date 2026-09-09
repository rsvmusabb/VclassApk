package com.vclass.app.data.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.work.*
import com.vclass.app.MainActivity
import com.vclass.app.R
import com.vclass.app.data.local.SettingsRepository
import com.vclass.app.data.repository.MoodleRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

class DeadlineCheckWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val token = MoodleRepository.sessionToken
            // Token blank means the user is logged out — no point retrying.
            if (token.isBlank()) {
                Log.w(TAG, "Worker: sessionToken blank — user not logged in. Stopping.")
                return@withContext Result.failure()
            }

            val settings = SettingsRepository(applicationContext)
            // Respect the user's notification preference.
            if (!settings.getNotificationsEnabledNow()) {
                Log.d(TAG, "Worker: notifications disabled by user — skipping.")
                return@withContext Result.success()
            }

            val repository = MoodleRepository()
            repository.useToken(token)

            // Validate token / resolve userId (network failure -> retry).
            if (repository.getSiteInfo().isFailure) {
                Log.w(TAG, "Worker: getSiteInfo failed — will retry.")
                return@withContext Result.retry()
            }

            // Courses (repository handles Moodle error-objects gracefully).
            val coursesResult = repository.getUserCourses()
            if (coursesResult.isFailure) {
                Log.w(TAG, "Worker: getUserCourses failed: ${coursesResult.exceptionOrNull()?.message}")
                return@withContext Result.retry()
            }
            val courseIds = (coursesResult.getOrNull() ?: emptyList()).map { it.id }
            if (courseIds.isEmpty()) return@withContext Result.success()

            // Assignments
            val assignmentsResult = repository.getAssignments(courseIds)
            if (assignmentsResult.isFailure) {
                Log.w(TAG, "Worker: getAssignments failed: ${assignmentsResult.exceptionOrNull()?.message}")
                return@withContext Result.retry()
            }
            val allAssignments = assignmentsResult.getOrNull()
                ?.courses?.flatMap { it.assignments ?: emptyList() } ?: emptyList()

            val now = System.currentTimeMillis() / 1000
            val oneDay = 86_400L

            // ---- 1) NEW assignment detection (notify only tasks not seen before) ----
            val seeded = settings.isNotifSeeded()
            val notifiedNew = settings.getNotifiedNewIds().toMutableSet()
            val currentIds = allAssignments.map { it.id.toString() }.toSet()

            if (!seeded) {
                // First ever run: seed the baseline so we don't spam every existing task.
                settings.setNotifiedNewIds(currentIds)
                settings.setNotifSeeded(true)
            } else {
                val newOnes = allAssignments.filter { it.id.toString() !in notifiedNew }
                newOnes.forEach { a ->
                    sendNotification(
                        title = "Tugas Baru",
                        message = "${a.name} baru ditambahkan di V-Class",
                        notificationId = ("new" + a.id).hashCode()
                    )
                }
                if (newOnes.isNotEmpty()) {
                    settings.setNotifiedNewIds(notifiedNew + currentIds)
                }
            }

            // ---- 2) Approaching deadlines (<=24h, NOT submitted, not already notified) ----
            val notifiedDeadline = settings.getNotifiedDeadlineIds().toMutableSet()
            val upcoming = allAssignments.filter { a ->
                val d = a.duedate
                d != null && d > 0 && d > now && (d - now) <= oneDay
            }
            for (a in upcoming) {
                val key = a.id.toString()
                if (key in notifiedDeadline) continue
                // Skip already-submitted tasks (best-effort; on error we still notify).
                val status = repository.getSubmissionStatus(a.id).getOrNull()
                if (status?.lastattempt?.submission?.status == "submitted") {
                    notifiedDeadline.add(key)
                    continue
                }
                sendNotification(
                    title = "Deadline Mendekat!",
                    message = "${a.name} — sisa ${formatRemaining(a.duedate!! - now)} lagi",
                    notificationId = a.id
                )
                notifiedDeadline.add(key)
            }

            // ---- 3) Approaching deadlines from Calendar Scraper (guaranteed to work without API token) ----
            val calendarResult = repository.getCalendarEvents()
            val calEvents = calendarResult.getOrNull()?.events ?: emptyList()
            for (ev in calEvents) {
                val evStartSec = ev.timestart / 1000
                if (evStartSec > now && (evStartSec - now) <= oneDay) {
                    val key = "cal_${ev.id}"
                    if (key !in notifiedDeadline) {
                        sendNotification(
                            title = "Deadline Mendekat!",
                            message = "${ev.name} — sisa ${formatRemaining(evStartSec - now)} lagi",
                            notificationId = key.hashCode()
                        )
                        notifiedDeadline.add(key)
                    }
                }
            }
            settings.setNotifiedDeadlineIds(notifiedDeadline)

            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Worker: unexpected error during deadline check", e)
            Result.retry()
        }
    }

    private fun formatRemaining(seconds: Long): String {
        val hours = seconds / 3600
        val mins = (seconds % 3600) / 60
        return if (hours > 0) "$hours jam $mins menit" else "$mins menit"
    }

    private fun sendNotification(title: String, message: String, notificationId: Int) {
        val context = applicationContext
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Create channel for Android O+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Deadline Notifications",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifikasi deadline tugas mendekat"
            }
            notificationManager.createNotificationChannel(channel)
        }

        // Intent to open app
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        notificationManager.notify(notificationId, notification)
    }

    companion object {
        private const val TAG = "DeadlineCheckWorker"
        const val CHANNEL_ID = "deadline_notifications"
        const val WORK_NAME = "deadline_check"

        fun schedule(context: Context, intervalMinutes: Int = 15) {
            // WorkManager enforces a 15-minute minimum for periodic work.
            val interval = intervalMinutes.toLong().coerceAtLeast(15)
            val request = PeriodicWorkRequestBuilder<DeadlineCheckWorker>(
                interval, TimeUnit.MINUTES
            )
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                // BUG-010 Fix: Exponential backoff prevents hammering the server on repeated failures.
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                // UPDATE so changing the interval in Settings actually re-applies.
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }
}
