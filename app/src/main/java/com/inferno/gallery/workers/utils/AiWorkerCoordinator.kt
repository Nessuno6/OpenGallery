package com.inferno.gallery.workers.utils

import android.content.Context
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.ListenableWorker
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.inferno.gallery.data.AiIndexingSchedule
import com.inferno.gallery.data.IndexingProgressManager
import com.inferno.gallery.data.SettingsRepository
import com.inferno.gallery.data.si.SystemIntelligenceClient
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Coordinates AI workers ([com.inferno.gallery.workers.FaceIndexWorker],
 * [com.inferno.gallery.workers.OcrIndexWorker], [com.inferno.gallery.workers.SmartSearchIndexWorker])
 * so they never run ML inference concurrently and share consistent schedule/network defaults.
 */
object AiWorkerCoordinator {

    /**
     * WorkManager inputData boolean key: true only when the user chose
     * [AiIndexingSchedule.CHARGING_ONLY], so the worker yields cleanly if unplugged mid-scan.
     */
    const val KEY_REQUIRE_CHARGING = "require_charging"

    const val NIGHT_START_HOUR = 22
    const val NIGHT_END_HOUR = 6

    const val UNIQUE_WORK_SMART_SEARCH = "SmartSearchIndexWorker"
    const val UNIQUE_WORK_OCR = "OcrIndexWorker"
    const val UNIQUE_WORK_FACE = "FaceIndexWorker"

    /**
     * Cancels pending redundant local AI indexing workers when System Intelligence is enabled
     * and connected, preventing duplicate on-device OCR, semantic, and face scans.
     */
    fun cancelRedundantLocalAiWorkers(context: Context) {
        val wm = WorkManager.getInstance(context.applicationContext)
        wm.cancelUniqueWork(UNIQUE_WORK_SMART_SEARCH)
        wm.cancelUniqueWork(UNIQUE_WORK_OCR)
        wm.cancelUniqueWork(UNIQUE_WORK_FACE)
        IndexingProgressManager.markClipPaused()
        IndexingProgressManager.markOcrPaused()
        IndexingProgressManager.updateFaceProgress(isIndexing = false, progress = 0, total = 0)
    }

    /**
     * Returns true when the user has enabled System Intelligence integration AND System Intelligence
     * is currently connected, so redundant local AI indexing work can be skipped.
     */
    suspend fun shouldSkipLocalAiWork(context: Context): Boolean {
        val appContext = context.applicationContext
        val useSi = runCatching {
            SettingsRepository.getInstance(appContext).useSystemIntelligenceFlow.first()
        }.getOrDefault(false)
        if (!useSi) return false
        return runCatching {
            SystemIntelligenceClient.getInstance(appContext).inspectStatus().isConnected
        }.getOrDefault(false)
    }

    private val inferenceMutex = Mutex()

    /**
     * Serializes heavy ML inference across all AI indexing workers so at most ONE model
     * pipeline uses CPU cores at a time.
     */
    suspend fun <T> withInferenceLock(block: suspend () -> T): T {
        return inferenceMutex.withLock { block() }
    }

    /**
     * WorkManager constraints for automatic background AI indexing based on the user's
     * chosen [AiIndexingSchedule].
     */
    fun buildBackgroundAiConstraints(schedule: AiIndexingSchedule): Constraints {
        return Constraints.Builder()
            .apply {
                when (schedule) {
                    AiIndexingSchedule.ANYTIME -> {
                        // Runs on any battery/power state
                    }
                    AiIndexingSchedule.CHARGING_ONLY -> {
                        setRequiresCharging(true)
                        setRequiresBatteryNotLow(true)
                    }
                    AiIndexingSchedule.AT_NIGHT -> {
                        setRequiresBatteryNotLow(true)
                    }
                }
            }
            .build()
    }

    /**
     * Computes initial delay in milliseconds before running background indexing for [schedule].
     * For [AiIndexingSchedule.AT_NIGHT], runs immediately if local time is between 22:00 and 06:00,
     * otherwise delays until 22:00.
     */
    fun computeInitialDelayMs(
        schedule: AiIndexingSchedule,
        now: Calendar = Calendar.getInstance()
    ): Long {
        if (schedule != AiIndexingSchedule.AT_NIGHT) return 0L
        val hour = now.get(Calendar.HOUR_OF_DAY)
        if (hour >= NIGHT_START_HOUR || hour < NIGHT_END_HOUR) {
            return 0L
        }
        val target = (now.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, NIGHT_START_HOUR)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return (target.timeInMillis - now.timeInMillis).coerceAtLeast(0L)
    }

    fun buildBackgroundAiInputData(schedule: AiIndexingSchedule): Data {
        return workDataOf(
            KEY_REQUIRE_CHARGING to (schedule == AiIndexingSchedule.CHARGING_ONLY)
        )
    }

    inline fun <reified W : ListenableWorker> buildBackgroundAiWorkRequest(
        schedule: AiIndexingSchedule
    ): OneTimeWorkRequest {
        val delayMs = computeInitialDelayMs(schedule)
        return OneTimeWorkRequestBuilder<W>()
            .setConstraints(buildBackgroundAiConstraints(schedule))
            .setInputData(buildBackgroundAiInputData(schedule))
            .apply {
                if (delayMs > 0L) {
                    setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                }
            }
            .build()
    }

    /**
     * Standard WorkManager constraints for AI model downloads:
     * allows any active network connection (Wi-Fi or mobile data).
     */
    fun buildModelDownloadConstraints(): Constraints {
        return Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
    }
}
