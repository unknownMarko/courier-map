package sk.couriermap.data.dispatch

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class TtlCache<K, V>(private val limit: Int = 200) {
    private class Entry<V>(val value: V, val at: Long, val ttl: Long)

    private val entries = LinkedHashMap<K, Entry<V>>()
    private val mutex = Mutex()

    suspend fun get(key: K, force: Boolean = false, ttlOf: (V) -> Long, load: suspend () -> V): V {
        if (!force) {
            mutex.withLock {
                entries[key]?.let { if (System.currentTimeMillis() - it.at < it.ttl) return it.value }
            }
        }
        val value = load()
        mutex.withLock {
            entries.remove(key)
            entries[key] = Entry(value, System.currentTimeMillis(), ttlOf(value))
            if (entries.size > limit) entries.remove(entries.keys.first())
        }
        return value
    }

    suspend fun peek(key: K): V? = mutex.withLock { entries[key]?.value }

    suspend fun clear() = mutex.withLock { entries.clear() }

    companion object {
        const val FOREVER = Long.MAX_VALUE
    }
}
