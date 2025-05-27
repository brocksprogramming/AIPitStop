package com.aipitstop.aipitstop

data class ChatGPTRequest(
    val model: String = "gpt-3.5-turbo",
    val messages: List<Message>,
    val temperature: Double? = null,
    val n: Int? = null,
    val stop: List<String>? = null,
    // Add other optional parameters as needed
)

data class Message(
    val role: String,
    val content: String
)