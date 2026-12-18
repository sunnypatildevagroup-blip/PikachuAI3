package com.pikachuai.api

import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonSyntaxException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.ResponseBody
import okhttp3.logging.HttpLoggingInterceptor
import okhttp3.sse.EventSource
import okhttp3.sse.EventSourceListener
import okhttp3.sse.EventSources
import java.util.concurrent.TimeUnit

class FreeLLMApiClient(
    private val apiKey: String,
    private val baseUrl: String = "https://api.freellmapi.com/v1",
    private val okHttpClient: OkHttpClient? = null
) {

    private val TAG = "FreeLLMApiClient"
    private val gson = Gson()
    private val client = okHttpClient ?: buildDefaultClient()

    private fun buildDefaultClient(): OkHttpClient {
        val logging = HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BASIC)
        return OkHttpClient.Builder()
            .addInterceptor(logging)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    /**
     * Send chat completion request with streaming (SSE)
     * Returns a ReceiveChannel that emits ChatCompletionChunk or throws on error
     */
    fun streamChatCompletion(
        request: ChatCompletionRequest,
        scope: CoroutineScope = CoroutineScope(Dispatchers.IO)
    ): ReceiveChannel<Result<ChatCompletionChunk>> {
        val channel = Channel<Result<ChatCompletionChunk>>()

        scope.launch {
            val streamingRequest = request.copy(stream = true)
            val json = gson.toJson(streamingRequest)
            val requestBody = json.toRequestBody("application/json".toMediaType())

            val httpRequest = Request.Builder()
                .url("$baseUrl/chat/completions")
                .header("Authorization", "Bearer $apiKey")
                .header("Content-Type", "application/json")
                .post(requestBody)
                .build()

            val eventSource = EventSources.createFactory(client).newEventSource(httpRequest, object : EventSourceListener {
                override fun onOpen(eventSource: EventSource, response: okhttp3.Response) {
                    if (!response.isSuccessful) {
                        val errorBody = response.body?.string() ?: "Unknown error"
                        channel.trySend(Result.failure(ApiException("HTTP ${response.code}: $errorBody")))
                        eventSource.cancel()
                        channel.close()
                    }
                }

                override fun onEvent(
                    eventSource: EventSource,
                    id: String?,
                    type: String?,
                    data: String
                ) {
                    if (data == "[DONE]") {
                        channel.close()
                        return
                    }

                    try {
                        val chunk = gson.fromJson(data, ChatCompletionChunk::class.java)
                        channel.trySend(Result.success(chunk))
                    } catch (e: JsonSyntaxException) {
                        Log.w(TAG, "Failed to parse SSE chunk: $data", e)
                    }
                }

                override fun onFailure(eventSource: EventSource, t: Throwable, response: okhttp3.Response?) {
                    val error = response?.let { "HTTP ${it.code}: ${it.body?.string()}" } ?: t.message ?: "Unknown error"
                    channel.trySend(Result.failure(ApiException(error)))
                    channel.close()
                }

                override fun onClosed(eventSource: EventSource) {
                    if (channel.isClosedForSend) return
                    channel.close()
                }
            })
        }

        return channel
    }

    /**
     * Send chat completion request without streaming
     */
    suspend fun chatCompletion(request: ChatCompletionRequest): Result<ChatCompletionResponse> = kotlinx.coroutines.withContext(Dispatchers.IO) {
        val json = gson.toJson(request)
        val requestBody = json.toRequestBody("application/json".toMediaType())

        val httpRequest = Request.Builder()
            .url("$baseUrl/chat/completions")
            .header("Authorization", "Bearer $apiKey")
            .header("Content-Type", "application/json")
            .post(requestBody)
            .build()

        client.newCall(httpRequest).execute().use { response ->
            val body = response.body?.string() ?: ""
            if (response.isSuccessful) {
                try {
                    val result = gson.fromJson(body, ChatCompletionResponse::class.java)
                    Result.success(result)
                } catch (e: JsonSyntaxException) {
                    Result.failure(ApiException("Failed to parse response: ${e.message}"))
                }
            } else {
                try {
                    val error = gson.fromJson(body, ApiErrorResponse::class.java)
                    Result.failure(ApiException(error.error.message))
                } catch (_: JsonSyntaxException) {
                    Result.failure(ApiException("HTTP ${response.code}: $body"))
                }
            }
        }
    }

    /**
     * Fetch available models
     */
    suspend fun getModels(): Result<ModelsResponse> = kotlinx.coroutines.withContext(Dispatchers.IO) {
        val httpRequest = Request.Builder()
            .url("$baseUrl/models")
            .header("Authorization", "Bearer $apiKey")
            .get()
            .build()

        client.newCall(httpRequest).execute().use { response ->
            val body = response.body?.string() ?: ""
            if (response.isSuccessful) {
                try {
                    val result = gson.fromJson(body, ModelsResponse::class.java)
                    Result.success(result)
                } catch (e: JsonSyntaxException) {
                    Result.failure(ApiException("Failed to parse models: ${e.message}"))
                }
            } else {
                try {
                    val error = gson.fromJson(body, ApiErrorResponse::class.java)
                    Result.failure(ApiException(error.error.message))
                } catch (_: JsonSyntaxException) {
                    Result.failure(ApiException("HTTP ${response.code}: $body"))
                }
            }
        }
    }

    class ApiException(message: String) : Exception(message)

    sealed class Result<out T> {
        data class Success<out T>(val value: T) : Result<T>()
        data class Failure(val exception: Throwable) : Result<Nothing>()

        companion object {
            fun <T> success(value: T): Result<T> = Success(value)
            fun <T> failure(exception: Throwable): Result<T> = Failure(exception)
        }

        fun isSuccess(): Boolean = this is Success<*>
        fun isFailure(): Boolean = this is Failure
        fun getOrNull(): T? = if (this is Success) value else null
        fun getOrThrow(): T = if (this is Success) value else throw this.exception
    }
}
