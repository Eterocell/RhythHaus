package com.eterocell.rhythhaus.ui

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.refTo
import platform.CoreCrypto.CC_SHA256
import platform.CoreCrypto.CC_SHA256_DIGEST_LENGTH

@OptIn(ExperimentalForeignApi::class, ExperimentalUnsignedTypes::class)
internal actual fun artworkSha256(bytes: ByteArray): ByteArray =
    UByteArray(CC_SHA256_DIGEST_LENGTH)
        .also { digest ->
            CC_SHA256(
                if (bytes.isEmpty()) null else bytes.refTo(0),
                bytes.size.toUInt(),
                digest.refTo(0))
        }
        .asByteArray()
