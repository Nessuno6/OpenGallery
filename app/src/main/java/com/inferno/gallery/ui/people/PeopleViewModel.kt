@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.inferno.gallery.ui.people

import android.app.Application
import android.database.ContentObserver
import android.graphics.Bitmap
import android.graphics.Rect
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.inferno.gallery.data.SettingsRepository
import com.inferno.gallery.data.ai.FaceClusteringManager
import com.inferno.gallery.data.ai.FaceScanHelper
import com.inferno.gallery.data.ai.YuNetFaceDetector
import com.inferno.gallery.data.db.CoreMediaEntity
import com.inferno.gallery.data.db.DatabaseProvider
import com.inferno.gallery.data.db.MergeSuggestionWithPersons
import com.inferno.gallery.data.db.PersonEntity
import com.inferno.gallery.data.si.SiConnectionState
import com.inferno.gallery.data.si.SiPeopleMutationResult
import com.inferno.gallery.data.si.SiStatus
import com.inferno.gallery.data.si.SystemIntelligenceClient
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PeopleViewModel(application: Application) : AndroidViewModel(application) {

    private val database = DatabaseProvider.getDatabase(application)
    private val faceDao = database.faceDao()
    private val clusteringManager = FaceClusteringManager.getInstance(application)
    val settingsRepository = SettingsRepository.getInstance(application)
    private val siClient = SystemIntelligenceClient.getInstance(application)

    private val _siStatus = MutableStateFlow(SiStatus(state = SiConnectionState.NOT_INSTALLED))
    val siStatus: StateFlow<SiStatus> = _siStatus.asStateFlow()

    val isUsingSystemIntelligencePeople: StateFlow<Boolean> = combine(
        settingsRepository.useSystemIntelligenceFlow,
        _siStatus
    ) { useSi, status ->
        useSi && status.isConnected
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _siVisiblePeople = MutableStateFlow<List<PersonEntity>>(emptyList())
    private val _siAllPeopleIncludingHidden = MutableStateFlow<List<PersonEntity>>(emptyList())
    private val _siPeopleRevision = MutableStateFlow(0L)

    @Volatile
    private var siPeopleObserverRegistered = false

    private val siPeopleObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            refreshSiPeople()
        }
    }

    init {
        viewModelScope.launch(Dispatchers.IO) {
            faceDao.recalculateAllPersonFaceCounts()
            refreshSiPeopleInternal()
        }
        viewModelScope.launch(Dispatchers.IO) {
            settingsRepository.useSystemIntelligenceFlow.collect { enabled ->
                if (enabled) {
                    refreshSiPeopleInternal()
                }
            }
        }
    }

    private fun ensureSiPeopleObserverRegistered() {
        if (siPeopleObserverRegistered) return
        runCatching {
            getApplication<Application>().contentResolver.registerContentObserver(
                SystemIntelligenceClient.buildPeopleUri(),
                true,
                siPeopleObserver
            )
            siPeopleObserverRegistered = true
        }.onFailure { e ->
            Log.w("PeopleViewModel", "Unable to register SI people observer: ${e.message}")
        }
    }

    override fun onCleared() {
        super.onCleared()
        if (siPeopleObserverRegistered) {
            runCatching {
                getApplication<Application>().contentResolver.unregisterContentObserver(siPeopleObserver)
            }
            siPeopleObserverRegistered = false
        }
    }

    private suspend fun refreshSiPeopleInternal() {
        val status = siClient.inspectStatus()
        _siStatus.value = status
        val useSi = settingsRepository.useSystemIntelligenceFlow.first()
        if (useSi && status.isConnected) {
            ensureSiPeopleObserverRegistered()
            val allSi = siClient.getPeople(includeHidden = true, includeSingleDay = false)
            val mappedAll = allSi.map { it.toPersonEntity() }
            _siAllPeopleIncludingHidden.value = mappedAll
            _siVisiblePeople.value = mappedAll.filter { !it.isHidden }
            _siPeopleRevision.value = _siPeopleRevision.value + 1L
            _isInitialLoading.value = false
        }
    }

    fun refreshSiPeople() {
        viewModelScope.launch(Dispatchers.IO) {
            refreshSiPeopleInternal()
        }
    }

    val faceIndexWorkInfo: StateFlow<WorkInfo?> = WorkManager.getInstance(application)
        .getWorkInfosForUniqueWorkFlow("FaceIndexWorker")
        .map { it.firstOrNull() }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val faceModelDownloadWorkInfo: StateFlow<WorkInfo?> = WorkManager.getInstance(application)
        .getWorkInfosForUniqueWorkFlow("FaceModelDownloadWorker")
        .map { it.firstOrNull() }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val isFaceModelDownloaded: StateFlow<Boolean> = combine(
        faceModelDownloadWorkInfo,
        flow {
            val engine = com.inferno.gallery.data.ai.FaceRecognitionEngine.getInstance(application)
            while (true) {
                emit(engine.isModelDownloaded())
                kotlinx.coroutines.delay(3000)
            }
        }
    ) { _, _ ->
        val engine = com.inferno.gallery.data.ai.FaceRecognitionEngine.getInstance(application)
        engine.isModelDownloaded()
    }.flowOn(Dispatchers.IO).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = com.inferno.gallery.data.ai.FaceRecognitionEngine.getInstance(application).isModelDownloaded()
    )

    fun startFaceModelDownload() {
        val request = androidx.work.OneTimeWorkRequestBuilder<com.inferno.gallery.workers.FaceModelDownloadWorker>()
            .setConstraints(com.inferno.gallery.workers.utils.AiWorkerCoordinator.buildModelDownloadConstraints())
            .build()
        WorkManager.getInstance(getApplication()).enqueueUniqueWork(
            "FaceModelDownloadWorker",
            androidx.work.ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancelFaceModelDownload() {
        WorkManager.getInstance(getApplication()).cancelUniqueWork("FaceModelDownloadWorker")
    }

    val faceProgress = com.inferno.gallery.data.IndexingProgressManager.faceProgress

    val unindexedFacesCount: StateFlow<Int> = com.inferno.gallery.data.ai.AiIndexingSupport
        .observeEligibleUnindexedCount(
            db = database,
            feature = com.inferno.gallery.data.ai.AiIndexingFeature.FACE_RECOGNITION,
            configFlow = settingsRepository.aiIndexingFolderConfigFlow,
            galleryExcludedFlow = settingsRepository.excludedFoldersFlow
        )
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val totalPhotosCount: StateFlow<Int> = com.inferno.gallery.data.ai.AiIndexingSupport
        .observeEligibleTotalCount(
            db = database,
            feature = com.inferno.gallery.data.ai.AiIndexingFeature.FACE_RECOGNITION,
            configFlow = settingsRepository.aiIndexingFolderConfigFlow,
            galleryExcludedFlow = settingsRepository.excludedFoldersFlow
        )
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _isInitialLoading = MutableStateFlow(true)
    val isInitialLoading: StateFlow<Boolean> = _isInitialLoading.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedPersonIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedPersonIds: StateFlow<Set<Long>> = _selectedPersonIds.asStateFlow()

    private val _isExplicitSelectionMode = MutableStateFlow(false)

    val isSelectionMode: StateFlow<Boolean> = combine(
        _selectedPersonIds,
        _isExplicitSelectionMode
    ) { selected, explicit -> selected.isNotEmpty() || explicit }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val ignoredFacesCount: StateFlow<Int> = faceDao.observeIgnoredFaceCount()
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val promotedPersons: StateFlow<List<PersonEntity>> = combine(
        combine(
            isUsingSystemIntelligencePeople,
            _siVisiblePeople,
            faceDao.observePromotedPersons()
        ) { useSi, siPeople, localPeople ->
            if (useSi) siPeople.filter { it.isPromoted } else localPeople
        },
        settingsRepository.pinnedPeopleOrderFlow,
        _searchQuery
    ) { list, pinnedOrder, query ->
        val filtered = if (query.isBlank()) {
            list
        } else {
            list.filter { person ->
                person.name?.contains(query, ignoreCase = true) == true
            }
        }
        val orderMap = pinnedOrder.withIndex().associate { it.value to it.index }
        filtered.sortedWith(
            compareBy<PersonEntity> { !it.isFavorite }
                .thenBy { orderMap[it.id] ?: Int.MAX_VALUE }
                .thenByDescending { it.faceCount }
        )
    }
        .onEach { _isInitialLoading.value = false }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPersons: StateFlow<List<PersonEntity>> = combine(
        combine(
            isUsingSystemIntelligencePeople,
            _siVisiblePeople,
            faceDao.observeAllVisiblePersons()
        ) { useSi, siPeople, localPeople ->
            if (useSi) siPeople else localPeople
        },
        settingsRepository.pinnedPeopleOrderFlow,
        _searchQuery
    ) { list, pinnedOrder, query ->
        val filtered = if (query.isBlank()) {
            list
        } else {
            list.filter { person ->
                person.name?.contains(query, ignoreCase = true) == true
            }
        }
        val orderMap = pinnedOrder.withIndex().associate { it.value to it.index }
        filtered.sortedWith(
            compareBy<PersonEntity> { !it.isFavorite }
                .thenBy { orderMap[it.id] ?: Int.MAX_VALUE }
                .thenByDescending { it.faceCount }
        )
    }
        .onEach { _isInitialLoading.value = false }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPersonsIncludingHidden: StateFlow<List<PersonEntity>> = combine(
        isUsingSystemIntelligencePeople,
        _siAllPeopleIncludingHidden,
        faceDao.observeAllPersonsIncludingHidden()
    ) { useSi, siPeople, localPeople ->
        if (useSi) siPeople else localPeople
    }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalPeopleCount: StateFlow<Int> = combine(
        isUsingSystemIntelligencePeople,
        _siVisiblePeople,
        faceDao.observePromotedPersons()
    ) { useSi, siPeople, localPeople ->
        if (useSi) siPeople.count { it.isPromoted } else localPeople.size
    }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _isFindingMoreMatches = MutableStateFlow(false)
    val isFindingMoreMatches: StateFlow<Boolean> = _isFindingMoreMatches.asStateFlow()

    val pendingMergeSuggestions: StateFlow<List<MergeSuggestionWithPersons>> = faceDao.observePendingMergeSuggestions()
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val isMergeCardDismissed: StateFlow<Boolean> = settingsRepository.peopleMergeCardDismissedFlow
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    fun setMergeCardDismissed(dismissed: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            settingsRepository.updatePeopleMergeCardDismissed(dismissed)
        }
    }

    fun findMoreMergeSuggestions(onComplete: ((Int) -> Unit)? = null) {
        if (_isFindingMoreMatches.value) return
        viewModelScope.launch {
            _isFindingMoreMatches.value = true
            val newCount = withContext(Dispatchers.IO + NonCancellable) {
                try {
                    val added = clusteringManager.findMoreMergeSuggestions()
                    if (added > 0 || pendingMergeSuggestions.value.isNotEmpty()) {
                        settingsRepository.updatePeopleMergeCardDismissed(false)
                    }
                    added
                } catch (e: Exception) {
                    Log.e("PeopleViewModel", "Failed to find more merge matches: ${e.message}", e)
                    0
                }
            }
            _isFindingMoreMatches.value = false
            onComplete?.invoke(newCount)
        }
    }

    suspend fun getSimilarityScoresForPerson(personId: Long): Map<Long, Float> {
        return try {
            clusteringManager.computeSimilarityScoresForPerson(personId)
        } catch (e: Exception) {
            Log.e("PeopleViewModel", "Failed to compute similarity scores for person $personId: ${e.message}", e)
            emptyMap()
        }
    }

    val peopleGridCellsCount: StateFlow<Int> = settingsRepository.peopleGridCellsCountFlow
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 3)

    fun updatePeopleGridCellsCount(count: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            settingsRepository.updatePeopleGridCellsCount(count)
        }
    }

    val personDetailGridCellsCount: StateFlow<Int> = settingsRepository.personDetailGridCellsCountFlow
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 3)

    fun updatePersonDetailGridCellsCount(count: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            settingsRepository.updatePersonDetailGridCellsCount(count)
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun enterSelectionMode() {
        _isExplicitSelectionMode.value = true
    }

    fun toggleSelectPerson(personId: Long) {
        val current = _selectedPersonIds.value
        val next = if (current.contains(personId)) {
            current - personId
        } else {
            current + personId
        }
        _selectedPersonIds.value = next
        if (next.isEmpty()) {
            _isExplicitSelectionMode.value = false
        }
    }

    fun selectPeople(personIds: Collection<Long>) {
        val next = personIds.toSet()
        _selectedPersonIds.value = next
        _isExplicitSelectionMode.value = next.isNotEmpty()
    }

    fun clearSelection() {
        _selectedPersonIds.value = emptySet()
        _isExplicitSelectionMode.value = false
    }

    suspend fun checkNameCollision(personId: Long, name: String): PersonEntity? {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return null
        if (isUsingSystemIntelligencePeople.value) {
            return _siAllPeopleIncludingHidden.value.firstOrNull {
                it.id != personId && it.name.equals(trimmed, ignoreCase = true)
            }
        }
        return faceDao.findPersonByName(trimmed, personId)
    }

    fun setPersonName(personId: Long, name: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val trimmed = name.trim()
            if (isUsingSystemIntelligencePeople.value) {
                if (trimmed.isNotEmpty()) {
                    siClient.renamePerson(personId = personId, name = trimmed)
                    refreshSiPeopleInternal()
                }
            } else {
                faceDao.setPersonName(personId, trimmed.ifEmpty { null })
            }
        }
    }

    fun renamePerson(
        personId: Long,
        name: String,
        relationship: String? = null,
        contactUri: String? = null,
        onComplete: ((SiPeopleMutationResult) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO + NonCancellable) {
                val trimmed = name.trim()
                if (isUsingSystemIntelligencePeople.value) {
                    val res = siClient.renamePerson(
                        personId = personId,
                        name = trimmed,
                        relationship = relationship,
                        contactUri = contactUri
                    )
                    if (res.ok) {
                        refreshSiPeopleInternal()
                    }
                    res
                } else {
                    faceDao.setPersonName(personId, trimmed.ifEmpty { null })
                    SiPeopleMutationResult(ok = true, personId = personId)
                }
            }
            onComplete?.invoke(result)
        }
    }

    fun setPersonCover(personId: Long, cropPath: String) {
        viewModelScope.launch(Dispatchers.IO) {
            faceDao.setPersonCover(personId, cropPath)
            clusteringManager.invalidateCache()
        }
    }

    fun setMediaAsCover(personId: Long, mediaId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            val cropPath = faceDao.getCropCachePathForMedia(mediaId, personId)
            if (cropPath != null && File(cropPath).exists()) {
                faceDao.setPersonCover(personId, cropPath)
                clusteringManager.invalidateCache()
                return@launch
            }

            // Fallback: extract/generate avatar crop dynamically from the selected media
            val media = database.mediaDao().getMediaById(mediaId) ?: return@launch
            val uri = Uri.parse(media.uriString)
            val context = getApplication<Application>()
            val sampledBitmap = FaceScanHelper.decodeSampledBitmap(context, media.filePath, uri, FaceScanHelper.MAX_THUMBNAIL_DIM) ?: return@launch
            try {
                val faceCropDir = FaceScanHelper.getFaceCropDir(context)
                val cropFile = File(faceCropDir, "face_${mediaId}_cover.webp")

                val face = faceDao.getFaceForMediaAndPerson(mediaId, personId)
                val targetBox = if (face != null && face.bboxRight > face.bboxLeft && face.bboxBottom > face.bboxTop) {
                    Rect(
                        (face.bboxLeft * sampledBitmap.width).toInt().coerceIn(0, sampledBitmap.width),
                        (face.bboxTop * sampledBitmap.height).toInt().coerceIn(0, sampledBitmap.height),
                        (face.bboxRight * sampledBitmap.width).toInt().coerceIn(0, sampledBitmap.width),
                        (face.bboxBottom * sampledBitmap.height).toInt().coerceIn(0, sampledBitmap.height)
                    )
                } else {
                    // Try YuNet ONNX face detector as fallback
                    try {
                        val detectedFaces = YuNetFaceDetector.getInstance(context).detect(sampledBitmap)
                        if (detectedFaces.isNotEmpty()) {
                            val bestFace = detectedFaces.maxByOrNull { it.box.area }
                            if (bestFace != null) {
                                Rect(
                                    bestFace.box.left.toInt().coerceIn(0, sampledBitmap.width),
                                    bestFace.box.top.toInt().coerceIn(0, sampledBitmap.height),
                                    bestFace.box.right.toInt().coerceIn(0, sampledBitmap.width),
                                    bestFace.box.bottom.toInt().coerceIn(0, sampledBitmap.height)
                                )
                            } else {
                                Rect(0, 0, sampledBitmap.width, sampledBitmap.height)
                            }
                        } else {
                            Rect(0, 0, sampledBitmap.width, sampledBitmap.height)
                        }
                    } catch (_: Exception) {
                        Rect(0, 0, sampledBitmap.width, sampledBitmap.height)
                    }
                }

                val avatarBitmap = FaceScanHelper.extractNaturalPortraitCrop(
                    sampledBitmap,
                    targetBox,
                    160
                )
                try {
                    FileOutputStream(cropFile).use { out ->
                        avatarBitmap.compress(Bitmap.CompressFormat.WEBP_LOSSY, 85, out)
                    }
                    faceDao.setPersonCover(personId, cropFile.absolutePath)
                    if (face != null) {
                        faceDao.updateFace(face.copy(cropCachePath = cropFile.absolutePath))
                    }
                    clusteringManager.invalidateCache()
                } finally {
                    if (avatarBitmap !== sampledBitmap && !avatarBitmap.isRecycled) {
                        avatarBitmap.recycle()
                    }
                }
            } catch (e: Exception) {
                Log.w("PeopleViewModel", "Failed to generate cover photo: ${e.message}")
            } finally {
                if (!sampledBitmap.isRecycled) {
                    sampledBitmap.recycle()
                }
            }
        }
    }

    fun toggleFavorite(person: PersonEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val nextState = !person.isFavorite
            faceDao.setPersonFavorite(person.id, nextState)
            settingsRepository.recordPersonFavorited(person.id, nextState)
        }
    }

    fun hidePerson(personId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            if (isUsingSystemIntelligencePeople.value) {
                siClient.setPersonHidden(personId, hidden = true)
                refreshSiPeopleInternal()
            } else {
                faceDao.setPersonHidden(personId, true)
            }
            _selectedPersonIds.value = _selectedPersonIds.value - personId
        }
    }

    fun unhidePerson(personId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            if (isUsingSystemIntelligencePeople.value) {
                siClient.setPersonHidden(personId, hidden = false)
                refreshSiPeopleInternal()
            } else {
                faceDao.setPersonHidden(personId, false)
            }
        }
    }

    fun removeMediaFromPerson(personId: Long, mediaIds: List<Long>) {
        viewModelScope.launch(Dispatchers.IO) {
            faceDao.unassignFacesFromPersonChunked(mediaIds, personId)
            val remaining = faceDao.getFaceCountForPerson(personId)
            if (remaining == 0) {
                faceDao.deletePerson(personId)
            } else {
                faceDao.updatePersonFaceCount(personId, remaining)
            }
            clusteringManager.invalidateCache()
        }
    }

    fun dismissPersonsAsNotFaces(
        personIds: List<Long>,
        suppressSimilar: Boolean = true,
        onComplete: ((Int) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val removed = withContext(Dispatchers.IO + NonCancellable) {
                try {
                    clusteringManager.dismissPersonsAsNotFaces(personIds, suppressSimilar)
                } catch (e: Exception) {
                    Log.e("PeopleViewModel", "Failed to dismiss non-face persons: ${e.message}", e)
                    0
                }
            }
            if (removed > 0) {
                clearSelection()
            }
            onComplete?.invoke(removed)
        }
    }

    fun dismissMediaAsNotFaces(
        personId: Long,
        mediaIds: List<Long>,
        suppressSimilar: Boolean = true,
        onComplete: ((Int, Boolean) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO + NonCancellable) {
                try {
                    val removed = clusteringManager.dismissMediaFacesAsNotFaces(personId, mediaIds, suppressSimilar)
                    val stillExists = faceDao.getPersonById(personId) != null
                    Pair(removed, stillExists)
                } catch (e: Exception) {
                    Log.e("PeopleViewModel", "Failed to dismiss media faces as non-faces: ${e.message}", e)
                    Pair(0, true)
                }
            }
            onComplete?.invoke(result.first, result.second)
        }
    }

    fun clearIgnoredFaces(onComplete: (() -> Unit)? = null) {
        viewModelScope.launch {
            withContext(Dispatchers.IO + NonCancellable) {
                try {
                    clusteringManager.clearIgnoredFaces()
                } catch (e: Exception) {
                    Log.e("PeopleViewModel", "Failed to clear ignored faces: ${e.message}", e)
                }
            }
            onComplete?.invoke()
        }
    }

    fun mergePersons(
        sourcePersonId: Long,
        targetPersonId: Long,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val success = withContext(Dispatchers.IO + NonCancellable) {
                try {
                    if (isUsingSystemIntelligencePeople.value) {
                        val res = siClient.mergePeople(sourcePersonId, targetPersonId)
                        if (res.ok) {
                            refreshSiPeopleInternal()
                        }
                        res.ok
                    } else {
                        clusteringManager.mergePersons(sourcePersonId, targetPersonId)
                        true
                    }
                } catch (e: Exception) {
                    Log.e("PeopleViewModel", "Failed to merge persons: ${e.message}", e)
                    false
                }
            }
            if (success) {
                clearSelection()
            }
            onComplete?.invoke(success)
        }
    }

    fun mergeMultiplePersons(
        sourcePersonIds: List<Long>,
        targetPersonId: Long,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val success = withContext(Dispatchers.IO + NonCancellable) {
                try {
                    if (isUsingSystemIntelligencePeople.value) {
                        var currentTarget = targetPersonId
                        var anyMerged = false
                        for (sourceId in sourcePersonIds.distinct()) {
                            if (sourceId == currentTarget) continue
                            val res = siClient.mergePeople(sourceId, currentTarget)
                            if (res.ok) {
                                anyMerged = true
                                if (res.personId > 0L) currentTarget = res.personId
                            }
                        }
                        if (anyMerged) {
                            refreshSiPeopleInternal()
                        }
                        anyMerged
                    } else {
                        clusteringManager.mergeMultiplePersons(sourcePersonIds, targetPersonId)
                        true
                    }
                } catch (e: Exception) {
                    Log.e("PeopleViewModel", "Failed to merge multiple persons: ${e.message}", e)
                    false
                }
            }
            if (success) {
                clearSelection()
            }
            onComplete?.invoke(success)
        }
    }

    fun moveMediaToPerson(
        sourcePersonId: Long,
        targetPersonId: Long,
        mediaIds: List<Long>,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val success = withContext(Dispatchers.IO + NonCancellable) {
                try {
                    clusteringManager.reassignMediaToPerson(sourcePersonId, targetPersonId, mediaIds)
                    true
                } catch (e: Exception) {
                    Log.e("PeopleViewModel", "Failed to move media to person: ${e.message}", e)
                    false
                }
            }
            onComplete?.invoke(success)
        }
    }

    fun createPersonAndMoveMedia(
        sourcePersonId: Long,
        name: String,
        mediaIds: List<Long>,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val success = withContext(Dispatchers.IO + NonCancellable) {
                try {
                    val trimmed = name.trim()
                    val existing = faceDao.findPersonByName(trimmed, excludePersonId = -1L)
                    val targetPersonId = if (existing != null) {
                        existing.id
                    } else {
                        faceDao.insertPerson(
                            PersonEntity(
                                name = trimmed,
                                isPromoted = true,
                                createdAt = System.currentTimeMillis()
                            )
                        )
                    }
                    clusteringManager.reassignMediaToPerson(sourcePersonId, targetPersonId, mediaIds)
                    true
                } catch (e: Exception) {
                    Log.e("PeopleViewModel", "Failed to create person and move media: ${e.message}", e)
                    false
                }
            }
            onComplete?.invoke(success)
        }
    }

    fun acceptMergeSuggestion(suggestion: MergeSuggestionWithPersons) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val pA = suggestion.personA
                val pB = suggestion.personB
                // The person with a name or higher faceCount becomes the target
                val (target, source) = if (!pA.name.isNullOrBlank() || pA.faceCount >= pB.faceCount) {
                    Pair(pA, pB)
                } else {
                    Pair(pB, pA)
                }
                clusteringManager.mergePersons(sourcePersonId = source.id, targetPersonId = target.id)
            } catch (e: Exception) {
                Log.e("PeopleViewModel", "Failed to accept merge suggestion: ${e.message}", e)
            }
        }
    }

    fun dismissMergeSuggestion(suggestion: MergeSuggestionWithPersons) {
        viewModelScope.launch(Dispatchers.IO) {
            faceDao.setMergeSuggestionStatus(suggestion.suggestion.personIdA, suggestion.suggestion.personIdB, "DISMISSED")
        }
    }

    fun observeMediaForPerson(personId: Long): Flow<List<CoreMediaEntity>> {
        return combine(
            isUsingSystemIntelligencePeople,
            _siPeopleRevision
        ) { useSi, rev -> useSi to rev }
            .flatMapLatest { (useSi, _) ->
                if (useSi) {
                    flow {
                        emit(loadSiMediaForPerson(personId))
                    }
                } else {
                    faceDao.observeMediaForPerson(personId)
                }
            }
            .flowOn(Dispatchers.IO)
    }

    private suspend fun loadSiMediaForPerson(personId: Long): List<CoreMediaEntity> {
        val siPhotos = siClient.getPhotosForPerson(personId = personId, limit = 500)
        if (siPhotos.isEmpty()) return emptyList()

        val mediaDao = database.mediaDao()
        val vaultUris = database.vaultDao().getAllOriginalUris().toHashSet()
        val vaultPaths = database.vaultDao().getAllOriginalPaths().toHashSet()
        val mediaIds = siPhotos.mapNotNull { it.mediaStoreId }.distinct()
        val entitiesById = if (mediaIds.isNotEmpty()) {
            mediaDao.getMediaByIdsListChunked(mediaIds).associateBy { it.id }
        } else {
            emptyMap()
        }

        val resolved = LinkedHashMap<Long, CoreMediaEntity>(siPhotos.size)
        for (photo in siPhotos) {
            val entity = photo.mediaStoreId?.let { entitiesById[it] }
                ?: photo.uri.takeIf { it.isNotBlank() }?.let { mediaDao.getMediaByUri(it) }
                ?: photo.path.takeIf { it.isNotBlank() }?.let { mediaDao.getMediaByPath(it) }
            if (entity != null &&
                entity.bucketName != "Trash" &&
                entity.uriString !in vaultUris &&
                entity.filePath !in vaultPaths
            ) {
                resolved.putIfAbsent(entity.id, entity)
            }
        }
        return resolved.values.sortedByDescending { it.dateAdded }
    }

    fun observePerson(personId: Long): Flow<PersonEntity?> =
        isUsingSystemIntelligencePeople.flatMapLatest { useSi ->
            if (useSi) {
                _siAllPeopleIncludingHidden.map { list -> list.find { it.id == personId } }
            } else {
                flow {
                    emit(faceDao.getPersonById(personId))
                    faceDao.observeAllVisiblePersons().collect { list ->
                        emit(list.find { it.id == personId })
                    }
                }
            }
        }.flowOn(Dispatchers.IO)

    fun startFaceIndexing(forceRescan: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            if (settingsRepository.useSystemIntelligenceFlow.first() && siClient.inspectStatus().isConnected) {
                refreshSiPeopleInternal()
                return@launch
            }
            val engine = com.inferno.gallery.data.ai.FaceRecognitionEngine.getInstance(getApplication())
            if (!engine.isModelDownloaded()) {
                startFaceModelDownload()
                return@launch
            }
            if (forceRescan) {
                faceDao.clearAllFaceStatuses()
            }
            val request = androidx.work.OneTimeWorkRequestBuilder<com.inferno.gallery.workers.FaceIndexWorker>().build()
            WorkManager.getInstance(getApplication()).enqueueUniqueWork(
                "FaceIndexWorker",
                androidx.work.ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }

    fun consolidateClusters() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                clusteringManager.consolidateClusters()
            } catch (e: Exception) {
                Log.e("PeopleViewModel", "Failed to consolidate clusters: ${e.message}", e)
            }
        }
    }

    fun stopFaceIndexing() {
        WorkManager.getInstance(getApplication()).cancelUniqueWork("FaceIndexWorker")
        com.inferno.gallery.data.IndexingProgressManager.updateFaceProgress(
            isIndexing = false,
            progress = 0,
            total = 0
        )
    }
}
