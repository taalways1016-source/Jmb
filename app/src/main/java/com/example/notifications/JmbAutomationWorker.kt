package com.example.notifications

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.R
import com.example.data.model.SmartAutomationEngine
import com.example.data.repository.InstituteRepository
import com.example.data.repository.observeAttendanceReminderSchedules
import com.example.data.repository.observeDeadlineSettlements
import com.example.data.repository.observeFeeReminderConfig
import com.example.data.repository.observeSmartNotifications
import com.example.data.repository.saveSmartNotification
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

/**
 * Periodic background worker complementing server-side Cloud Functions so notifications
 * remain responsive while respecting Android WorkManager constraints & Asia/Karachi timezone.
 */
class JmbAutomationWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        if (Firebase.auth.currentUser == null) return Result.success()
        return runCatching {
            val dbId = applicationContext.getString(R.string.firestore_database_id)
            val repo = InstituteRepository(FirebaseFirestore.getInstance(dbId))

            val todayIso = SmartAutomationEngine.nowIsoDate()
            val yesterdayIso = SmartAutomationEngine.shiftDateIso(todayIso, -1)
            val nowHHmm = SmartAutomationEngine.nowTimeHHmm()

            val classes = repo.observeClasses().first()
            val students = repo.observeStudents().first()
            val attendance = repo.observeAttendance().first()
            val schedules = repo.observeAttendanceReminderSchedules().first()
            val settlements = repo.observeDeadlineSettlements().first()
            val fees = repo.observeFees().first()
            val feeConfig = repo.observeFeeReminderConfig().first()
            val existingNotifs = repo.observeSmartNotifications().first()
            val existingKeys = existingNotifs.map { it.dedupeKey }.filter { it.isNotBlank() }.toSet()

            val alerts = mutableListOf<com.example.data.model.SmartNotification>()
            alerts += SmartAutomationEngine.evaluateAttendanceAlerts(
                dateIso = todayIso,
                currentTimeHHmm = nowHHmm,
                schedules = schedules,
                settlements = settlements,
                classes = classes,
                students = students,
                attendance = attendance,
                existingDedupeKeys = existingKeys,
            )
            alerts += SmartAutomationEngine.generateYesterdayAbsenteeNotifications(
                todayDateIso = todayIso,
                previousDateIso = yesterdayIso,
                classes = classes,
                students = students,
                attendance = attendance,
                existingDedupeKeys = existingKeys,
            )
            alerts += SmartAutomationEngine.generateFeeReminderNotifications(
                fees = fees,
                todayDateIso = todayIso,
                config = feeConfig,
                existingDedupeKeys = existingKeys,
            )

            alerts.forEach { notif ->
                val saved = repo.saveSmartNotification(notif)
                if (saved.isSuccess) {
                    JmbNotificationHelper.showLocalNotification(applicationContext, notif)
                }
            }
            Result.success()
        }.getOrElse { err ->
            Log.w(TAG, "Automation worker deferred: ${err.message}")
            Result.retry()
        }
    }

    companion object {
        private const val TAG = "JmbAutomationWorker"
        private const val UNIQUE_WORK_NAME = "jmb_smart_automation_periodic"

        fun schedulePeriodicChecks(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<JmbAutomationWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
