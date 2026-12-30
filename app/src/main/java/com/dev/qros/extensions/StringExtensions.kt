package com.dev.qros.extensions

private const val NO_NAME_FOUND = "No Name Found"

fun String.extractUrl(): String {
    val urlAnchorPattern = Regex("URL:", RegexOption.IGNORE_CASE)
    val match = urlAnchorPattern.find(this)

    return if (match != null) {
        // handle MEBKM format
        // example -> MEBKM:TITLE:Google;URL:https://www.google.com;;
        this.substring(match.range.last + 1).trim(';')
    } else {
        this
    }
}

// TODO: this parser needs some work. Currently not parsing test payloads.
/**
 * Extracts the contact name from a given string.
 */
fun String.extractContact(): String {
    val trimmedPayload = this.trim()

    return when {
        // Handle a VCARD format
        trimmedPayload.startsWith("BEGIN:VCARD") -> {
            val line = trimmedPayload.lines().find { it.startsWith("N:", ignoreCase = true) }
                ?: return NO_NAME_FOUND

            val rawValue = line.substringAfter("N:").trim()
            if (rawValue.isBlank()) return NO_NAME_FOUND

            val parts = rawValue.split(";")
            val lastName = parts.getOrNull(0)?.trim() ?: ""
            val firstName = parts.getOrNull(1)?.trim() ?: ""

            val nameList = listOf(firstName, lastName).filter { it.isNotBlank() }
            if (nameList.isEmpty()) return NO_NAME_FOUND

            nameList.joinToString(" ")
        }

        // Handle a MECARD format
        trimmedPayload.startsWith("MECARD:") -> {
            val match = Regex("N:([^;]+)", RegexOption.IGNORE_CASE).find(trimmedPayload)
                ?: return NO_NAME_FOUND

            val rawValue = match.groups[1]?.value?.trim()
            if (rawValue.isNullOrBlank()) return NO_NAME_FOUND

            val parts = rawValue.split(",")
            val lastName = parts.getOrNull(0)?.trim() ?: ""
            val firstName = parts.getOrNull(1)?.trim() ?: ""

            val nameList = listOf(firstName, lastName).filter { it.isNotBlank() }
            if (nameList.isEmpty()) return NO_NAME_FOUND

            nameList.joinToString(" ")
        }

        else -> NO_NAME_FOUND
    }
}