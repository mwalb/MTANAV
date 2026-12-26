package tz.mtanav.util

private fun jsDateNow(): Double = js("Date.now()")

actual fun currentEpochMillis(): Long = jsDateNow().toLong()
