package com.dsd.m1.util

import java.text.SimpleDateFormat
import java.util.*

object TimeUtil {
    private val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }

    private val displayFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)

    fun msToIso(tsMs: Long): String = isoFormat.format(Date(tsMs))

    fun msToTimeString(tsMs: Long): String = displayFormat.format(Date(tsMs))
}
