package tz.mtanav.util

expect object LocalKeyValueStore {
    fun getString(key: String): String?
    fun putString(key: String, value: String?)
}
