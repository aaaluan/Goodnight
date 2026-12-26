package com.jinye.haomian.data.prefs

data class ReminderContent(
    val text: String = "",
    val audioPath: String? = null,
    val audioName: String? = null,
    val videoPath: String? = null,
    val videoName: String? = null,
)
