package com.tokenmonitor.app.data

import com.tokenmonitor.app.data.model.DevicesResponse
import com.tokenmonitor.app.data.model.HealthResponse
import com.tokenmonitor.app.data.model.HistoryResponse
import com.tokenmonitor.app.data.model.ModelAliasesResponse
import com.tokenmonitor.app.data.model.SseStatsEvent
import com.tokenmonitor.app.data.model.ProjectRollup
import com.tokenmonitor.app.data.model.StatsResponse
import com.tokenmonitor.app.data.model.SubscriptionsResponse
import com.tokenmonitor.app.data.model.SubscriptionsWriteRequest
import com.tokenmonitor.app.data.model.SystemResponse
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.prepareRequest
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import io.ktor.utils.io.readUTF8Line
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class TokenMonitorApi(
    private val baseUrl: String,
    private val secret: String
) {
    private val httpClient = HttpClient {
        install(HttpTimeout) {
            socketTimeoutMillis = 45_000
        }
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                isLenient = true
                coerceInputValues = true
            })
        }
    }

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    private fun addAuth(builder: io.ktor.client.request.HttpRequestBuilder) {
        if (secret.isNotBlank()) {
            builder.header("Authorization", "Bearer $secret")
        }
    }

    suspend fun health(): Result<HealthResponse> = runCatching {
        httpClient.get("$baseUrl/api/health").let { response ->
            response.bodyAsText().let { json.decodeFromString<HealthResponse>(it) }
        }
    }

    suspend fun getStats(): Result<StatsResponse> = runCatching {
        httpClient.get("$baseUrl/api/stats") {
            addAuth(this)
        }.bodyAsText().let { json.decodeFromString<StatsResponse>(it) }
    }

    suspend fun getDevices(): Result<DevicesResponse> = runCatching {
        // Sessions are the bulk of a device record and the Devices page never
        // renders them; skip them so the payload stays small.
        httpClient.get("$baseUrl/api/devices?sessions=0") {
            addAuth(this)
        }.bodyAsText().let { json.decodeFromString<DevicesResponse>(it) }
    }

    suspend fun getSystem(): Result<SystemResponse> = runCatching {
        httpClient.get("$baseUrl/api/system") {
            addAuth(this)
        }.bodyAsText().let { json.decodeFromString<SystemResponse>(it) }
    }

    suspend fun getAllTimeProjects(deviceId: String): Result<Map<String, ProjectRollup>> = runCatching {
        val encodedId = java.net.URLEncoder.encode(deviceId, "UTF-8")
        val indexText = httpClient.get("$baseUrl/api/all-time-projects?deviceId=$encodedId") {
            addAuth(this)
        }.bodyAsText()
        val index = json.parseToJsonElement(indexText).jsonObject
        val revision = index["revision"]?.jsonPrimitive?.contentOrNull
            ?: throw IllegalStateException("missing projects revision")
        val pageCount = index["pageCount"]?.jsonPrimitive?.intOrNull ?: 0
        val encodedRevision = java.net.URLEncoder.encode(revision, "UTF-8")
        val projects = mutableMapOf<String, ProjectRollup>()
        for (page in 0 until pageCount) {
            val pageText = httpClient.get(
                "$baseUrl/api/all-time-projects?deviceId=$encodedId&revision=$encodedRevision&page=$page"
            ) { addAuth(this) }.bodyAsText()
            val rows = json.parseToJsonElement(pageText).jsonObject["rows"]?.jsonArray ?: continue
            rows.forEach { row ->
                val pair = row.jsonArray
                val key = pair.getOrNull(0)?.jsonPrimitive?.contentOrNull ?: return@forEach
                val value = pair.getOrNull(1) ?: return@forEach
                projects[key] = json.decodeFromJsonElement(ProjectRollup.serializer(), value)
            }
        }
        projects
    }

    suspend fun getHistory(): Result<HistoryResponse> = runCatching {
        httpClient.get("$baseUrl/api/history") {
            addAuth(this)
        }.bodyAsText().let { json.decodeFromString<HistoryResponse>(it) }
    }

    suspend fun getModelAliases(): Result<ModelAliasesResponse> = runCatching {
        httpClient.get("$baseUrl/api/sync/settings/modelAliases") {
            addAuth(this)
        }.bodyAsText().let { json.decodeFromString<ModelAliasesResponse>(it) }
    }

    suspend fun getSubscriptions(): Result<SubscriptionsResponse> = runCatching {
        httpClient.get("$baseUrl/api/subscriptions") {
            addAuth(this)
        }.bodyAsText().let { json.decodeFromString<SubscriptionsResponse>(it) }
    }

    suspend fun putSubscriptions(request: SubscriptionsWriteRequest): Result<SubscriptionsResponse> = runCatching {
        // Current Hubs refuse the v1 write route (HTTP 426) because a v1 writer
        // would strip v2 fields it does not know about. Older Hubs only know
        // the v1 route and answer 404 to v2, so fall back there.
        var response = httpClient.put("$baseUrl/api/v2/subscriptions") {
            addAuth(this)
            contentType(ContentType.Application.Json)
            setBody(request)
        }
        if (response.status.value == 404) {
            response = httpClient.put("$baseUrl/api/subscriptions") {
                addAuth(this)
                contentType(ContentType.Application.Json)
                setBody(request)
            }
        }
        val text = response.bodyAsText()
        if (response.status.value == 409) throw SubscriptionConflictException()
        if (response.status.value !in 200..299) {
            throw IllegalStateException("HTTP ${response.status.value}: ${text.take(200)}")
        }
        json.decodeFromString<SubscriptionsResponse>(text)
    }

    suspend fun deleteDevice(deviceId: String): Result<Unit> = runCatching {
        httpClient.delete("$baseUrl/api/devices/${java.net.URLEncoder.encode(deviceId, "UTF-8")}") {
            addAuth(this)
        }
    }

    fun statsStream(): Flow<SseStatsEvent> = flow {
        try {
            // HttpClient.get() saves the whole response body (HttpStatement
            // execute()), which never completes for an endless SSE stream.
            // prepareRequest + the streaming execute() keeps the body live.
            httpClient.prepareRequest("$baseUrl/api/stats/stream") {
                method = HttpMethod.Get
                addAuth(this)
                // v4 adds revisioned RFC 6902 delta frames on top of freshness
                // frames. Older hubs ignore the header and keep sending complete
                // stats frames, which the client still accepts.
                header("x-token-monitor-stream", "4")
                header("Accept", "text/event-stream")
            }.execute { response ->
                val channel = response.bodyAsChannel()
                var eventType = ""
                var baseline: JsonObject? = null
                var currentRevision: Int? = null
                var chainBroken = false
                while (!channel.isClosedForRead && !chainBroken) {
                    val line = channel.readUTF8Line() ?: break
                    when {
                        line.startsWith("event: ") -> eventType = line.removePrefix("event: ").trim()
                        line.startsWith("data: ") -> {
                            val data = line.removePrefix("data: ")
                            val root = try {
                                json.parseToJsonElement(data).jsonObject
                            } catch (_: Exception) {
                                null
                            } ?: continue
                            val type = root["type"]?.jsonPrimitive?.contentOrNull
                                ?.takeIf { it.isNotBlank() } ?: eventType
                            when (type) {
                                "delta" -> {
                                    val base = root["baseRevision"]?.jsonPrimitive?.intOrNull
                                    val next = root["revision"]?.jsonPrimitive?.intOrNull
                                    val patch = root["patch"] as? JsonArray
                                    val current = baseline
                                    if (current == null || patch == null || base == null || next == null ||
                                        currentRevision == null || base != currentRevision ||
                                        next != currentRevision + 1
                                    ) {
                                        // An out-of-order or unbaselined delta cannot be
                                        // applied; end the stream so the caller reconnects
                                        // and receives a fresh snapshot.
                                        chainBroken = true
                                    } else {
                                        val patched = applyJsonPatch(current, patch)
                                        val stats = patched?.let {
                                            try {
                                                json.decodeFromJsonElement(StatsResponse.serializer(), it)
                                            } catch (_: Exception) {
                                                null
                                            }
                                        }
                                        if (patched == null || stats == null) {
                                            chainBroken = true
                                        } else {
                                            baseline = patched
                                            currentRevision = next
                                            emit(
                                                SseStatsEvent(
                                                    type = "stats",
                                                    reason = root["reason"]?.jsonPrimitive?.contentOrNull ?: "",
                                                    stats = stats,
                                                    at = root["at"]?.jsonPrimitive?.contentOrNull
                                                )
                                            )
                                        }
                                    }
                                }
                                "freshness" -> {
                                    val base = root["baseRevision"]?.jsonPrimitive?.intOrNull
                                    val next = root["revision"]?.jsonPrimitive?.intOrNull
                                    if (base != null && next != null) {
                                        if (currentRevision == null || base != currentRevision ||
                                            next != currentRevision + 1
                                        ) {
                                            chainBroken = true
                                        } else {
                                            currentRevision = next
                                        }
                                    }
                                    if (!chainBroken) {
                                        try {
                                            val event = json.decodeFromJsonElement(SseStatsEvent.serializer(), root)
                                            emit(
                                                if (event.type.isBlank()) event.copy(type = "freshness")
                                                else event
                                            )
                                        } catch (_: Exception) {
                                        }
                                    }
                                }
                                else -> {
                                    val revision = root["revision"]?.jsonPrimitive?.intOrNull
                                    val statsElement = root["stats"] as? JsonObject
                                    if (statsElement != null) {
                                        baseline = statsElement
                                        currentRevision = revision
                                    }
                                    try {
                                        val event = json.decodeFromJsonElement(SseStatsEvent.serializer(), root)
                                        emit(if (event.type.isBlank()) event.copy(type = type) else event)
                                    } catch (_: Exception) {
                                    }
                                }
                            }
                        }
                        line.isBlank() -> eventType = ""
                    }
                }
            }
        } catch (_: Exception) {
            // Stream ended or connection error; the caller reconnects.
        }
    }

    fun close() {
        httpClient.close()
    }
}

class SubscriptionConflictException : IllegalStateException("stale_write")
