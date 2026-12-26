package tz.mtanav.util

actual fun currentEpochMillis(): Long = kotlin.js.Date.now().toLong()
