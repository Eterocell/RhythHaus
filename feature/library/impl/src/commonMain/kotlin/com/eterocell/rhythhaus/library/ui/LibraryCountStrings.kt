package com.eterocell.rhythhaus.library.ui

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.pluralStringResource
import rhythhaus.feature.library.generated.resources.Res
import rhythhaus.feature.library.generated.resources.album_count
import rhythhaus.feature.library.generated.resources.file_count
import rhythhaus.feature.library.generated.resources.folder_count
import rhythhaus.feature.library.generated.resources.track_count_format

@Composable
internal fun trackCountString(count: Int): String =
    pluralStringResource(Res.plurals.track_count_format, count, count)

@Composable
internal fun albumCountString(count: Int): String =
    pluralStringResource(Res.plurals.album_count, count, count)

@Composable
internal fun folderCountString(count: Int): String =
    pluralStringResource(Res.plurals.folder_count, count, count)

@Composable
internal fun fileCountString(count: Int): String =
    pluralStringResource(Res.plurals.file_count, count, count)
