package com.example.smartchat.domain.model

enum class MessageType {
    TEXT,
    IMAGE,
    VIDEO,
    AUDIO,
    DOCUMENT;

    companion object {
        fun from(value: String?): MessageType =
            entries.find { it.name == value } ?: TEXT
    }
}
