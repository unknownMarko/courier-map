package sk.couriermap.model

import kotlinx.serialization.Serializable

@Serializable
data class Session(
    val userId: Long,
    val email: String,
    val name: String,
    val role: String?,
    val depot: String?,
    val depotId: Long?,
    val depotScoped: Boolean,
)

sealed interface SessionState {
    data object Loading : SessionState
    data object SignedOut : SessionState
    data class SignedIn(val session: Session) : SessionState
}
