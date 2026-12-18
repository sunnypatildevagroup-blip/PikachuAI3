package com.pikachuai.api

import com.google.gson.annotations.SerializedName

// Request models
data class ChatCompletionRequest(
    val messages: List<ChatMessage>,
    @SerializedName("model") val model: String? = null,
    @SerializedName("temperature") val temperature: Float = 0.7f,
    @SerializedName("max_tokens") val maxTokens: Int? = null,
    @SerializedName("top_p") val topP: Float = 1.0f,
    @SerializedName("stream") val stream: Boolean = false,
    @SerializedName("stop") val stop: List<String>? = null
)

data class ChatMessage(
    val role: String,
    val content: String
)

// Response models (non-streaming)
data class ChatCompletionResponse(
    val id: String,
    val object: String,
    val created: Long,
    val model: String,
    val choices: List<ChatChoice>,
    val usage: Usage?
)

data class ChatChoice(
    val index: Int,
    val message: ChatMessage,
    @SerializedName("finish_reason") val finishReason: String?
)

data class Usage(
    @SerializedName("prompt_tokens") val promptTokens: Int,
    @SerializedName("completion_tokens") val completionTokens: Int,
    @SerializedName("total_tokens") val totalTokens: Int
)

// Streaming models (SSE)
data class ChatCompletionChunk(
    val id: String,
    val object: String,
    val created: Long,
    val model: String,
    val choices: List<ChunkChoice>
)

data class ChunkChoice(
    val index: Int,
    val delta: Delta,
    @SerializedName("finish_reason") val finishReason: String?
)

data class Delta(
    val role: String? = null,
    val content: String? = null
)

// Error response
data class ApiErrorResponse(
    val error: ApiError
)

data class ApiError(
    val message: String,
    val type: String?,
    @SerializedName("param") val param: String?,
    val code: String?
)

// Models list
data class ModelsResponse(
    val object: String,
    val data: List<ModelInfo>
)

data class ModelInfo(
    val id: String,
    val object: String,
    @SerializedName("created") val created: Long,
    val owned_by: String
)
