package com.eterocell.rhythhaus.library

import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class PlatformFolderPickerDialogJvmTest {
    @Test
    fun folderDialogRestoresModeAndRejectsNestedDocumentDialog() {
        val key = "apple.awt.fileDialogForDirectories"
        val properties = Properties()
        assertFailsWith<IllegalStateException> {
            withDirectoryFileDialogMode(properties) {
                assertEquals("true", properties.getProperty(key))
                val nested =
                    assertFailsWith<IllegalStateException> {
                        withJvmFileDialogMode(false, properties) {}
                    }
                assertEquals(
                    "Another file dialog is already open", nested.message)
                assertEquals("true", properties.getProperty(key))
                error("dialog failed")
            }
        }
        assertNull(properties.getProperty(key))
        withJvmFileDialogMode(false, properties) {
            val nested =
                assertFailsWith<IllegalStateException> {
                    withDirectoryFileDialogMode(properties) {}
                }
            assertEquals("Another file dialog is already open", nested.message)
        }
    }
}
