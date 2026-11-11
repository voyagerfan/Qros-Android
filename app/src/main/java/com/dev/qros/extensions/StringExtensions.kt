package com.dev.qros.extensions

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
        // handle a VCARD format
        trimmedPayload.startsWith("BEGIN:VCARD") -> {
            val line = trimmedPayload.lines().find { it.startsWith("N:", ignoreCase = true) }
            line?.substringAfter("N:")?.replace(";", " ")?.trim() ?: ""
        }
        // handle a MECARD format
        trimmedPayload.startsWith("MECARD:") -> {
            val match = Regex("N:([^;]+)", RegexOption.IGNORE_CASE).find(trimmedPayload)
            match?.groups?.get(1)?.value?.replace(",", " ")?.trim() ?: ""
        }
        else -> ""
    }
}