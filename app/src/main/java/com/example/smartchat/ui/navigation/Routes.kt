package com.example.smartchat.ui.navigation

object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val CONVERSATIONS = "conversations"
    const val CHAT = "chat/{conversationId}/{title}"

    fun chat(conversationId: String, title: String): String {
        val encodedTitle = title.replace("/", "_")
        return "chat/$conversationId/$encodedTitle"
    }
}
