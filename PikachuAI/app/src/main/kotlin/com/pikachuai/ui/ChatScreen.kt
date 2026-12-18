package com.pikachuai.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.vectordrawable.vectorImageResource
import com.pikachuai.api.ChatMessage
import com.pikachuai.api.ChatCompletionRequest
import com.pikachuai.api.FreeLLMApiClient
import com.pikachuai.app.BuildConfig
import com.pikachuai.app.Message
import com.pikachuai.app.R
import com.pikachuai.app.ui.theme.MessageReceivedColor
import com.pikachuai.app.ui.theme.MessageSentColor
import com.pikachuai.app.ui.theme.PikachuYellowDark
import androidx.compose.material3.IconButton
import androidx.compose.material3.ProgressIndicatorDefaults
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private val welcomeMessage = "Pika pika! Main hoon Pikachu AI. Kaise madad kar sakta hoon?"
private val typingIndicator = "Pikachu soch raha hai..."
private val errorPrefix = "Arre! Error aaya: "
private val noApiKeyMessage = "API key nahi mila. local.properties mein freellmApiKey set karo."
private val sendFailedMessage = "Message bhejne mein dikkat aayi. Phir se try karo."

@Composable
fun PikachuAIApp() {
    var messageText by remember { mutableStateOf("") }
    var messages by remember { mutableStateOf(listOf<Message>()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val scope = remember { CoroutineScope(Dispatchers.Main) }

    val apiKey = BuildConfig.FREELLM_API_KEY
    val baseUrl = BuildConfig.FREELLM_BASE_URL
    val hasValidApiKey = apiKey.isNotBlank() && apiKey != "your_api_key_here"

    val apiClient = remember {
        if (hasValidApiKey) {
            FreeLLMApiClient(apiKey, baseUrl)
        } else null
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "PikachuAI", style = PikachuTitle) },
                colors = TopAppBarDefaults.mediumTopAppBarColors(
                    containerColor = PikachuYellowDark
                ),
                actions = {
                    if (!hasValidApiKey) {
                        IconButton(onClick = { /* Could open settings */ }) {
                            Icon(
                                imageVector = androidx.compose.material.icons.Icons.Filled.Settings,
                                contentDescription = "Settings",
                                tint = Color.White
                            )
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Show error banner if any
            errorMessage?.let { error ->
                ErrorBanner(message = error, onDismiss = { errorMessage = null })
            }

            // Welcome message from Pikachu AI
            if (messages.isEmpty() && !isLoading) {
                MessageBubble(
                    text = welcomeMessage,
                    isSentByUser = false
                )
            }

            // Show API key warning if not configured
            if (!hasValidApiKey && messages.isEmpty()) {
                ApiKeyWarningBanner()
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                reverseLayout = false
            ) {
                items(items = messages, key = { it.timestamp.toString() }) { message ->
                    AlignedMessage(message = message)
                }

                // Show typing indicator while loading
                if (isLoading) {
                    item(key = "typing") {
                        TypingIndicator()
                    }
                }
            }

            RowInput(
                messageText = messageText,
                onTextChange = { messageText = it },
                onSend = {
                    if (messageText.isNotBlank() && !isLoading) {
                        sendMessage(
                            messageText.trim(),
                            apiClient,
                            scope,
                            messages,
                            ::setMessages,
                            ::setMessageText,
                            ::setIsLoading,
                            ::setErrorMessage
                        )
                        messageText = ""
                    }
                },
                isLoading = isLoading,
                enabled = hasValidApiKey
            )
        }
    }
}

// Updated to use by reference
private fun sendMessage(
    text: String,
    apiClient: FreeLLMApiClient?,
    scope: CoroutineScope,
    currentMessages: List<Message>,
    setMessages: (List<Message>) -> Unit,
    setMessageText: (String) -> Unit,
    setIsLoading: (Boolean) -> Unit,
    setErrorMessage: (String?) -> Unit
) {
    if (apiClient == null) {
        setErrorMessage(noApiKeyMessage)
        return
    }

    val userMsg = Message(text, isSentByUser = true)
    val newMessages = currentMessages + userMsg
    setMessages(newMessages)
    setIsLoading(true)
    setErrorMessage(null)

    // Build conversation history for API
    val apiMessages = buildApiMessages(newMessages)

    val request = ChatCompletionRequest(
        messages = apiMessages,
        temperature = 0.7f,
        maxTokens = 2048,
        stream = true
    )

    scope.launch {
        val channel = apiClient.streamChatCompletion(request)
        var fullResponse = ""

        try {
            for (result in channel) {
                when (result) {
                    is FreeLLMApiClient.Result.Success -> {
                        val chunk = result.value
                        val delta = chunk.choices.firstOrNull()?.delta?.content ?: ""
                        if (delta.isNotEmpty()) {
                            fullResponse += delta
                            // Update the last message (AI response) with streaming content
                            val aiMsg = Message(fullResponse, isSentByUser = false)
                            val updatedMessages = newMessages.dropLast(1) + aiMsg
                            setMessages(updatedMessages)
                        }
                        if (chunk.choices.firstOrNull()?.finishReason != null) {
                            // Stream complete
                            break
                        }
                    }
                    is FreeLLMApiClient.Result.Failure -> {
                        throw result.exception
                    }
                }
            }
        } catch (e: Exception) {
            setErrorMessage("$errorPrefix${e.message}")
            // Replace the streaming message with error or remove it
            if (fullResponse.isEmpty()) {
                setMessages(newMessages) // Remove the empty AI message
            } else {
                val aiMsg = Message(fullResponse + "\n\n(Error: ${e.message})", isSentByUser = false)
                setMessages(newMessages.dropLast(1) + aiMsg)
            }
        } finally {
            setIsLoading(false)
        }
    }
}

private fun buildApiMessages(messages: List<Message>): List<ChatMessage> {
    return messages.map { msg ->
        ChatMessage(
            role = if (msg.isSentByUser) "user" else "assistant",
            content = msg.text
        )
    }
}

@Composable
private fun AlignedMessage(message: Message) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isSentByUser) {
            Arrangement.End
        } else {
            Arrangement.Start
        }
    ) {
        if (!message.isSentByUser) {
            PikachuAvatar()
        }

        MessageBubble(
            text = message.text,
            isSentByUser = message.isSentByUser,
            modifier = Modifier
                .padding(
                    start = if (message.isSentByUser) 64.dp else 16.dp,
                    end = if (message.isSentByUser) 16.dp else 64.dp
                )
        )

        if (message.isSentByUser) {
            PikachuAvatar()
        }
    }
}

@Composable
private fun PikachuAvatar() {
    Icon(
        imageVector = vectorImageResource(id = R.drawable.ic_pikachu),
        contentDescription = "Pikachu",
        modifier = size(24.dp, 24.dp)
    )
}

@Composable
private fun MessageBubble(
    text: String,
    isSentByUser: Boolean,
    modifier: Modifier = Modifier
) {
    val bubbleColor = if (isSentByUser) MessageSentColor else MessageReceivedColor
    Card(
        shape = RoundedCornerShape(12.dp),
        containerColor = bubbleColor,
        modifier = modifier.clip(RoundedCornerShape(12.dp))
    ) {
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = text,
                style = PikachuBody,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun TypingIndicator() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 64.dp),
        horizontalArrangement = Arrangement.Start
    ) {
        PikachuAvatar()
        Card(
            shape = RoundedCornerShape(12.dp),
            containerColor = MessageReceivedColor,
            modifier = Modifier.padding(start = 8.dp)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(
                    modifier = size(16.dp, 16.dp),
                    color = PikachuYellowDark,
                    strokeWidth = 2.dp
                )
                Text(
                    text = typingIndicator,
                    style = PikachuBody.copy(fontWeight = FontWeight.Normal),
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun ErrorBanner(message: String, onDismiss: () -> Unit) {
    Card(
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = Color(0xFFFFEBEE) // Light red
        ),
        modifier = Modifier.fillMaxWidth().padding(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = message,
                style = PikachuBody.copy(color = Color(0xFFC62828)),
                modifier = Modifier.weight(1f)
            )
            androidx.compose.material3.TextButton(onClick = onDismiss) {
                Text("Dismiss", style = PikachuBody)
            }
        }
    }
}

@Composable
private fun ApiKeyWarningBanner() {
    Card(
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = Color(0xFFFFF8E1) // Light amber
        ),
        modifier = Modifier.fillMaxWidth().padding(16.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "⚙️ API Key Required",
                style = PikachuBody.copy(fontWeight = FontWeight.Bold, color = Color(0xFFF57F17))
            )
            Text(
                text = "FreeLLMAPI se connect karne ke liye local.properties mein freellmApiKey add karo. Example dekhne ke liye local.properties.example check karo.",
                style = PikachuBody.copy(color = Color(0xFFF57F17)),
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun RowInput(
    messageText: String,
    onTextChange: (String) -> Unit,
    onSend: () -> Unit,
    isLoading: Boolean,
    enabled: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextField(
            value = messageText,
            onValueChange = onTextChange,
            placeholder = { Text("Type a message...", style = PikachuBody.copy(color = Color.Gray)) },
            singleLine = false,
            maxLines = 4,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
                .clip(RoundedCornerShape(24.dp)),
            colors = androidx.compose.material3.TextFieldDefaults.textFieldColors(
                backgroundColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedContainerColor = Color.White
            ),
            enabled = enabled && !isLoading
        )

        Button(
            onClick = onSend,
            enabled = enabled && !isLoading && messageText.isNotBlank(),
            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                containerColor = if (enabled && !isLoading) PikachuYellowDark else Color.LightGray,
                contentColor = if (enabled && !isLoading) Color.Black else Color.Gray
            )
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = size(20.dp, 20.dp),
                    color = Color.Black,
                    strokeWidth = 2.dp
                )
            } else {
                Text("Send", style = PikachuBody)
            }
        }
    }
}
