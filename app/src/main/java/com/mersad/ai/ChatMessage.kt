package com.mersad.ai

data class ChatMessage(
    val id: Long = System.currentTimeMillis(),
    val role: String,
    val text: String,
    val createdAt: Long = System.currentTimeMillis()
)
