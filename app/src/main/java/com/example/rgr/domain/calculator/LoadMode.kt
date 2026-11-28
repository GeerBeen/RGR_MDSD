package com.example.rgr.domain.calculator

enum class LoadMode(val displayName: String) {
    OFF("Вимкнено"),
    IDLE("Холостий хід"),
    ECO("Еко-режим"),
    NORMAL("Нормальний"),
    OVERLOAD("Перевантаження");

    companion object {
        fun fromString(value: String): LoadMode =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: NORMAL
    }
}
