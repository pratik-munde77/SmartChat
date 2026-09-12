package com.example.smartchat.ui.navigation

object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val CONVERSATIONS = "conversations"
    const val CONTACTS = "contacts"
    const val PROFILE = "profile"
    const val SETTINGS = "settings"
    const val SEARCH = "search"
    const val CHAT = "chat/{conversationId}/{title}"

    fun chat(conversationId: String, title: String): String {
        return "chat/${android.net.Uri.encode(conversationId)}/${android.net.Uri.encode(title.ifBlank { "Chat" })}"
    }
}
