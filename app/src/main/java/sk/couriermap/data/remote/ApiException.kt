package sk.couriermap.data.remote

sealed class ApiException(message: String) : Exception(message) {
    class NotConfigured : ApiException("No API server is set")
    class Unavailable(val path: String) : ApiException("$path: unavailable")
    class Unauthorized(val path: String) : ApiException("$path: 401")
    class Forbidden(val path: String) : ApiException("$path: 403")
    class Http(val path: String, val status: Int, val detail: String?) : ApiException("$path: HTTP $status")
}
