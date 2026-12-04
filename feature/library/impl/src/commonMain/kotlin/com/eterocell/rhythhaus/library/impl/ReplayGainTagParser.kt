package com.eterocell.rhythhaus.library.impl

private val replayGainNumberPattern =
    Regex("[+-]?(?:[0-9]+(?:\\.[0-9]*)?|\\.[0-9]+)(?:[eE][+-]?[0-9]+)?")

internal fun parseReplayGainDb(value: String?): Double? {
    val trimmed = value?.trimReplayGain() ?: return null
    val number =
        if (trimmed.endsWith("dB", ignoreCase = true)) {
            trimmed.dropLast(2).trimReplayGain()
        } else {
            trimmed
        }
    return parseFiniteReplayGainNumber(number)
}

internal fun parseReplayGainPeak(value: String?): Double? =
    value
        ?.trimReplayGain()
        ?.let(::parseFiniteReplayGainNumber)
        ?.takeIf { it > 0.0 }

/**
 * Trims tag padding, including non-breaking and byte-order-mark characters that
 * taggers emit around ReplayGain values but that [Char.isWhitespace] rejects.
 */
private fun String.trimReplayGain(): String =
    trim { character ->
        character.isWhitespace() ||
            character == '\u00A0' ||
            character == '\u202F' ||
            character == '\uFEFF'
    }

private fun parseFiniteReplayGainNumber(value: String): Double? {
    if (!replayGainNumberPattern.matches(value)) return null
    return value.toDoubleOrNull()?.takeIf { it.isFinite() }
}
