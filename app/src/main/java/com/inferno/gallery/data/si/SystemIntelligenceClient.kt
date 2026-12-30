package com.inferno.gallery.data.si

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject

/**
 * IPC boundary abstracting Android's PackageManager / ContentResolver calls so all
 * [SystemIntelligenceClient] flows can be unit-tested deterministically on the JVM.
 */
internal interface SiProviderBackend {
    data class StatsRow(
        val totalItems: Int,
        val embeddedItems: Int,
        val lastRunMs: Long,
        val lastRunSummary: String,
        val modelSignature: String,
        val embeddingDim: Int,
    )

    data class DescribeRow(
        val itemId: String,
        val title: String,
        val type: String,
        val path: String,
        val uri: String,
        val shortDescription: String,
        val tags: String,
    )

    fun isInstalled(): Boolean
    fun isProviderAvailable(): Boolean
    fun hasRuntimePermission(): Boolean
    fun grantReadUriPermission(uri: Uri)

    fun queryStats(): StatsRow?
    fun querySearch(query: String, type: String?, semantic: Boolean, limit: Int): List<SiMediaHit>
    fun queryRecentPhotos(limit: Int): List<SiMediaHit> = emptyList()
    fun queryDescribe(uri: String?, path: String?, itemId: String?, preferAi: Boolean): DescribeRow?
    fun queryPeople(includeHidden: Boolean, includeSingleDay: Boolean): List<SiPerson>
    fun queryPersonPhotos(personId: Long, limit: Int): List<SiPersonPhoto>
    fun queryPeopleSyncFallback(): String?
    fun callMethod(method: String, arg: String?, extras: Map<String, Any?>): Map<String, Any?>?
}

/**
 * Client for querying System Intelligence (`com.nessuno6.systemintelligence`) over its
 * Zero-Trust `IndexedFilesProvider` ContentProvider.
 *
 * All Binder IPC runs on [Dispatchers.IO] with safe exception handling so UI callers
 * never crash when System Intelligence is missing, locked, or unapproved.
 */
class SystemIntelligenceClient internal constructor(
    private val backend: SiProviderBackend,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val nowMs: () -> Long = { System.currentTimeMillis() },
) {
    constructor(context: Context) : this(
        backend = AndroidSiProviderBackend(context.applicationContext),
        ioDispatcher = Dispatchers.IO,
    )

    fun isInstalled(): Boolean = backend.isInstalled()

    fun hasRuntimePermission(): Boolean = backend.hasRuntimePermission()

    fun openSystemIntelligenceSettings(context: Context): Boolean =
        Companion.openSystemIntelligenceSettings(context)

    /**
     * Probes `stats`, `ai_config_status`, `local_llm_status`, and `peer_offload_status`
     * on IO within [timeoutMs] (default 3s).
     *
     * Any Zero-Trust [SecurityException] is cleanly classified as [SiConnectionState.APPROVAL_REQUIRED]
     * (or [SiConnectionState.PERMISSION_REQUIRED] if Android itself rejected the runtime permission)
     * without issuing redundant blocked calls.
     */
    suspend fun inspectStatus(timeoutMs: Long = DEFAULT_STATUS_TIMEOUT_MS): SiStatus =
        withContext(ioDispatcher) {
            if (!backend.isInstalled()) {
                return@withContext SiStatus(state = SiConnectionState.NOT_INSTALLED)
            }
            if (!backend.hasRuntimePermission()) {
                return@withContext SiStatus(state = SiConnectionState.PERMISSION_REQUIRED)
            }

            val deadlineMs = nowMs() + timeoutMs.coerceAtLeast(250L)

            val statsProbe: StatsProbeResult = withTimeoutOrNull(remainingBudgetMs(deadlineMs)) {
                try {
                    val row = backend.queryStats()
                    if (row != null) {
                        StatsProbeResult.Connected(row)
                    } else {
                        StatsProbeResult.Unavailable(
                            if (backend.isProviderAvailable()) {
                                SiConnectionState.APPROVAL_REQUIRED
                            } else {
                                SiConnectionState.NOT_INSTALLED
                            },
                        )
                    }
                } catch (se: SecurityException) {
                    StatsProbeResult.Unavailable(
                        classifyConnectionState(
                            installed = true,
                            hasPermission = true,
                            securityError = se,
                            providerAvailable = true,
                        ),
                    )
                } catch (t: Throwable) {
                    Log.w(TAG, "System Intelligence stats probe failed", t)
                    StatsProbeResult.Unavailable(SiConnectionState.APPROVAL_REQUIRED, t.message.orEmpty())
                }
            } ?: return@withContext SiStatus(
                state = SiConnectionState.APPROVAL_REQUIRED,
                lastRunSummary = "Timed out checking System Intelligence",
            )

            val statsRow = when (statsProbe) {
                is StatsProbeResult.Unavailable -> {
                    return@withContext SiStatus(
                        state = statsProbe.state,
                        lastRunSummary = statsProbe.message,
                    )
                }
                is StatsProbeResult.Connected -> statsProbe.row
            }

            // Stats succeeded -> we are definitely CONNECTED. Enrich with AI/LLM/peer status
            // within the remaining bounded timeout budget without downgrading CONNECTED if slow.
            val aiConfig = runBoundedCall(deadlineMs, METHOD_AI_CONFIG_STATUS)
            val localLlm = runBoundedCall(deadlineMs, METHOD_LOCAL_LLM_STATUS)
            val peerOffload = runBoundedCall(
                deadlineMs = deadlineMs,
                method = METHOD_PEER_OFFLOAD_STATUS,
                extras = mapOf(
                    "allow_internet" to true,
                    "wait_ms" to 0L,
                ),
            )

            buildConnectedStatus(
                stats = statsRow,
                aiConfig = aiConfig,
                localLlm = localLlm,
                peerOffload = peerOffload,
            )
        }

    private sealed interface StatsProbeResult {
        data class Connected(val row: SiProviderBackend.StatsRow) : StatsProbeResult
        data class Unavailable(val state: SiConnectionState, val message: String = "") : StatsProbeResult
    }

    private fun remainingBudgetMs(deadlineMs: Long): Long =
        (deadlineMs - nowMs()).coerceAtLeast(1L)

    private suspend fun runBoundedCall(
        deadlineMs: Long,
        method: String,
        arg: String? = null,
        extras: Map<String, Any?> = emptyMap(),
    ): Map<String, Any?>? {
        val remaining = deadlineMs - nowMs()
        if (remaining <= 0L) return null
        return withTimeoutOrNull(remaining) {
            runCatching { backend.callMethod(method, arg, extras) }.getOrNull()
        }
    }

    /**
     * Queries `content://com.nessuno6.systemintelligence.provider/search` for photos and/or videos.
     *
     * When [typeFilter] is `null` (or `"ALL"` / `"MEDIA"`), queries `PHOTO` and `VIDEO` and merges,
     * deduplicates, and ranks results by score (then recency) so non-media items (contacts, apps,
     * notifications, files) never crowd out gallery results.
     */
    suspend fun searchMedia(
        query: String,
        typeFilter: String? = null,
        semantic: Boolean = true,
        limit: Int = 100,
    ): List<SiMediaHit> = withContext(ioDispatcher) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext emptyList()
        if (!backend.isInstalled() || !backend.hasRuntimePermission()) return@withContext emptyList()

        val safeLimit = limit.coerceIn(1, MAX_PERSON_PHOTOS_LIMIT)
        val normalizedType = normalizeMediaTypeFilter(typeFilter)

        val collected = mutableListOf<SiMediaHit>()
        try {
            if (normalizedType != null) {
                collected += backend.querySearch(trimmed, normalizedType, semantic, safeLimit)
            } else {
                // Sequential queries avoid spawning concurrent NPU embedding sessions in the provider.
                collected += backend.querySearch(trimmed, TYPE_PHOTO, semantic, safeLimit)
                collected += backend.querySearch(trimmed, TYPE_VIDEO, semantic, safeLimit)
            }
        } catch (se: SecurityException) {
            Log.w(TAG, "System Intelligence search blocked: ${se.message}")
            return@withContext emptyList()
        } catch (t: Throwable) {
            Log.w(TAG, "System Intelligence search failed", t)
            return@withContext emptyList()
        }

        mergeAndRankHits(collected, safeLimit)
    }

    /**
     * Fetches recent indexed photos from System Intelligence (`content://.../photos?limit=...`)
     * including pre-indexed EXIF GPS (`lat`, `lng`), tags, and OCR text.
     */
    suspend fun getIndexedPhotos(limit: Int = MAX_PROVIDER_LIMIT): List<SiMediaHit> = withContext(ioDispatcher) {
        if (!backend.isInstalled() || !backend.hasRuntimePermission()) return@withContext emptyList()
        val safeLimit = limit.coerceIn(1, MAX_PROVIDER_LIMIT)
        try {
            backend.queryRecentPhotos(safeLimit)
        } catch (se: SecurityException) {
            Log.w(TAG, "System Intelligence getIndexedPhotos blocked: ${se.message}")
            emptyList()
        } catch (t: Throwable) {
            Log.w(TAG, "System Intelligence getIndexedPhotos failed", t)
            emptyList()
        }
    }

    /**
     * Queries `describe?uri=...` for a concise description & tags, and optionally fetches cached
     * `body_text` OCR from the indexed item via a fast non-semantic lookup.
     */
    suspend fun describeMedia(
        uri: Uri,
        preferAi: Boolean = true,
        path: String? = null,
        itemId: String? = null,
        fetchCachedOcr: Boolean = true,
    ): SiDescription? = withContext(ioDispatcher) {
        if (!backend.isInstalled() || !backend.hasRuntimePermission()) return@withContext null

        val uriStr = uri.toString().trim().takeIf { it.isNotEmpty() }
        val row = try {
            backend.queryDescribe(
                uri = uriStr,
                path = path?.takeIf { it.isNotBlank() },
                itemId = itemId?.takeIf { it.isNotBlank() },
                preferAi = preferAi,
            )
        } catch (se: SecurityException) {
            Log.w(TAG, "System Intelligence describe blocked: ${se.message}")
            return@withContext null
        } catch (t: Throwable) {
            Log.w(TAG, "System Intelligence describe failed", t)
            return@withContext null
        } ?: return@withContext null

        val cachedOcr = if (fetchCachedOcr) {
            fetchCachedBodyText(row, uriStr)
        } else {
            ""
        }

        SiDescription(
            itemId = row.itemId,
            shortDescription = row.shortDescription,
            tags = row.tags,
            bodyText = cachedOcr,
        )
    }

    private fun fetchCachedBodyText(
        row: SiProviderBackend.DescribeRow,
        requestedUri: String?,
    ): String {
        val targetMediaId = parseMediaStoreId(row.itemId, row.uri.ifBlank { requestedUri })
        val lookupQuery = row.title.trim()
            .ifBlank { row.path.substringAfterLast('/').trim() }
            .ifBlank { row.itemId.trim() }
        if (lookupQuery.isBlank()) return ""

        val typeHint = normalizeMediaTypeFilter(row.type)
        val candidates = runCatching {
            backend.querySearch(
                query = lookupQuery,
                type = typeHint,
                semantic = false,
                limit = 20,
            )
        }.getOrDefault(emptyList())

        val matched = candidates.firstOrNull { hit ->
            hit.itemId.equals(row.itemId, ignoreCase = true) ||
                (targetMediaId != null && hit.mediaStoreId == targetMediaId) ||
                (row.uri.isNotBlank() && hit.uri == row.uri) ||
                (row.path.isNotBlank() && hit.path == row.path)
        }
        return matched?.bodyText?.trim().orEmpty()
    }

    /**
     * Grants temporary read permission for [uri] to System Intelligence and runs visual Q&A via
     * `run_local_llm` (AICore Gemini Nano / local VLM / paired peer offload) or `run_cloud_gemini`
     * when [allowCloud] is true and the user has enabled cloud photos + API keys in System Intelligence.
     */
    suspend fun askAboutPhoto(
        uri: Uri,
        prompt: String,
        preferPeerOffload: Boolean = false,
        allowCloud: Boolean = false,
        systemInstruction: String = DEFAULT_PHOTO_QA_SYSTEM,
    ): Result<SiAiAnswer> = withContext(ioDispatcher) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Prompt cannot be empty"))
        }
        if (!backend.isInstalled()) {
            return@withContext Result.failure(IllegalStateException("System Intelligence is not installed"))
        }
        if (!backend.hasRuntimePermission()) {
            return@withContext Result.failure(SecurityException("System Intelligence permission not granted"))
        }

        // Grant temporary read access so System Intelligence can open MediaStore/FileProvider URIs.
        runCatching { backend.grantReadUriPermission(uri) }

        val uriStr = uri.toString()

        try {
            val route = if (allowCloud) {
                val aiCfg = runCatching { backend.callMethod(METHOD_AI_CONFIG_STATUS, null, emptyMap()) }
                    .getOrNull()
                decidePhotoQaRoute(
                    allowCloud = true,
                    hasCloudKeys = aiCfg.bool("has_api_keys"),
                    allowPhotosInCloud = aiCfg.bool("allow_photos_files_cloud"),
                )
            } else {
                PhotoQaRoute.LOCAL_LLM
            }

            if (route == PhotoQaRoute.CLOUD_GEMINI) {
                val cloudRes = backend.callMethod(
                    method = METHOD_RUN_CLOUD_GEMINI,
                    arg = cleanPrompt,
                    extras = mapOf(
                        "prompt" to cleanPrompt,
                        "temperature" to 0.25,
                        "media_uri" to uriStr,
                        "media_kind" to "image",
                    ),
                )
                return@withContext parseCloudAiAnswer(cloudRes)
            }

            val localRes = backend.callMethod(
                method = METHOD_RUN_LOCAL_LLM,
                arg = cleanPrompt,
                extras = mapOf(
                    "prompt" to cleanPrompt,
                    "system" to systemInstruction,
                    "prefer_overnight" to false,
                    "prefer_peer_offload" to preferPeerOffload,
                    "allow_local_fallback" to true,
                    "allow_internet_offload" to true,
                    "media_uri" to uriStr,
                    "media_kind" to "image",
                ),
            )
            parseLocalAiAnswer(localRes)
        } catch (se: SecurityException) {
            Result.failure(se)
        } catch (t: Throwable) {
            Log.w(TAG, "System Intelligence askAboutPhoto failed", t)
            Result.failure(t)
        }
    }

    // ── Option A People APIs ───────────────────────────────────────────────────────────────

    private val legacyPersonNamesById = java.util.concurrent.ConcurrentHashMap<Long, String>()

    /**
     * Returns System Intelligence's ArcFace 512-d person clusters.
     *
     * Prefers the Option A `/people` endpoint (System Intelligence v2.33.0+ with exact face IDs
     * and upright portrait `person_avatar/<id>` URIs). If the installed System Intelligence version
     * does not yet expose `/people` (e.g. v2.32.1), automatically falls back to `export_people_sync`
     * + fast FTS5 cover photo lookup so all named people still load immediately.
     */
    suspend fun getPeople(
        includeHidden: Boolean = false,
        includeSingleDay: Boolean = false,
    ): List<SiPerson> = withContext(ioDispatcher) {
        if (!backend.isInstalled() || !backend.hasRuntimePermission()) return@withContext emptyList()
        try {
            val direct = backend.queryPeople(
                includeHidden = includeHidden,
                includeSingleDay = includeSingleDay,
            )
            if (direct.isNotEmpty()) {
                return@withContext direct
            }
            // Compatibility fallback for System Intelligence <= v2.32.1 (before /people endpoint)
            val syncJson = backend.callMethod(METHOD_EXPORT_PEOPLE_SYNC, null, emptyMap())
                ?.str("json")
                ?.takeIf { it.isNotBlank() }
                ?: backend.queryPeopleSyncFallback()?.takeIf { it.isNotBlank() }
                ?: return@withContext emptyList()

            val entries = parsePeopleSyncJson(syncJson)
                .filter { entry ->
                    (includeHidden || !entry.isHidden) && (entry.isNamed && entry.name.isNotBlank())
                }
                .sortedByDescending { it.photoCount }

            legacyPersonNamesById.clear()
            entries.mapIndexed { idx, entry ->
                val syntheticId = LEGACY_SI_PERSON_ID_BASE + idx + 1L
                legacyPersonNamesById[syntheticId] = entry.name
                val coverUri = runCatching {
                    backend.querySearch(entry.name, TYPE_PHOTO, semantic = false, limit = 1)
                        .firstOrNull { it.uri.isNotBlank() }
                        ?.uri
                        .orEmpty()
                }.getOrDefault("")
                SiPerson(
                    id = syntheticId,
                    name = entry.name,
                    isNamed = entry.isNamed,
                    relationship = entry.relationship,
                    isHidden = entry.isHidden,
                    photoCount = entry.photoCount.coerceAtLeast(1),
                    distinctDays = if (entry.photoCount >= 2) 2 else 1,
                    avatarUri = coverUri,
                    avatarScore = 1f,
                )
            }
        } catch (se: SecurityException) {
            Log.w(TAG, "System Intelligence getPeople blocked: ${se.message}")
            emptyList()
        } catch (t: Throwable) {
            Log.w(TAG, "System Intelligence getPeople failed", t)
            emptyList()
        }
    }

    /**
     * Returns all photos/videos linked to [personId] in System Intelligence.
     * Supports both Option A `/person_photos` and v2.32.1 FTS5 tag fallback for synthetic IDs.
     */
    suspend fun getPhotosForPerson(
        personId: Long,
        limit: Int = MAX_PROVIDER_LIMIT,
    ): List<SiPersonPhoto> = withContext(ioDispatcher) {
        if (personId <= 0L) return@withContext emptyList()
        if (!backend.isInstalled() || !backend.hasRuntimePermission()) return@withContext emptyList()
        val safeLimit = limit.coerceIn(1, MAX_PERSON_PHOTOS_LIMIT)
        try {
            if (personId < LEGACY_SI_PERSON_ID_BASE) {
                val direct = backend.queryPersonPhotos(personId = personId, limit = safeLimit)
                if (direct.isNotEmpty()) return@withContext direct
            }
            val fallbackName = legacyPersonNamesById[personId] ?: return@withContext emptyList()
            val hits = backend.querySearch(fallbackName, TYPE_PHOTO, semantic = false, limit = safeLimit)
            hits.map { hit ->
                SiPersonPhoto(
                    itemId = hit.itemId,
                    mediaStoreId = hit.mediaStoreId,
                    uri = hit.uri,
                    title = hit.title,
                    path = hit.path,
                    mimeType = hit.mimeType,
                    timestampMs = hit.timestampMs,
                    confidence = hit.score.toFloat(),
                    frameTimeUs = 0L,
                )
            }
        } catch (se: SecurityException) {
            Log.w(TAG, "System Intelligence getPhotosForPerson blocked: ${se.message}")
            emptyList()
        } catch (t: Throwable) {
            Log.w(TAG, "System Intelligence getPhotosForPerson failed", t)
            emptyList()
        }
    }

    /**
     * Renames a person and/or updates their relationship/contact link in System Intelligence.
     * Pass `relationship = null` (default) to preserve the existing relationship; pass `""` to clear it.
     * May auto-merge into an existing person with the same name and returns the resulting
     * [SiPeopleMutationResult.personId].
     */
    suspend fun renamePerson(
        personId: Long,
        name: String,
        relationship: String? = null,
        contactUri: String? = null,
    ): SiPeopleMutationResult = withContext(ioDispatcher) {
        val cleanName = name.trim()
        val cleanContactUri = contactUri?.trim().orEmpty()
        if (personId <= 0L || (cleanName.isEmpty() && relationship == null && cleanContactUri.isEmpty())) {
            return@withContext SiPeopleMutationResult(
                ok = false,
                personId = personId,
                error = "Invalid personId or missing rename fields",
            )
        }
        if (!backend.isInstalled() || !backend.hasRuntimePermission()) {
            return@withContext SiPeopleMutationResult(
                ok = false,
                personId = personId,
                error = "System Intelligence unavailable",
            )
        }
        try {
            val extras = LinkedHashMap<String, Any?>().apply {
                put("person_id", personId)
                put("name", cleanName)
                if (relationship != null) put("relationship", relationship.trim())
                if (cleanContactUri.isNotEmpty()) put("contact_uri", cleanContactUri)
            }
            val res = backend.callMethod(METHOD_RENAME_PERSON, cleanName, extras)
            parseMutationResult(res, fallbackPersonId = personId)
        } catch (se: SecurityException) {
            SiPeopleMutationResult(ok = false, personId = personId, error = se.message ?: "Approval required")
        } catch (t: Throwable) {
            Log.w(TAG, "System Intelligence renamePerson failed", t)
            SiPeopleMutationResult(ok = false, personId = personId, error = t.message ?: "Rename failed")
        }
    }

    /**
     * Merges [sourceId] into [targetId] in System Intelligence.
     */
    suspend fun mergePeople(
        sourceId: Long,
        targetId: Long,
    ): SiPeopleMutationResult = withContext(ioDispatcher) {
        if (sourceId <= 0L || targetId <= 0L || sourceId == targetId) {
            return@withContext SiPeopleMutationResult(
                ok = false,
                personId = targetId,
                error = "Invalid sourceId or targetId",
            )
        }
        if (!backend.isInstalled() || !backend.hasRuntimePermission()) {
            return@withContext SiPeopleMutationResult(
                ok = false,
                personId = targetId,
                error = "System Intelligence unavailable",
            )
        }
        try {
            val res = backend.callMethod(
                method = METHOD_MERGE_PEOPLE,
                arg = null,
                extras = mapOf(
                    "source_person_id" to sourceId,
                    "target_person_id" to targetId,
                ),
            )
            parseMutationResult(res, fallbackPersonId = targetId)
        } catch (se: SecurityException) {
            SiPeopleMutationResult(ok = false, personId = targetId, error = se.message ?: "Approval required")
        } catch (t: Throwable) {
            Log.w(TAG, "System Intelligence mergePeople failed", t)
            SiPeopleMutationResult(ok = false, personId = targetId, error = t.message ?: "Merge failed")
        }
    }

    /**
     * Sets the hidden flag for [personId] in System Intelligence.
     */
    suspend fun setPersonHidden(
        personId: Long,
        hidden: Boolean,
    ): SiPeopleMutationResult = withContext(ioDispatcher) {
        if (personId <= 0L) {
            return@withContext SiPeopleMutationResult(ok = false, personId = personId, error = "Invalid personId")
        }
        if (!backend.isInstalled() || !backend.hasRuntimePermission()) {
            return@withContext SiPeopleMutationResult(
                ok = false,
                personId = personId,
                error = "System Intelligence unavailable",
            )
        }
        try {
            val res = backend.callMethod(
                method = METHOD_SET_PERSON_HIDDEN,
                arg = null,
                extras = mapOf(
                    "person_id" to personId,
                    "hidden" to hidden,
                ),
            )
            parseMutationResult(res, fallbackPersonId = personId)
        } catch (se: SecurityException) {
            SiPeopleMutationResult(ok = false, personId = personId, error = se.message ?: "Approval required")
        } catch (t: Throwable) {
            Log.w(TAG, "System Intelligence setPersonHidden failed", t)
            SiPeopleMutationResult(ok = false, personId = personId, error = t.message ?: "Hide update failed")
        }
    }

    // ── Fallback People Sync JSON APIs ─────────────────────────────────────────────────────

    /**
     * Exports System Intelligence's People Identity Graph JSON via `export_people_sync`
     * (falling back to querying `people_sync` if `call()` returns null).
     */
    suspend fun exportPeopleSyncJson(): String? = withContext(ioDispatcher) {
        if (!backend.isInstalled() || !backend.hasRuntimePermission()) return@withContext null
        try {
            val fromCall = backend.callMethod(METHOD_EXPORT_PEOPLE_SYNC, null, emptyMap())
                ?.str("json")
                ?.takeIf { it.isNotBlank() }
            fromCall ?: backend.queryPeopleSyncFallback()?.takeIf { it.isNotBlank() }
        } catch (se: SecurityException) {
            Log.w(TAG, "System Intelligence exportPeopleSyncJson blocked: ${se.message}")
            null
        } catch (t: Throwable) {
            Log.w(TAG, "System Intelligence exportPeopleSyncJson failed", t)
            null
        }
    }

    /**
     * Imports a People Identity Graph JSON payload into System Intelligence via `import_people_sync`.
     */
    suspend fun importPeopleSyncJson(json: String): SiPeopleSyncImportResult =
        withContext(ioDispatcher) {
            if (json.isBlank()) {
                return@withContext SiPeopleSyncImportResult(ok = false, error = "Empty JSON payload")
            }
            if (!backend.isInstalled() || !backend.hasRuntimePermission()) {
                return@withContext SiPeopleSyncImportResult(
                    ok = false,
                    error = "System Intelligence unavailable",
                )
            }
            try {
                val res = backend.callMethod(
                    method = METHOD_IMPORT_PEOPLE_SYNC,
                    arg = json,
                    extras = mapOf("json" to json),
                ) ?: return@withContext SiPeopleSyncImportResult(
                    ok = false,
                    error = "Unsupported method",
                )
                SiPeopleSyncImportResult(
                    ok = true,
                    received = res.int("received"),
                    matched = res.int("matched"),
                    created = res.int("created"),
                    merged = res.int("merged"),
                )
            } catch (se: SecurityException) {
                SiPeopleSyncImportResult(ok = false, error = se.message ?: "Approval required")
            } catch (t: Throwable) {
                Log.w(TAG, "System Intelligence importPeopleSyncJson failed", t)
                SiPeopleSyncImportResult(ok = false, error = t.message ?: "Import failed")
            }
        }

    companion object {
        private const val TAG = "SystemIntelClient"

        const val SI_PACKAGE = "com.nessuno6.systemintelligence"
        const val AUTHORITY = "com.nessuno6.systemintelligence.provider"
        const val PERMISSION_ACCESS_INDEXED_FILES =
            "com.nessuno6.systemintelligence.permission.ACCESS_INDEXED_FILES"
        const val ACTION_OPEN_AI_SETTINGS =
            "com.nessuno6.systemintelligence.ACTION_OPEN_AI_SETTINGS"
        const val ACTION_PEOPLE_CHANGED =
            "com.nessuno6.systemintelligence.ACTION_PEOPLE_CHANGED"

        const val PATH_STATS = "stats"
        const val PATH_SEARCH = "search"
        const val PATH_ITEMS = "items"
        const val PATH_PHOTOS = "photos"
        const val PATH_DESCRIBE = "describe"
        const val PATH_PEOPLE_SYNC = "people_sync"
        const val PATH_PEOPLE = "people"
        const val PATH_PERSON_PHOTOS = "person_photos"
        const val PATH_PERSON_AVATAR = "person_avatar"

        const val TYPE_PHOTO = "PHOTO"
        const val TYPE_VIDEO = "VIDEO"

        const val METHOD_AI_CONFIG_STATUS = "ai_config_status"
        const val METHOD_LOCAL_LLM_STATUS = "local_llm_status"
        const val METHOD_PEER_OFFLOAD_STATUS = "peer_offload_status"
        const val METHOD_RUN_LOCAL_LLM = "run_local_llm"
        const val METHOD_RUN_CLOUD_GEMINI = "run_cloud_gemini"
        const val METHOD_EXPORT_PEOPLE_SYNC = "export_people_sync"
        const val METHOD_IMPORT_PEOPLE_SYNC = "import_people_sync"
        const val METHOD_RENAME_PERSON = "rename_person"
        const val METHOD_MERGE_PEOPLE = "merge_people"
        const val METHOD_SET_PERSON_HIDDEN = "set_person_hidden"

        const val DEFAULT_STATUS_TIMEOUT_MS = 3_000L
        const val MAX_PROVIDER_LIMIT = 500
        const val MAX_PERSON_PHOTOS_LIMIT = 2_000
        internal const val LEGACY_SI_PERSON_ID_BASE = 900_000_000L

        const val PEOPLE_URI_STRING = "content://$AUTHORITY/$PATH_PEOPLE"

        const val DEFAULT_PHOTO_QA_SYSTEM =
            "You are a concise, helpful on-device photo assistant inside Open Gallery. " +
                "Answer directly using what is visible in the image and any extracted text."

        private val ITEM_ID_REGEX = Regex("^(?:photo|video):(\\d+)$", RegexOption.IGNORE_CASE)
        private val MEDIASTORE_URI_REGEX = Regex(
            "^content://media/(?:external|external_primary|internal)/[^?#]*/(\\d+)(?:[?#].*)?$",
            RegexOption.IGNORE_CASE,
        )
        private val MEDIA_DOCUMENTS_URI_REGEX = Regex(
            "^content://com\\.android\\.providers\\.media\\.documents/document/(?:image|video)(?:%3A|:)(\\d+)(?:[?#].*)?$",
            RegexOption.IGNORE_CASE,
        )

        @Volatile
        private var INSTANCE: SystemIntelligenceClient? = null

        fun getInstance(context: Context): SystemIntelligenceClient =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: SystemIntelligenceClient(context.applicationContext).also { INSTANCE = it }
            }

        /**
         * Opens System Intelligence's AI & Privacy settings directly, falling back to launching
         * System Intelligence's main activity if the deep-link action is unavailable.
         */
        fun openSystemIntelligenceSettings(context: Context): Boolean {
            val needsNewTask = context !is Activity
            val deepLink = Intent(ACTION_OPEN_AI_SETTINGS).apply {
                setPackage(SI_PACKAGE)
                if (needsNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val openedDeepLink = runCatching {
                context.startActivity(deepLink)
                true
            }.getOrDefault(false)
            if (openedDeepLink) return true

            val launcher = context.packageManager.getLaunchIntentForPackage(SI_PACKAGE)?.apply {
                if (needsNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            } ?: return false
            return runCatching {
                context.startActivity(launcher)
                true
            }.getOrDefault(false)
        }

        /**
         * Builds the People collection URI for ContentObserver registration:
         * `content://com.nessuno6.systemintelligence.provider/people`.
         */
        fun buildPeopleUri(): Uri = Uri.parse(PEOPLE_URI_STRING)

        /**
         * Builds the avatar content URI for a System Intelligence person ID:
         * `content://com.nessuno6.systemintelligence.provider/person_avatar/<personId>`.
         */
        fun buildPersonAvatarUriString(personId: Long): String =
            "content://$AUTHORITY/$PATH_PERSON_AVATAR/$personId"

        fun buildPersonAvatarUri(personId: Long): Uri =
            Uri.parse(buildPersonAvatarUriString(personId))

        /**
         * Extracts the positive MediaStore `_ID` from System Intelligence's `itemId`
         * (`photo:123`, `video:456`) or `uri` (`content://media/external/images/media/123`,
         * `content://media/external_primary/video/media/456`, MediaDocumentsProvider URIs).
         */
        fun parseMediaStoreId(itemId: String?, uriStr: String?): Long? {
            val cleanId = itemId?.trim().orEmpty()
            if (cleanId.isNotEmpty()) {
                ITEM_ID_REGEX.matchEntire(cleanId)?.groupValues?.getOrNull(1)
                    ?.toLongOrNull()
                    ?.takeIf { it > 0L }
                    ?.let { return it }
            }

            val cleanUri = uriStr?.trim().orEmpty()
            if (cleanUri.isNotEmpty()) {
                MEDIASTORE_URI_REGEX.matchEntire(cleanUri)?.groupValues?.getOrNull(1)
                    ?.toLongOrNull()
                    ?.takeIf { it > 0L }
                    ?.let { return it }

                MEDIA_DOCUMENTS_URI_REGEX.matchEntire(cleanUri)?.groupValues?.getOrNull(1)
                    ?.toLongOrNull()
                    ?.takeIf { it > 0L }
                    ?.let { return it }
            }

            return null
        }

        /**
         * Classifies connection state from install/permission/provider probes and any caught
         * [SecurityException] from the Zero-Trust gate or Android permission framework.
         */
        fun classifyConnectionState(
            installed: Boolean,
            hasPermission: Boolean,
            securityError: Throwable? = null,
            providerAvailable: Boolean = true,
        ): SiConnectionState {
            if (!installed) return SiConnectionState.NOT_INSTALLED
            if (!hasPermission) return SiConnectionState.PERMISSION_REQUIRED
            if (securityError != null) {
                val msg = securityError.message.orEmpty()
                if (msg.contains("Permission Denial", ignoreCase = true) &&
                    msg.contains("ACCESS_INDEXED_FILES", ignoreCase = true)
                ) {
                    return SiConnectionState.PERMISSION_REQUIRED
                }
                return SiConnectionState.APPROVAL_REQUIRED
            }
            if (!providerAvailable) return SiConnectionState.NOT_INSTALLED
            return SiConnectionState.CONNECTED
        }

        /**
         * Filters to gallery media (`PHOTO`/`VIDEO`), deduplicates hits by canonical identity
         * (keeping the highest-scoring hit and merging any richer metadata), and sorts by
         * descending score then descending timestamp.
         */
        fun mergeAndRankHits(
            hits: List<SiMediaHit>,
            limit: Int = 100,
        ): List<SiMediaHit> {
            val safeLimit = limit.coerceIn(1, MAX_PERSON_PHOTOS_LIMIT)
            val bestByKey = LinkedHashMap<String, SiMediaHit>()

            for (hit in hits) {
                if (!isGalleryMediaType(hit.type)) continue
                val key = dedupeKeyFor(hit)
                val existing = bestByKey[key]
                if (existing == null) {
                    bestByKey[key] = hit
                } else {
                    bestByKey[key] = pickBetterHit(existing, hit)
                }
            }

            return bestByKey.values
                .sortedWith(
                    compareByDescending<SiMediaHit> { it.score }
                        .thenByDescending { it.timestampMs }
                        .thenBy { it.itemId },
                )
                .take(safeLimit)
        }

        /**
         * Parses System Intelligence's `export_people_sync` JSON payload (`version = 1`).
         */
        fun parsePeopleSyncJson(rawJson: String): List<SiPeopleSyncEntry> {
            if (rawJson.isBlank()) return emptyList()
            val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return emptyList()
            val arr = root.optJSONArray("people") ?: return emptyList()
            val out = ArrayList<SiPeopleSyncEntry>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val name = obj.optString("name", "").trim()
                val isNamed = obj.optBoolean("is_named", false) && name.isNotEmpty()
                val relationship = obj.optString("relationship", "").trim()
                val isHidden = obj.optBoolean("is_hidden", false)
                val photoCount = obj.optInt("photo_count", 0).coerceAtLeast(0)
                val dim = obj.optInt("dim", 0).coerceAtLeast(0)
                val descriptorB64 = obj.optString("descriptor_b64", "").trim()
                out += SiPeopleSyncEntry(
                    name = name,
                    isNamed = isNamed,
                    relationship = relationship,
                    isHidden = isHidden,
                    photoCount = photoCount,
                    dim = dim,
                    descriptorB64 = descriptorB64,
                )
            }
            return out
        }

        /**
         * Builds a valid `import_people_sync` JSON payload (`version = 1`) compatible with
         * System Intelligence's `IndexDatabase.importPeopleSyncJson`.
         */
        fun buildPeopleSyncJson(
            entries: List<SiPeopleSyncEntry>,
            exportedAtMs: Long = System.currentTimeMillis(),
        ): String {
            val arr = JSONArray()
            for (entry in entries) {
                val cleanName = entry.name.trim()
                val obj = JSONObject().apply {
                    put("name", cleanName)
                    put("is_named", entry.isNamed && cleanName.isNotEmpty())
                    put("relationship", entry.relationship.trim())
                    put("is_hidden", entry.isHidden)
                    put("photo_count", entry.photoCount.coerceAtLeast(0))
                    if (entry.descriptorB64.isNotBlank()) {
                        if (entry.dim > 0) put("dim", entry.dim)
                        put("descriptor_b64", entry.descriptorB64.trim())
                    }
                }
                arr.put(obj)
            }
            return JSONObject()
                .put("version", 1)
                .put("exported_at_ms", exportedAtMs)
                .put("people", arr)
                .toString()
        }

        internal enum class PhotoQaRoute {
            LOCAL_LLM,
            CLOUD_GEMINI,
        }

        internal fun decidePhotoQaRoute(
            allowCloud: Boolean,
            hasCloudKeys: Boolean,
            allowPhotosInCloud: Boolean,
        ): PhotoQaRoute =
            if (allowCloud && hasCloudKeys && allowPhotosInCloud) {
                PhotoQaRoute.CLOUD_GEMINI
            } else {
                PhotoQaRoute.LOCAL_LLM
            }

        internal fun normalizeMediaTypeFilter(raw: String?): String? {
            val normalized = raw?.trim()?.uppercase().orEmpty()
            return when (normalized) {
                "", "ALL", "MEDIA" -> null
                TYPE_PHOTO -> TYPE_PHOTO
                TYPE_VIDEO -> TYPE_VIDEO
                else -> normalized
            }
        }

        internal fun isGalleryMediaType(type: String): Boolean =
            type.equals(TYPE_PHOTO, ignoreCase = true) || type.equals(TYPE_VIDEO, ignoreCase = true)

        private fun dedupeKeyFor(hit: SiMediaHit): String {
            if (hit.mediaStoreId != null && hit.mediaStoreId > 0L) {
                val prefix = if (hit.isVideo) "video" else "photo"
                return "$prefix:${hit.mediaStoreId}"
            }
            if (hit.itemId.isNotBlank()) return hit.itemId.trim().lowercase()
            if (hit.uri.isNotBlank()) return hit.uri.trim()
            return "${hit.type.uppercase()}:${hit.path.trim()}"
        }

        private fun pickBetterHit(first: SiMediaHit, second: SiMediaHit): SiMediaHit {
            val winner = if (second.score > first.score ||
                (second.score == first.score && second.timestampMs > first.timestampMs)
            ) {
                second
            } else {
                first
            }
            val loser = if (winner === first) second else first
            return winner.copy(
                shortDescription = winner.shortDescription.ifBlank { loser.shortDescription },
                bodyText = winner.bodyText.ifBlank { loser.bodyText },
                tags = winner.tags.ifBlank { loser.tags },
                uri = winner.uri.ifBlank { loser.uri },
                path = winner.path.ifBlank { loser.path },
                mimeType = winner.mimeType.ifBlank { loser.mimeType },
                lat = winner.lat ?: loser.lat,
                lng = winner.lng ?: loser.lng,
            )
        }

        internal fun buildConnectedStatus(
            stats: SiProviderBackend.StatsRow,
            aiConfig: Map<String, Any?>?,
            localLlm: Map<String, Any?>?,
            peerOffload: Map<String, Any?>?,
        ): SiStatus {
            val localReady = localLlm?.bool("ready")
                ?: aiConfig?.bool("local_llm_ready")
                ?: false
            val localName = localLlm?.str("model_name").orEmpty()
                .ifBlank { aiConfig?.str("local_llm_name").orEmpty() }
            val hasCloudKeys = aiConfig?.bool("has_api_keys") ?: false
            val allowPhotosInCloud = aiConfig?.bool("allow_photos_files_cloud") ?: false
            val peerOffloadReady =
                (peerOffload?.bool("has_charging_peer") == true) &&
                    (peerOffload.bool("peer_llm_ready"))
            val peerName = if (peerOffloadReady) {
                peerOffload?.str("peer_name").orEmpty()
            } else {
                peerOffload?.str("peer_name").orEmpty().takeIf { peerOffload?.bool("paired") == true }.orEmpty()
            }

            return SiStatus(
                state = SiConnectionState.CONNECTED,
                totalItems = stats.totalItems,
                embeddedItems = stats.embeddedItems,
                lastRunMs = stats.lastRunMs,
                lastRunSummary = stats.lastRunSummary,
                modelSignature = stats.modelSignature,
                embeddingDim = stats.embeddingDim,
                localLlmReady = localReady,
                localLlmName = localName,
                hasCloudKeys = hasCloudKeys,
                allowPhotosInCloud = allowPhotosInCloud,
                peerOffloadReady = peerOffloadReady,
                peerName = peerName,
            )
        }

        internal fun parseLocalAiAnswer(res: Map<String, Any?>?): Result<SiAiAnswer> {
            if (res == null) {
                return Result.failure(IllegalStateException("System Intelligence returned no response"))
            }
            val ok = res.bool("ok")
            val reply = res.str("reply").trim()
            if (!ok || reply.isEmpty()) {
                val err = res.str("error").ifBlank { "On-device AI did not produce an answer" }
                return Result.failure(IllegalStateException(err))
            }
            return Result.success(
                SiAiAnswer(
                    text = reply,
                    modelName = res.str("model_name"),
                    extractedOcr = res.str("extracted_ocr"),
                    offloaded = res.bool("offloaded"),
                    peerName = res.str("peer_name"),
                ),
            )
        }

        internal fun parseCloudAiAnswer(res: Map<String, Any?>?): Result<SiAiAnswer> {
            if (res == null) {
                return Result.failure(IllegalStateException("System Intelligence cloud broker returned no response"))
            }
            val ok = res.bool("ok")
            val reply = res.str("reply").trim()
            if (!ok || reply.isEmpty()) {
                val err = res.str("error").ifBlank { "Cloud AI did not produce an answer" }
                return Result.failure(IllegalStateException(err))
            }
            return Result.success(
                SiAiAnswer(
                    text = reply,
                    modelName = res.str("model_id").ifBlank { "Gemini Cloud" },
                    extractedOcr = "",
                    offloaded = false,
                    peerName = "",
                ),
            )
        }

        internal fun parseMutationResult(
            res: Map<String, Any?>?,
            fallbackPersonId: Long,
        ): SiPeopleMutationResult {
            if (res == null) {
                return SiPeopleMutationResult(
                    ok = false,
                    personId = fallbackPersonId,
                    error = "People mutation method not supported by installed System Intelligence",
                )
            }
            val ok = res.bool("ok")
            val resultingId = res.long("person_id", fallbackPersonId)
            val err = res.str("error")
            return SiPeopleMutationResult(
                ok = ok,
                personId = resultingId,
                error = if (ok) "" else err.ifBlank { "Operation failed" },
            )
        }
    }
}

private fun Map<String, Any?>?.bool(key: String, default: Boolean = false): Boolean =
    (this?.get(key) as? Boolean) ?: default

private fun Map<String, Any?>?.str(key: String, default: String = ""): String =
    (this?.get(key) as? String) ?: default

private fun Map<String, Any?>?.int(key: String, default: Int = 0): Int =
    when (val v = this?.get(key)) {
        is Int -> v
        is Number -> v.toInt()
        else -> default
    }

private fun Map<String, Any?>?.long(key: String, default: Long = 0L): Long =
    when (val v = this?.get(key)) {
        is Long -> v
        is Number -> v.toLong()
        else -> default
    }

/**
 * Production Android ContentProvider transport backing [SystemIntelligenceClient].
 */
private class AndroidSiProviderBackend(
    private val appContext: Context,
) : SiProviderBackend {

    private val baseAuthorityUri: Uri = Uri.Builder()
        .scheme("content")
        .authority(SystemIntelligenceClient.AUTHORITY)
        .build()

    override fun isInstalled(): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            appContext.packageManager.getPackageInfo(
                SystemIntelligenceClient.SI_PACKAGE,
                PackageManager.PackageInfoFlags.of(0L),
            )
        } else {
            @Suppress("DEPRECATION")
            appContext.packageManager.getPackageInfo(SystemIntelligenceClient.SI_PACKAGE, 0)
        }
        true
    }.getOrDefault(false)

    override fun isProviderAvailable(): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            appContext.packageManager.resolveContentProvider(
                SystemIntelligenceClient.AUTHORITY,
                PackageManager.ComponentInfoFlags.of(0L),
            ) != null
        } else {
            @Suppress("DEPRECATION")
            appContext.packageManager.resolveContentProvider(
                SystemIntelligenceClient.AUTHORITY,
                0,
            ) != null
        }
    }.getOrDefault(false)

    override fun hasRuntimePermission(): Boolean =
        ContextCompat.checkSelfPermission(
            appContext,
            SystemIntelligenceClient.PERMISSION_ACCESS_INDEXED_FILES,
        ) == PackageManager.PERMISSION_GRANTED

    override fun grantReadUriPermission(uri: Uri) {
        appContext.grantUriPermission(
            SystemIntelligenceClient.SI_PACKAGE,
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION,
        )
    }

    override fun queryStats(): SiProviderBackend.StatsRow? {
        val uri = uriFor(SystemIntelligenceClient.PATH_STATS).build()
        val cursor = appContext.contentResolver.query(uri, null, null, null, null) ?: return null
        return cursor.use { c ->
            if (!c.moveToFirst()) return@use null
            SiProviderBackend.StatsRow(
                totalItems = c.intCol("total_items"),
                embeddedItems = c.intCol("embedded_items"),
                lastRunMs = c.longCol("last_run_ms"),
                lastRunSummary = c.strCol("last_run_summary"),
                modelSignature = c.strCol("model_signature"),
                embeddingDim = c.intCol("embedding_dim"),
            )
        }
    }

    override fun querySearch(
        query: String,
        type: String?,
        semantic: Boolean,
        limit: Int,
    ): List<SiMediaHit> {
        val uri = uriFor(SystemIntelligenceClient.PATH_SEARCH).apply {
            appendQueryParameter("q", query)
            if (!type.isNullOrBlank()) appendQueryParameter("type", type)
            appendQueryParameter("semantic", semantic.toString())
            appendQueryParameter("limit", limit.toString())
        }.build()

        val cursor = appContext.contentResolver.query(uri, null, null, null, null) ?: return emptyList()
        return cursor.use { c ->
            val out = ArrayList<SiMediaHit>(c.count.coerceAtLeast(0))
            while (c.moveToNext()) {
                val itemId = c.strCol("id")
                val uriStr = c.strCol("uri")
                out += SiMediaHit(
                    itemId = itemId,
                    mediaStoreId = SystemIntelligenceClient.parseMediaStoreId(itemId, uriStr),
                    type = c.strCol("type"),
                    title = c.strCol("title"),
                    subtitle = c.strCol("subtitle"),
                    shortDescription = c.strCol("short_description"),
                    bodyText = c.strCol("body_text"),
                    tags = c.strCol("tags"),
                    uri = uriStr,
                    mimeType = c.strCol("mime_type"),
                    path = c.strCol("path"),
                    timestampMs = c.longCol("timestamp_ms"),
                    lat = c.doubleColOrNull("lat"),
                    lng = c.doubleColOrNull("lng"),
                    score = c.doubleColOrNull("score") ?: 0.0,
                    matchSource = c.strCol("match_source"),
                )
            }
            out
        }
    }

    override fun queryRecentPhotos(limit: Int): List<SiMediaHit> {
        val uri = uriFor("photos").apply {
            appendQueryParameter("limit", limit.toString())
        }.build()
        val cursor = appContext.contentResolver.query(uri, null, null, null, null) ?: return emptyList()
        return cursor.use { c ->
            val out = ArrayList<SiMediaHit>(c.count.coerceAtLeast(0))
            while (c.moveToNext()) {
                val itemId = c.strCol("id")
                val uriStr = c.strCol("uri")
                out += SiMediaHit(
                    itemId = itemId,
                    mediaStoreId = SystemIntelligenceClient.parseMediaStoreId(itemId, uriStr),
                    type = c.strCol("type"),
                    title = c.strCol("title"),
                    subtitle = c.strCol("subtitle"),
                    shortDescription = c.strCol("short_description"),
                    bodyText = c.strCol("body_text"),
                    tags = c.strCol("tags"),
                    uri = uriStr,
                    mimeType = c.strCol("mime_type"),
                    path = c.strCol("path"),
                    timestampMs = c.longCol("timestamp_ms"),
                    lat = c.doubleColOrNull("lat"),
                    lng = c.doubleColOrNull("lng"),
                    score = c.doubleColOrNull("score") ?: 0.0,
                    matchSource = c.strCol("match_source"),
                )
            }
            out
        }
    }

    override fun queryDescribe(
        uri: String?,
        path: String?,
        itemId: String?,
        preferAi: Boolean,
    ): SiProviderBackend.DescribeRow? {
        val queryUri = uriFor(SystemIntelligenceClient.PATH_DESCRIBE).apply {
            if (!itemId.isNullOrBlank()) appendQueryParameter("id", itemId)
            if (!uri.isNullOrBlank()) appendQueryParameter("uri", uri)
            if (!path.isNullOrBlank()) appendQueryParameter("path", path)
            appendQueryParameter("ai", preferAi.toString())
        }.build()

        val cursor = appContext.contentResolver.query(queryUri, null, null, null, null) ?: return null
        return cursor.use { c ->
            if (!c.moveToFirst()) return@use null
            SiProviderBackend.DescribeRow(
                itemId = c.strCol("id"),
                title = c.strCol("title"),
                type = c.strCol("type"),
                path = c.strCol("path"),
                uri = c.strCol("uri"),
                shortDescription = c.strCol("short_description"),
                tags = c.strCol("tags"),
            )
        }
    }

    override fun queryPeople(
        includeHidden: Boolean,
        includeSingleDay: Boolean,
    ): List<SiPerson> {
        val uri = uriFor(SystemIntelligenceClient.PATH_PEOPLE).apply {
            appendQueryParameter("include_hidden", includeHidden.toString())
            appendQueryParameter("include_single_day", includeSingleDay.toString())
        }.build()

        val cursor = appContext.contentResolver.query(uri, null, null, null, null) ?: return emptyList()
        return cursor.use { c ->
            val out = ArrayList<SiPerson>(c.count.coerceAtLeast(0))
            while (c.moveToNext()) {
                val id = c.longCol("id")
                val name = c.strCol("name")
                val isNamed = c.intCol("is_named") != 0
                out += SiPerson(
                    id = id,
                    name = name,
                    isNamed = isNamed,
                    relationship = c.strCol("relationship"),
                    isHidden = c.intCol("is_hidden") != 0,
                    photoCount = c.intCol("photo_count"),
                    distinctDays = c.intCol("distinct_days", default = 1),
                    avatarUri = c.strCol("avatar_uri"),
                    avatarScore = c.floatCol("avatar_score"),
                )
            }
            out
        }
    }

    override fun queryPersonPhotos(
        personId: Long,
        limit: Int,
    ): List<SiPersonPhoto> {
        val uri = uriFor(SystemIntelligenceClient.PATH_PERSON_PHOTOS).apply {
            appendQueryParameter("person_id", personId.toString())
            appendQueryParameter("limit", limit.toString())
        }.build()

        val cursor = appContext.contentResolver.query(uri, null, null, null, null) ?: return emptyList()
        return cursor.use { c ->
            val out = ArrayList<SiPersonPhoto>(c.count.coerceAtLeast(0))
            while (c.moveToNext()) {
                val itemId = c.strCol("item_id")
                val uriStr = c.strCol("uri")
                val explicitMediaId = c.longCol("media_id", default = -1L).takeIf { it > 0L }
                val resolvedMediaId = explicitMediaId
                    ?: SystemIntelligenceClient.parseMediaStoreId(itemId, uriStr)
                out += SiPersonPhoto(
                    itemId = itemId,
                    mediaStoreId = resolvedMediaId,
                    uri = uriStr,
                    title = c.strCol("title"),
                    path = c.strCol("path"),
                    mimeType = c.strCol("mime_type"),
                    timestampMs = c.longCol("timestamp_ms"),
                    confidence = c.floatCol("confidence"),
                    frameTimeUs = c.longCol("frame_time_us"),
                )
            }
            out
        }
    }

    override fun queryPeopleSyncFallback(): String? {
        val uri = uriFor(SystemIntelligenceClient.PATH_PEOPLE_SYNC).build()
        val cursor = appContext.contentResolver.query(uri, null, null, null, null) ?: return null
        return cursor.use { c ->
            if (!c.moveToFirst()) null else c.strCol("json").takeIf { it.isNotBlank() }
        }
    }

    override fun callMethod(
        method: String,
        arg: String?,
        extras: Map<String, Any?>,
    ): Map<String, Any?>? {
        val reqBundle = if (extras.isEmpty()) null else mapToBundle(extras)
        val resBundle = appContext.contentResolver.call(baseAuthorityUri, method, arg, reqBundle)
            ?: return null
        return bundleToMap(resBundle)
    }

    private fun uriFor(path: String): Uri.Builder =
        Uri.Builder()
            .scheme("content")
            .authority(SystemIntelligenceClient.AUTHORITY)
            .appendPath(path)

    private fun mapToBundle(map: Map<String, Any?>): Bundle = Bundle().apply {
        for ((k, v) in map) {
            when (v) {
                is Boolean -> putBoolean(k, v)
                is Int -> putInt(k, v)
                is Long -> putLong(k, v)
                is Float -> putFloat(k, v)
                is Double -> putDouble(k, v)
                is String -> putString(k, v)
            }
        }
    }

    private fun bundleToMap(bundle: Bundle): Map<String, Any?> {
        val map = LinkedHashMap<String, Any?>(bundle.size())
        for (key in bundle.keySet()) {
            @Suppress("DEPRECATION")
            map[key] = bundle.get(key)
        }
        return map
    }

    private fun Cursor.strCol(name: String, default: String = ""): String {
        val idx = getColumnIndex(name)
        if (idx < 0 || isNull(idx)) return default
        return getString(idx) ?: default
    }

    private fun Cursor.intCol(name: String, default: Int = 0): Int {
        val idx = getColumnIndex(name)
        if (idx < 0 || isNull(idx)) return default
        return getInt(idx)
    }

    private fun Cursor.longCol(name: String, default: Long = 0L): Long {
        val idx = getColumnIndex(name)
        if (idx < 0 || isNull(idx)) return default
        return getLong(idx)
    }

    private fun Cursor.floatCol(name: String, default: Float = 0f): Float {
        val idx = getColumnIndex(name)
        if (idx < 0 || isNull(idx)) return default
        return getFloat(idx)
    }

    private fun Cursor.doubleColOrNull(name: String): Double? {
        val idx = getColumnIndex(name)
        if (idx < 0 || isNull(idx)) return null
        return getDouble(idx)
    }
}
