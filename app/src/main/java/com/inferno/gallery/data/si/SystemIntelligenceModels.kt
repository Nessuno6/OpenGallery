package com.inferno.gallery.data.si

import androidx.compose.runtime.Immutable
import com.inferno.gallery.data.db.PersonEntity

/**
 * Connection state between Open Gallery and the on-device System Intelligence app
 * (`com.nessuno6.systemintelligence`).
 */
enum class SiConnectionState {
    /** System Intelligence package (or its provider) is not installed on this device. */
    NOT_INSTALLED,

    /** System Intelligence is installed, but the runtime permission has not been granted yet. */
    PERMISSION_REQUIRED,

    /**
     * Runtime permission is granted, but System Intelligence's Zero-Trust gate rejected the query
     * (either external access is globally locked, or Open Gallery is not yet allowlisted in Privacy).
     */
    APPROVAL_REQUIRED,

    /** Connected and authorized to query System Intelligence's on-device index and AI engines. */
    CONNECTED,
}

/**
 * Snapshot of System Intelligence availability, index health, and AI capabilities.
 */
@Immutable
data class SiStatus(
    val state: SiConnectionState,
    val totalItems: Int = 0,
    val embeddedItems: Int = 0,
    val lastRunMs: Long = 0L,
    val lastRunSummary: String = "",
    val modelSignature: String = "",
    val embeddingDim: Int = 0,
    val localLlmReady: Boolean = false,
    val localLlmName: String = "",
    val hasCloudKeys: Boolean = false,
    val allowPhotosInCloud: Boolean = false,
    val peerOffloadReady: Boolean = false,
    val peerName: String = "",
) {
    val isConnected: Boolean
        get() = state == SiConnectionState.CONNECTED

    val canAskAboutPhoto: Boolean
        get() = isConnected && (localLlmReady || peerOffloadReady || (hasCloudKeys && allowPhotosInCloud))
}

/**
 * A photo or video search hit returned by System Intelligence's hybrid semantic + keyword index.
 */
@Immutable
data class SiMediaHit(
    val itemId: String,
    val mediaStoreId: Long?,
    val type: String,
    val title: String,
    val subtitle: String = "",
    val shortDescription: String = "",
    val bodyText: String = "",
    val tags: String = "",
    val uri: String = "",
    val mimeType: String = "",
    val path: String = "",
    val timestampMs: Long = 0L,
    val lat: Double? = null,
    val lng: Double? = null,
    val score: Double = 0.0,
    val matchSource: String = "",
) {
    val isVideo: Boolean
        get() = type.equals("VIDEO", ignoreCase = true) ||
            mimeType.startsWith("video/", ignoreCase = true)

    val tagList: List<String>
        get() = parseTagList(tags)

    /** Best concise snippet describing why this item matched a search query. */
    val displaySnippet: String
        get() = shortDescription.ifBlank {
            bodyText.lineSequence()
                .map { it.trim() }
                .firstOrNull { it.isNotEmpty() }
                .orEmpty()
        }.ifBlank { subtitle }
}

/**
 * On-device AI/heuristic description and cached OCR text for a single media item.
 */
@Immutable
data class SiDescription(
    val itemId: String,
    val shortDescription: String,
    val tags: String = "",
    val bodyText: String = "",
) {
    val tagList: List<String>
        get() = parseTagList(tags)
}

/**
 * Answer returned by `askAboutPhoto` via AICore Gemini Nano, local VLM, paired peer offload,
 * or opt-in cloud Gemini.
 */
@Immutable
data class SiAiAnswer(
    val text: String,
    val modelName: String = "",
    val extractedOcr: String = "",
    val offloaded: Boolean = false,
    val peerName: String = "",
)

/**
 * UI state for Detail-screen visual Q&A ("Ask System Intelligence about this photo").
 */
@Immutable
sealed interface SiAskUiState {
    @Immutable
    data object Idle : SiAskUiState

    @Immutable
    data class Loading(val prompt: String = "") : SiAskUiState

    @Immutable
    data class Answer(val answer: SiAiAnswer, val prompt: String = "") : SiAskUiState

    @Immutable
    data class Error(val message: String, val prompt: String = "") : SiAskUiState
}

/**
 * A recognized person cluster owned by System Intelligence (ArcFace 512-d).
 */
@Immutable
data class SiPerson(
    val id: Long,
    val name: String,
    val isNamed: Boolean,
    val relationship: String = "",
    val isHidden: Boolean = false,
    val photoCount: Int = 0,
    val distinctDays: Int = 1,
    val avatarUri: String = "",
    val avatarScore: Float = 0f,
) {
    val displayName: String
        get() = name.trim().takeIf { isNamed && it.isNotEmpty() }.orEmpty()

    /**
     * Projects this System Intelligence person into Open Gallery's Room [PersonEntity] shape
     * so existing People UI components can render it seamlessly (with [avatarUri] in `coverCropPath`).
     */
    fun toPersonEntity(): PersonEntity = PersonEntity(
        id = id,
        name = displayName.ifEmpty { null },
        coverCropPath = avatarUri.takeIf { it.isNotBlank() },
        isHidden = isHidden,
        isFavorite = false,
        isPromoted = isNamed || distinctDays >= 2 || photoCount >= 3,
        faceCount = photoCount,
        centroid = null,
    )
}

/**
 * A photo or video frame linked to a [SiPerson] in System Intelligence.
 */
@Immutable
data class SiPersonPhoto(
    val itemId: String,
    val mediaStoreId: Long?,
    val uri: String = "",
    val title: String = "",
    val path: String = "",
    val mimeType: String = "",
    val timestampMs: Long = 0L,
    val confidence: Float = 0f,
    val frameTimeUs: Long = 0L,
) {
    val isVideo: Boolean
        get() = itemId.startsWith("video:", ignoreCase = true) ||
            mimeType.startsWith("video/", ignoreCase = true)
}

/**
 * Outcome of a People mutation (`rename_person`, `merge_people`, `set_person_hidden`).
 */
@Immutable
data class SiPeopleMutationResult(
    val ok: Boolean,
    val personId: Long = -1L,
    val error: String = "",
)

/**
 * Outcome of `import_people_sync`.
 */
@Immutable
data class SiPeopleSyncImportResult(
    val ok: Boolean = true,
    val received: Int = 0,
    val matched: Int = 0,
    val created: Int = 0,
    val merged: Int = 0,
    val error: String = "",
)

/**
 * A single entry in System Intelligence's fallback People Sync JSON payload (`version = 1`).
 */
@Immutable
data class SiPeopleSyncEntry(
    val name: String,
    val isNamed: Boolean,
    val relationship: String = "",
    val isHidden: Boolean = false,
    val photoCount: Int = 0,
    val dim: Int = 0,
    val descriptorB64: String = "",
)

internal fun parseTagList(raw: String): List<String> =
    raw.split(',', ';', '|')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()
