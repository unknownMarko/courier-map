package sk.couriermap.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

@Serializable
data class LoginRequest(val username: String, val password: String)

@Serializable
data class LoginResponse(@SerialName("admin_users_id") val adminUserId: Long? = null)

@Serializable
data class AdminUserDto(
    val email: String? = null,
    val name: String? = null,
    @SerialName("admin_roles_name") val roleName: String? = null,
    @SerialName("depots_name") val depotName: String? = null,
    val config: JsonElement? = null,
    @SerialName("modules_actions") val modulesActions: List<ModuleActionDto?>? = null,
)

@Serializable
data class ModuleActionDto(
    @SerialName("admin_modules_id") val moduleId: Long? = null,
    @SerialName("admin_modules_actions_code") val actionCode: Long? = null,
    val config: JsonElement? = null,
)

interface Api {
    @POST("api/auth/login")
    suspend fun login(@Body body: LoginRequest): Response<LoginResponse>

    @POST("api/auth/logout")
    suspend fun logout(): Response<Unit>

    @GET("api/admin-users/{id}")
    suspend fun adminUser(@Path("id") id: Long): Response<AdminUserDto>
}
