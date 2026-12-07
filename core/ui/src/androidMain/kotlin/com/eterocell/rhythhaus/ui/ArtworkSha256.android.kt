package com.eterocell.rhythhaus.ui

import java.security.MessageDigest

internal actual fun artworkSha256(bytes: ByteArray): ByteArray =
    MessageDigest.getInstance("SHA-256").digest(bytes)
