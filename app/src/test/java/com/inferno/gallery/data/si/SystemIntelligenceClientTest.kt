package com.inferno.gallery.data.si

import android.net.FakeUri
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SystemIntelligenceClientTest {

    // ── Fake SiProviderBackend for deterministic JVM client tests ──

    private class FakeBackend : SiProviderBackend {
        var installed: Boolean = true
        var providerAvailable: Boolean = true
        var permissionGranted: Boolean = true
        var statsHandler: () -> SiProviderBackend.StatsRow? = {
            SiProviderBackend.StatsRow(
                totalItems = 420,
                embeddedItems = 380,
                lastRunMs = 1_750_000_000_000L,
                lastRunSummary = "Indexed 420 items",
                modelSignature = "embeddinggemma-q4",
                embeddingDim = 256,
            )
        }
        var searchHandler: (String, String?, Boolean, Int) -> List<SiMediaHit> = { _, _, _, _ -> emptyList() }
        var describeHandler: (String?, String?, String?, Boolean) -> SiProviderBackend.DescribeRow? =
            { _, _, _, _ -> null }
        var peopleHandler: (Boolean, Boolean) -> List<SiPerson> = { _, _ -> emptyList() }
        var personPhotosHandler: (Long, Int) -> List<SiPersonPhoto> = { _, _ -> emptyList() }
        var peopleSyncFallbackHandler: () -> String? = { null }
        var callHandler: (String, String?, Map<String, Any?>) -> Map<String, Any?>? = { _, _, _ -> null }

        val grantedUris = mutableListOf<String>()
        val callLog = mutableListOf<Triple<String, String?, Map<String, Any?>>>()
        val searchQueries = mutableListOf<Triple<String, String?, Boolean>>()

        override fun isInstalled(): Boolean = installed
        override fun isProviderAvailable(): Boolean = providerAvailable
        override fun hasRuntimePermission(): Boolean = permissionGranted
        override fun grantReadUriPermission(uri: Uri) {
            grantedUris += uri.toString()
        }

        override fun queryStats(): SiProviderBackend.StatsRow? = statsHandler()
        override fun querySearch(query: String, type: String?, semantic: Boolean, limit: Int): List<SiMediaHit> {
            searchQueries += Triple(query, type, semantic)
            return searchHandler(query, type, semantic, limit)
        }

        override fun queryDescribe(
            uri: String?,
            path: String?,
            itemId: String?,
            preferAi: Boolean,
        ): SiProviderBackend.DescribeRow? = describeHandler(uri, path, itemId, preferAi)

        override fun queryPeople(includeHidden: Boolean, includeSingleDay: Boolean): List<SiPerson> =
            peopleHandler(includeHidden, includeSingleDay)

        override fun queryPersonPhotos(personId: Long, limit: Int): List<SiPersonPhoto> =
            personPhotosHandler(personId, limit)

        override fun queryPeopleSyncFallback(): String? = peopleSyncFallbackHandler()

        override fun callMethod(
            method: String,
            arg: String?,
            extras: Map<String, Any?>,
        ): Map<String, Any?>? {
            callLog += Triple(method, arg, extras)
            return callHandler(method, arg, extras)
        }
    }

    private fun clientWith(backend: FakeBackend) = SystemIntelligenceClient(
        backend = backend,
        ioDispatcher = Dispatchers.Unconfined,
    )

    // ── parseMediaStoreId tests ──

    @Test
    fun `parseMediaStoreId parses photo and video itemIds`() {
        assertEquals(123L, SystemIntelligenceClient.parseMediaStoreId("photo:123", null))
        assertEquals(456L, SystemIntelligenceClient.parseMediaStoreId("video:456", null))
        assertEquals(789L, SystemIntelligenceClient.parseMediaStoreId("PHOTO:789", ""))
        assertEquals(42L, SystemIntelligenceClient.parseMediaStoreId("  Video:42  ", null))
    }

    @Test
    fun `parseMediaStoreId falls back to MediaStore and MediaDocuments URIs`() {
        assertEquals(
            1001L,
            SystemIntelligenceClient.parseMediaStoreId(
                "file:1001",
                "content://media/external/images/media/1001",
            ),
        )
        assertEquals(
            2002L,
            SystemIntelligenceClient.parseMediaStoreId(
                null,
                "content://media/external_primary/video/media/2002?requireOriginal=1",
            ),
        )
        assertEquals(
            3003L,
            SystemIntelligenceClient.parseMediaStoreId(
                "",
                "content://media/internal/images/media/3003",
            ),
        )
        assertEquals(
            4004L,
            SystemIntelligenceClient.parseMediaStoreId(
                null,
                "content://com.android.providers.media.documents/document/image%3A4004",
            ),
        )
        assertEquals(
            5005L,
            SystemIntelligenceClient.parseMediaStoreId(
                null,
                "content://com.android.providers.media.documents/document/video:5005",
            ),
        )
    }

    @Test
    fun `parseMediaStoreId rejects non-media ids, invalid uris, zero, and negative values`() {
        assertNull(SystemIntelligenceClient.parseMediaStoreId("file:999", null))
        assertNull(SystemIntelligenceClient.parseMediaStoreId("contact:12", null))
        assertNull(SystemIntelligenceClient.parseMediaStoreId("photo:0", null))
        assertNull(SystemIntelligenceClient.parseMediaStoreId("video:-5", null))
        assertNull(SystemIntelligenceClient.parseMediaStoreId("photo:999999999999999999999999", null))
        assertNull(
            SystemIntelligenceClient.parseMediaStoreId(
                null,
                "file:///storage/emulated/0/DCIM/Camera/12345.jpg",
            ),
        )
        assertNull(
            SystemIntelligenceClient.parseMediaStoreId(
                null,
                "content://com.example.other/items/123",
            ),
        )
        assertNull(SystemIntelligenceClient.parseMediaStoreId(null, null))
    }

    // ── Hit ranking & deduplication tests ──

    @Test
    fun `mergeAndRankHits filters non-media, dedupes keeping highest score and richest fields, and sorts`() {
        val hits = listOf(
            SiMediaHit(
                itemId = "file:1",
                mediaStoreId = null,
                type = "FILE",
                title = "Passport.pdf",
                score = 0.99,
            ),
            SiMediaHit(
                itemId = "photo:10",
                mediaStoreId = 10L,
                type = "PHOTO",
                title = "IMG_10.jpg",
                shortDescription = "",
                bodyText = "Boarding pass NYC",
                score = 0.72,
                timestampMs = 1_000L,
            ),
            SiMediaHit(
                itemId = "photo:10",
                mediaStoreId = 10L,
                type = "PHOTO",
                title = "IMG_10.jpg",
                shortDescription = "Airport boarding pass on desk",
                bodyText = "",
                score = 0.88,
                timestampMs = 1_000L,
            ),
            SiMediaHit(
                itemId = "video:20",
                mediaStoreId = 20L,
                type = "VIDEO",
                title = "VID_20.mp4",
                score = 0.95,
                timestampMs = 500L,
            ),
            SiMediaHit(
                itemId = "photo:30",
                mediaStoreId = 30L,
                type = "PHOTO",
                title = "IMG_30.jpg",
                score = 0.88,
                timestampMs = 2_000L,
            ),
        )

        val ranked = SystemIntelligenceClient.mergeAndRankHits(hits, limit = 10)
        assertEquals(3, ranked.size)
        assertEquals("video:20", ranked[0].itemId)
        assertEquals("photo:30", ranked[1].itemId) // same score 0.88 as photo:10, newer timestamp
        assertEquals("photo:10", ranked[2].itemId)
        // Rich fields from lower-scored duplicate were merged into the winner
        assertEquals("Airport boarding pass on desk", ranked[2].shortDescription)
        assertEquals("Boarding pass NYC", ranked[2].bodyText)
    }

    @Test
    fun `mergeAndRankHits enforces limit`() {
        val hits = (1..10).map { idx ->
            SiMediaHit(
                itemId = "photo:$idx",
                mediaStoreId = idx.toLong(),
                type = "PHOTO",
                title = "IMG_$idx.jpg",
                score = idx * 0.1,
            )
        }
        val top3 = SystemIntelligenceClient.mergeAndRankHits(hits, limit = 3)
        assertEquals(listOf("photo:10", "photo:9", "photo:8"), top3.map { it.itemId })
    }

    // ── Connection state classification tests ──

    @Test
    fun `classifyConnectionState covers install, permission, Zero-Trust lock, and connected states`() {
        assertEquals(
            SiConnectionState.NOT_INSTALLED,
            SystemIntelligenceClient.classifyConnectionState(installed = false, hasPermission = false),
        )
        assertEquals(
            SiConnectionState.PERMISSION_REQUIRED,
            SystemIntelligenceClient.classifyConnectionState(installed = true, hasPermission = false),
        )
        assertEquals(
            SiConnectionState.APPROVAL_REQUIRED,
            SystemIntelligenceClient.classifyConnectionState(
                installed = true,
                hasPermission = true,
                securityError = SecurityException("System Intelligence index is locked: external app access is disabled"),
            ),
        )
        assertEquals(
            SiConnectionState.APPROVAL_REQUIRED,
            SystemIntelligenceClient.classifyConnectionState(
                installed = true,
                hasPermission = true,
                securityError = SecurityException("Access to System Intelligence indexed files is not approved for com.nessuno6.opengallery"),
            ),
        )
        assertEquals(
            SiConnectionState.PERMISSION_REQUIRED,
            SystemIntelligenceClient.classifyConnectionState(
                installed = true,
                hasPermission = true,
                securityError = SecurityException(
                    "Permission Denial: opening provider requires com.nessuno6.systemintelligence.permission.ACCESS_INDEXED_FILES",
                ),
            ),
        )
        assertEquals(
            SiConnectionState.NOT_INSTALLED,
            SystemIntelligenceClient.classifyConnectionState(
                installed = true,
                hasPermission = true,
                securityError = null,
                providerAvailable = false,
            ),
        )
        assertEquals(
            SiConnectionState.CONNECTED,
            SystemIntelligenceClient.classifyConnectionState(
                installed = true,
                hasPermission = true,
                securityError = null,
                providerAvailable = true,
            ),
        )
    }

    @Test
    fun `inspectStatus classifies SecurityException as APPROVAL_REQUIRED without issuing extra calls`() =
        runBlocking {
            val backend = FakeBackend().apply {
                statsHandler = {
                    throw SecurityException("Access to System Intelligence indexed files is not approved for com.nessuno6.opengallery")
                }
            }
            val status = clientWith(backend).inspectStatus()
            assertEquals(SiConnectionState.APPROVAL_REQUIRED, status.state)
            assertFalse(status.isConnected)
            assertTrue("Should stop before calling AI methods when blocked", backend.callLog.isEmpty())
        }

    @Test
    fun `inspectStatus aggregates stats, ai_config_status, local_llm_status, and peer_offload_status`() =
        runBlocking {
            val backend = FakeBackend().apply {
                callHandler = { method, _, _ ->
                    when (method) {
                        SystemIntelligenceClient.METHOD_AI_CONFIG_STATUS -> mapOf(
                            "has_api_keys" to true,
                            "allow_photos_files_cloud" to true,
                            "local_llm_ready" to true,
                            "local_llm_name" to "Gemini Nano (AICore)",
                        )
                        SystemIntelligenceClient.METHOD_LOCAL_LLM_STATUS -> mapOf(
                            "ready" to true,
                            "model_name" to "Gemini Nano · Gemma 4 E4B",
                        )
                        SystemIntelligenceClient.METHOD_PEER_OFFLOAD_STATUS -> mapOf(
                            "paired" to true,
                            "has_charging_peer" to true,
                            "peer_llm_ready" to true,
                            "peer_name" to "Galaxy Tab S9",
                        )
                        else -> null
                    }
                }
            }

            val status = clientWith(backend).inspectStatus()
            assertEquals(SiConnectionState.CONNECTED, status.state)
            assertTrue(status.isConnected)
            assertTrue(status.canAskAboutPhoto)
            assertEquals(420, status.totalItems)
            assertEquals(380, status.embeddedItems)
            assertEquals("embeddinggemma-q4", status.modelSignature)
            assertEquals(256, status.embeddingDim)
            assertTrue(status.localLlmReady)
            assertEquals("Gemini Nano · Gemma 4 E4B", status.localLlmName)
            assertTrue(status.hasCloudKeys)
            assertTrue(status.allowPhotosInCloud)
            assertTrue(status.peerOffloadReady)
            assertEquals("Galaxy Tab S9", status.peerName)
        }

    // ── searchMedia, describeMedia, askAboutPhoto tests ──

    @Test
    fun `searchMedia queries both PHOTO and VIDEO when typeFilter is null and merges results`() =
        runBlocking {
            val backend = FakeBackend().apply {
                searchHandler = { _, type, _, _ ->
                    when (type) {
                        "PHOTO" -> listOf(
                            SiMediaHit(
                                itemId = "photo:11",
                                mediaStoreId = 11L,
                                type = "PHOTO",
                                title = "Beach.jpg",
                                score = 0.85,
                            ),
                        )
                        "VIDEO" -> listOf(
                            SiMediaHit(
                                itemId = "video:22",
                                mediaStoreId = 22L,
                                type = "VIDEO",
                                title = "Surf.mp4",
                                score = 0.92,
                            ),
                        )
                        else -> emptyList()
                    }
                }
            }

            val hits = clientWith(backend).searchMedia("beach", typeFilter = null, semantic = true, limit = 50)
            assertEquals(listOf("PHOTO", "VIDEO"), backend.searchQueries.map { it.second })
            assertEquals(listOf("video:22", "photo:11"), hits.map { it.itemId })
        }

    @Test
    fun `describeMedia returns description and enriches cached body_text OCR`() = runBlocking {
        val uri = FakeUri("content://media/external/images/media/77")
        val backend = FakeBackend().apply {
            describeHandler = { _, _, _, _ ->
                SiProviderBackend.DescribeRow(
                    itemId = "photo:77",
                    title = "Receipt_Coffee.jpg",
                    type = "PHOTO",
                    path = "/sdcard/DCIM/Receipt_Coffee.jpg",
                    uri = uri.toString(),
                    shortDescription = "Coffee shop receipt for $6.50",
                    tags = "receipt, coffee, document",
                )
            }
            searchHandler = { _, _, semantic, _ ->
                assertFalse("Cached OCR lookup should avoid semantic embedding", semantic)
                listOf(
                    SiMediaHit(
                        itemId = "photo:77",
                        mediaStoreId = 77L,
                        type = "PHOTO",
                        title = "Receipt_Coffee.jpg",
                        bodyText = "LATTE $6.50 THANK YOU",
                        score = 1.0,
                    ),
                )
            }
        }

        val desc = clientWith(backend).describeMedia(uri, preferAi = true)
        assertNotNull(desc)
        assertEquals("photo:77", desc!!.itemId)
        assertEquals("Coffee shop receipt for \$6.50", desc.shortDescription)
        assertEquals(listOf("receipt", "coffee", "document"), desc.tagList)
        assertEquals("LATTE \$6.50 THANK YOU", desc.bodyText)
    }

    @Test
    fun `askAboutPhoto grants URI permission and routes between local LLM and cloud Gemini`() =
        runBlocking {
            val uri = FakeUri("content://media/external/images/media/88")
            val backend = FakeBackend().apply {
                callHandler = { method, _, _ ->
                    when (method) {
                        SystemIntelligenceClient.METHOD_AI_CONFIG_STATUS -> mapOf(
                            "has_api_keys" to true,
                            "allow_photos_files_cloud" to false,
                        )
                        SystemIntelligenceClient.METHOD_RUN_LOCAL_LLM -> mapOf(
                            "ok" to true,
                            "reply" to "It is a golden retriever on a lawn.",
                            "model_name" to "Gemini Nano (AICore)",
                            "extracted_ocr" to "",
                            "offloaded" to true,
                            "peer_name" to "Galaxy Tab",
                        )
                        SystemIntelligenceClient.METHOD_RUN_CLOUD_GEMINI -> mapOf(
                            "ok" to true,
                            "reply" to "Cloud answer",
                            "model_id" to "gemini-2.5-flash",
                        )
                        else -> null
                    }
                }
            }

            // Even with allowCloud = true, allow_photos_files_cloud = false must keep it local!
            val localAnswer = clientWith(backend)
                .askAboutPhoto(uri, "What dog is this?", preferPeerOffload = true, allowCloud = true)
                .getOrThrow()
            assertEquals(listOf(uri.toString()), backend.grantedUris)
            assertEquals("It is a golden retriever on a lawn.", localAnswer.text)
            assertTrue(localAnswer.offloaded)
            assertEquals("Galaxy Tab", localAnswer.peerName)

            // When both has_api_keys and allow_photos_files_cloud are true, allowCloud uses cloud Gemini.
            backend.callHandler = { method, _, _ ->
                when (method) {
                    SystemIntelligenceClient.METHOD_AI_CONFIG_STATUS -> mapOf(
                        "has_api_keys" to true,
                        "allow_photos_files_cloud" to true,
                    )
                    SystemIntelligenceClient.METHOD_RUN_CLOUD_GEMINI -> mapOf(
                        "ok" to true,
                        "reply" to "Cloud answer",
                        "model_id" to "gemini-2.5-flash",
                    )
                    else -> null
                }
            }
            val cloudAnswer = clientWith(backend)
                .askAboutPhoto(uri, "Summarize this scene", allowCloud = true)
                .getOrThrow()
            assertEquals("Cloud answer", cloudAnswer.text)
            assertEquals("gemini-2.5-flash", cloudAnswer.modelName)
            assertFalse(cloudAnswer.offloaded)
        }

    // ── Option A People & JSON Sync helper tests ──

    @Test
    fun `SiPerson maps cleanly to PersonEntity and People mutations forward exact parameters`() =
        runBlocking {
            val person = SiPerson(
                id = 5L,
                name = "Alice",
                isNamed = true,
                relationship = "Sister",
                isHidden = false,
                photoCount = 42,
                distinctDays = 14,
                avatarUri = SystemIntelligenceClient.buildPersonAvatarUriString(5L),
                avatarScore = 0.94f,
            )
            val entity = person.toPersonEntity()
            assertEquals(5L, entity.id)
            assertEquals("Alice", entity.name)
            assertEquals(
                "content://com.nessuno6.systemintelligence.provider/person_avatar/5",
                entity.coverCropPath,
            )
            assertEquals(42, entity.faceCount)
            assertTrue(entity.isPromoted)
            assertFalse(entity.isHidden)

            val backend = FakeBackend().apply {
                callHandler = { method, _, extras ->
                    when (method) {
                        SystemIntelligenceClient.METHOD_RENAME_PERSON -> mapOf(
                            "ok" to true,
                            "person_id" to 9L, // e.g., auto-merged into existing person 9
                        )
                        SystemIntelligenceClient.METHOD_MERGE_PEOPLE -> mapOf(
                            "ok" to true,
                            "person_id" to extras["target_person_id"],
                        )
                        SystemIntelligenceClient.METHOD_SET_PERSON_HIDDEN -> mapOf("ok" to true)
                        else -> null
                    }
                }
            }
            val client = clientWith(backend)

            val renameRes = client.renamePerson(5L, "Alice", relationship = "Sister")
            assertTrue(renameRes.ok)
            assertEquals(9L, renameRes.personId)
            assertEquals("Sister", backend.callLog.last().third["relationship"])

            // Omitting relationship preserves existing value on SI backend (key absent from extras)
            val renameNoRel = client.renamePerson(5L, "Alice")
            assertTrue(renameNoRel.ok)
            assertFalse(backend.callLog.last().third.containsKey("relationship"))

            // Updating only relationship (blank name) is allowed
            val relOnly = client.renamePerson(5L, "", relationship = "Friend")
            assertTrue(relOnly.ok)
            assertEquals("Friend", backend.callLog.last().third["relationship"])

            val mergeRes = client.mergePeople(sourceId = 12L, targetId = 9L)
            assertTrue(mergeRes.ok)
            assertEquals(9L, mergeRes.personId)

            val hideRes = client.setPersonHidden(9L, hidden = true)
            assertTrue(hideRes.ok)
            assertEquals(9L, hideRes.personId)
        }

    @Test
    fun `inspectStatus preserves CONNECTED stats when timeout budget expires before optional calls`() =
        runBlocking {
            var clock = 10_000L
            val backend = FakeBackend().apply {
                statsHandler = {
                    clock += 3_500L // Exceeds 3s budget after stats completes
                    SiProviderBackend.StatsRow(
                        totalItems = 50,
                        embeddedItems = 40,
                        lastRunMs = 999L,
                        lastRunSummary = "OK",
                        modelSignature = "sig",
                        embeddingDim = 256,
                    )
                }
            }
            val client = SystemIntelligenceClient(
                backend = backend,
                ioDispatcher = Dispatchers.Unconfined,
                nowMs = { clock },
            )

            val status = client.inspectStatus(timeoutMs = 3_000L)
            assertEquals(SiConnectionState.CONNECTED, status.state)
            assertEquals(50, status.totalItems)
            assertTrue("Should skip optional calls once budget is exhausted", backend.callLog.isEmpty())
        }

    @Test
    fun `people sync JSON builds and parses round-trip and export falls back to cursor`() =
        runBlocking {
            val entries = listOf(
                SiPeopleSyncEntry(
                    name = "Alice",
                    isNamed = true,
                    relationship = "Sister",
                    isHidden = false,
                    photoCount = 18,
                    dim = 512,
                    descriptorB64 = "AAAA",
                ),
                SiPeopleSyncEntry(
                    name = "",
                    isNamed = false,
                    relationship = "",
                    isHidden = true,
                    photoCount = 3,
                ),
            )
            val json = SystemIntelligenceClient.buildPeopleSyncJson(entries, exportedAtMs = 123456L)
            val parsed = SystemIntelligenceClient.parsePeopleSyncJson(json)
            assertEquals(2, parsed.size)
            assertEquals("Alice", parsed[0].name)
            assertTrue(parsed[0].isNamed)
            assertEquals("Sister", parsed[0].relationship)
            assertEquals(512, parsed[0].dim)
            assertEquals("AAAA", parsed[0].descriptorB64)
            assertFalse(parsed[1].isNamed)
            assertTrue(parsed[1].isHidden)

            // Malformed JSON returns empty list safely
            assertTrue(SystemIntelligenceClient.parsePeopleSyncJson("{not valid json").isEmpty())

            // Export fallback when call() returns null
            val backend = FakeBackend().apply {
                callHandler = { method, _, _ ->
                    when (method) {
                        SystemIntelligenceClient.METHOD_IMPORT_PEOPLE_SYNC -> mapOf(
                            "received" to 2,
                            "matched" to 1,
                            "created" to 1,
                            "merged" to 0,
                        )
                        else -> null
                    }
                }
                peopleSyncFallbackHandler = { json }
            }
            val client = clientWith(backend)
            assertEquals(json, client.exportPeopleSyncJson())

            val importRes = client.importPeopleSyncJson(json)
            assertTrue(importRes.ok)
            assertEquals(2, importRes.received)
            assertEquals(1, importRes.matched)
            assertEquals(1, importRes.created)
            assertEquals(0, importRes.merged)
        }
}
