package com.xmusic.app

import android.net.Uri

data class Track(
    val id: String,
    val title: String,
    val artist: String = "ملف من جهازك",
    val uri: Uri
)
