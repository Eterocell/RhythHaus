package com.eterocell.rhythhaus.library

internal const val scanSummaryEncodingV1 = "scan-summary-v1:"
internal const val scanSummaryDetailLimit = 100

internal fun ScanChangeSummary.encodeScanSummary(): String = buildString {
    append(scanSummaryEncodingV1)
    appendLengthPrefixed(addedCount.toString())
    appendLengthPrefixed(modifiedCount.toString())
    appendLengthPrefixed(unchangedCount.toString())
    appendLengthPrefixed(missingCount.toString())
    appendDetails(addedDetails)
    appendDetails(modifiedDetails)
    appendDetails(missingDetails)
}

private fun StringBuilder.appendDetails(details: List<String>) {
    details.take(scanSummaryDetailLimit).let { boundedDetails ->
        appendLengthPrefixed(boundedDetails.size.toString())
        boundedDetails.forEach { appendLengthPrefixed(it) }
    }
}

private fun StringBuilder.appendLengthPrefixed(value: String) {
    append(value.length)
    append(':')
    append(value)
}

internal fun String.decodeScanSummary(): ScanChangeSummary? =
    if (startsWith(scanSummaryEncodingV1)) {
        decodeLengthPrefixedScanSummary()
    } else {
        decodeLegacyDelimitedScanSummary()
    }

private fun String.decodeLengthPrefixedScanSummary(): ScanChangeSummary? =
    runCatching {
        val decoder =
            LengthPrefixedSummaryDecoder(this, scanSummaryEncodingV1.length)
        ScanChangeSummary(
                addedCount = decoder.nextField().toInt(),
                modifiedCount = decoder.nextField().toInt(),
                unchangedCount = decoder.nextField().toInt(),
                missingCount = decoder.nextField().toInt(),
                addedDetails = decoder.nextDetails(),
                modifiedDetails = decoder.nextDetails(),
                missingDetails = decoder.nextDetails(),
            )
            .also { decoder.requireFinished() }
    }
    .getOrNull()

private fun String.decodeLegacyDelimitedScanSummary(): ScanChangeSummary? =
    runCatching {
        val fields = split('|', limit = 7)
        require(fields.size == 7)
        fun details(index: Int) =
            fields[index]
                .split("\u001f")
                .filter(String::isNotEmpty)
                .take(scanSummaryDetailLimit)
        ScanChangeSummary(
            fields[0].toInt(),
            fields[1].toInt(),
            fields[2].toInt(),
            fields[3].toInt(),
            details(4),
            details(5),
            details(6))
    }
    .getOrNull()

private class LengthPrefixedSummaryDecoder(
    private val encoded: String,
    private var offset: Int,
) {
    fun nextDetails(): List<String> {
        val count = nextField().toInt()
        require(count in 0..scanSummaryDetailLimit)
        return List(count) { nextField() }
    }

    fun nextField(): String {
        val delimiter = encoded.indexOf(':', offset)
        require(delimiter >= offset)
        val length = encoded.substring(offset, delimiter).toInt()
        require(length >= 0)
        val valueStart = delimiter + 1
        val valueEnd = valueStart + length
        require(valueEnd >= valueStart && valueEnd <= encoded.length)
        offset = valueEnd
        return encoded.substring(valueStart, valueEnd)
    }

    fun requireFinished() {
        require(offset == encoded.length)
    }
}

internal const val ARTWORK_CHUNK_SIZE_BYTES = 256 * 1024

/**
 * Returns the number of artwork chunks for the given byte length.
 *
 * @param byteLength the total artwork byte length.
 */
