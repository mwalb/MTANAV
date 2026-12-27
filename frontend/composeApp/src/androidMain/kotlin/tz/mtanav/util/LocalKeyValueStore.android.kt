package tz.mtanav.util

import java.util.concurrent.ConcurrentHashMap

actual object LocalKeyValueStore {
    private val store = ConcurrentHashMap<String, String>()

    actual fun getString(key: String): String? = store[key]

    actual fun putString(key: String, value: String?) {
        if (value == null) store.remove(key) else store[key] = value
    }
}
