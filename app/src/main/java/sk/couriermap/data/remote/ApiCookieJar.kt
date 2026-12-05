package sk.couriermap.data.remote

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import sk.couriermap.data.session.SessionStore
import sk.couriermap.data.session.StoredCookie

class ApiCookieJar(private val store: SessionStore, scope: CoroutineScope) : CookieJar {
    private val lock = Any()
    private var cookies: MutableList<Cookie>? = null
    private val writes = Channel<List<Cookie>>(Channel.CONFLATED)

    init {
        scope.launch {
            writes.receiveAsFlow().collectLatest { list -> store.saveCookies(list.map { it.stored() }) }
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val now = System.currentTimeMillis()
        synchronized(lock) {
            val all = loaded()
            if (all.removeAll { it.expiresAt < now }) writes.trySend(all.toList())
            return all.filter { it.matches(url) }
        }
    }

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        val now = System.currentTimeMillis()
        synchronized(lock) {
            val all = loaded()
            for (cookie in cookies) {
                all.removeAll { it.name == cookie.name && it.domain == cookie.domain && it.path == cookie.path }
                if (cookie.expiresAt >= now) all.add(cookie)
            }
            writes.trySend(all.toList())
        }
    }

    fun clear() {
        synchronized(lock) { cookies = mutableListOf() }
        writes.trySend(emptyList())
    }

    private fun loaded(): MutableList<Cookie> =
        cookies ?: runBlocking { store.cookies() }.map { it.cookie() }.toMutableList().also { cookies = it }

    private fun Cookie.stored() = StoredCookie(
        name = name,
        value = value,
        expiresAt = expiresAt,
        domain = domain,
        path = path,
        secure = secure,
        httpOnly = httpOnly,
        hostOnly = hostOnly,
    )

    private fun StoredCookie.cookie(): Cookie = Cookie.Builder()
        .name(name)
        .value(value)
        .expiresAt(expiresAt)
        .path(path)
        .apply {
            if (hostOnly) hostOnlyDomain(domain) else domain(domain)
            if (secure) secure()
            if (httpOnly) httpOnly()
        }
        .build()
}
