package com.inferno.gallery.workers

import android.content.Context
import android.location.Geocoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import androidx.exifinterface.media.ExifInterface
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.inferno.gallery.data.db.DatabaseProvider
import com.inferno.gallery.data.db.GeocodedLocation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.roundToInt

class ReverseGeocodeWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    companion object {
        private const val TAG = "ReverseGeocodeWorker"
        // v2 invalidates prior cache built before ACCESS_MEDIA_LOCATION + MediaStore.setRequireOriginal
        private const val NO_GPS_PREFS = "reverse_geocode_no_gps_checked_v2"
        private const val MAX_UNIQUE_CELLS_PER_RUN = 200

        fun buildConstraints(): androidx.work.Constraints = androidx.work.Constraints.Builder()
            .setRequiresBatteryNotLow(true)
            .setRequiredNetworkType(androidx.work.NetworkType.CONNECTED)
            .build()

        /**
         * Reads unredacted EXIF GPS coordinates across all folders (including Restored from Google Drive,
         * Downloads, WhatsApp, etc.) by opening [MediaStore.setRequireOriginal] via ContentResolver first.
         */
        fun readExifLatLong(context: Context, uriString: String, filePath: String): Pair<Double, Double>? {
            val uri = uriString.takeIf { it.isNotBlank() }?.let { runCatching { Uri.parse(it) }.getOrNull() }
            if (uri != null && uri.scheme == "content") {
                val originalUri = runCatching { MediaStore.setRequireOriginal(uri) }.getOrDefault(uri)
                val fromOriginal = runCatching {
                    context.contentResolver.openInputStream(originalUri)?.use { stream ->
                        ExifInterface(stream).latLong
                    }
                }.getOrNull()
                if (fromOriginal != null && fromOriginal.size >= 2 && (fromOriginal[0] != 0.0 || fromOriginal[1] != 0.0)) {
                    return fromOriginal[0] to fromOriginal[1]
                }

                if (originalUri != uri) {
                    val fromStandard = runCatching {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            ExifInterface(stream).latLong
                        }
                    }.getOrNull()
                    if (fromStandard != null && fromStandard.size >= 2 && (fromStandard[0] != 0.0 || fromStandard[1] != 0.0)) {
                        return fromStandard[0] to fromStandard[1]
                    }
                }
            }

            if (filePath.isNotEmpty()) {
                val file = File(filePath)
                if (file.exists()) {
                    val fromFile = runCatching { ExifInterface(filePath).latLong }.getOrNull()
                    if (fromFile != null && fromFile.size >= 2 && (fromFile[0] != 0.0 || fromFile[1] != 0.0)) {
                        return fromFile[0] to fromFile[1]
                    }
                }
            }
            return null
        }

        private fun gridCellKey(lat: Double, lon: Double): String =
            "${(lat * 100.0).roundToInt()},${(lon * 100.0).roundToInt()}"
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND)
        } catch (_: Throwable) {}
        val database = DatabaseProvider.getDatabase(applicationContext)
        val mediaDao = database.mediaDao()
        val placesDao = database.placesDao()

        try {
            // STEP 1: Scan EXIF GPS metadata for any local images in core_media that haven't been checked yet
            val noGpsPrefs = applicationContext.getSharedPreferences(NO_GPS_PREFS, Context.MODE_PRIVATE)
            val checkedNoGps = noGpsPrefs.all
            val needsGps = mediaDao.getMediaNeedingGps().filter { entity ->
                (checkedNoGps[entity.id.toString()] as? Number)?.toLong() != entity.dateModified
            }
            if (needsGps.isNotEmpty()) {
                Log.d(TAG, "Scanning EXIF GPS for ${needsGps.size} unindexed local photos...")
                val batchSize = 100
                val newlyCheckedNoGps = mutableListOf<Pair<Long, Long>>()
                for (batch in needsGps.chunked(batchSize)) {
                    if (isStopped) break
                    val updates = batch.mapNotNull { entity ->
                        val coords = readExifLatLong(applicationContext, entity.uriString, entity.filePath)
                        if (coords != null) {
                            entity.copy(latitude = coords.first, longitude = coords.second)
                        } else {
                            newlyCheckedNoGps.add(entity.id to entity.dateModified)
                            null
                        }
                    }
                    if (updates.isNotEmpty()) {
                        mediaDao.insertAll(updates)
                    }
                }
                if (newlyCheckedNoGps.isNotEmpty()) {
                    noGpsPrefs.edit().apply {
                        for ((id, mod) in newlyCheckedNoGps) {
                            putLong(id.toString(), mod)
                        }
                    }.apply()
                }
            }
            if (isStopped) return@withContext Result.retry()

            // STEP 2: Reverse-geocode all ungeocoded geotagged photos across ALL folders using ~1.1km spatial grid caching
            val allGeotagged = mediaDao.getGeotaggedMedia()
            if (allGeotagged.isEmpty()) {
                Log.d(TAG, "No geotagged media found in database.")
                return@withContext Result.success()
            }

            val alreadyProcessedIds = placesDao.getAllGeocodedMediaIds().toSet()
            val toProcess = allGeotagged.filter { it.id !in alreadyProcessedIds }
            if (toProcess.isEmpty()) {
                Log.d(TAG, "All ${allGeotagged.size} geotagged photos are already reverse-geocoded.")
                return@withContext Result.success()
            }

            val geocoder = if (Geocoder.isPresent()) Geocoder(applicationContext, Locale.getDefault()) else null
            val groupedByCell = toProcess
                .filter { it.latitude != null && it.longitude != null }
                .groupBy { gridCellKey(it.latitude!!, it.longitude!!) }

            Log.d(TAG, "Reverse geocoding ${toProcess.size} photos across ${groupedByCell.size} unique ~1km cells...")
            val cellsToProcess = groupedByCell.entries.take(MAX_UNIQUE_CELLS_PER_RUN)
            val pendingInsert = mutableListOf<GeocodedLocation>()

            for ((_, cellPhotos) in cellsToProcess) {
                if (isStopped) break
                val rep = cellPhotos.first()
                val lat = rep.latitude ?: continue
                val lon = rep.longitude ?: continue

                val placeName = if (geocoder != null) {
                    getPlaceName(geocoder, lat, lon)
                } else null

                val resolvedPlace = placeName ?: String.format(Locale.US, "Location (%.2f, %.2f)", lat, lon)
                for (photo in cellPhotos) {
                    pendingInsert.add(
                        GeocodedLocation(
                            mediaId = photo.id,
                            placeName = resolvedPlace,
                            adminArea = null
                        )
                    )
                }
                if (pendingInsert.size >= 250) {
                    placesDao.insertGeocodedLocations(pendingInsert.toList())
                    pendingInsert.clear()
                }
            }

            if (pendingInsert.isNotEmpty()) {
                placesDao.insertGeocodedLocations(pendingInsert)
            }

            if (groupedByCell.size > cellsToProcess.size) {
                return@withContext Result.retry()
            }

            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Error in ReverseGeocodeWorker", e)
            Result.retry()
        }
    }

    private suspend fun getPlaceName(geocoder: Geocoder, latitude: Double, longitude: Double): String? {
        return withTimeoutOrNull(3500L) {
            suspendCancellableCoroutine { continuation ->
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        geocoder.getFromLocation(latitude, longitude, 1) { addresses ->
                            val address = addresses.firstOrNull()
                            val place = address?.locality
                                ?: address?.subLocality
                                ?: address?.subAdminArea
                                ?: address?.adminArea
                                ?: address?.countryName
                                ?: address?.featureName
                            if (continuation.isActive) {
                                continuation.resume(place)
                            }
                        }
                    } else {
                        @Suppress("DEPRECATION")
                        val addresses = geocoder.getFromLocation(latitude, longitude, 1)
                        val address = addresses?.firstOrNull()
                        val place = address?.locality
                            ?: address?.subLocality
                            ?: address?.subAdminArea
                            ?: address?.adminArea
                            ?: address?.countryName
                            ?: address?.featureName
                        if (continuation.isActive) {
                            continuation.resume(place)
                        }
                    }
                } catch (e: Exception) {
                    if (continuation.isActive) {
                        continuation.resume(null)
                    }
                }
            }
        }
    }
}
