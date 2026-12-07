package sk.couriermap.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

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

    @GET("api/depots")
    suspend fun depots(): Response<JsonElement>

    @GET("api/transports")
    suspend fun transports(
        @Query("ride_start_at_from") from: String,
        @Query("ride_start_at_to") to: String,
        @Query("transports_types_id") types: String,
        @Query("origin_depots_id") depotId: Long?,
    ): Response<JsonElement>

    @GET("api/shipments")
    suspend fun shipments(
        @Query("transports_id") transportIds: String,
        @Query("load_details") details: String?,
    ): Response<JsonElement>

    @GET("api/addresses-geocodes")
    suspend fun geocodes(@Query("id") ids: String): Response<JsonElement>

    @GET("api/drivers-trackings")
    suspend fun trackings(
        @Query("drivers_id") driverId: Long,
        @Query("created_at_from") from: String,
        @Query("created_at_to") to: String,
    ): Response<JsonElement>

    @GET("api/shipments/{id}/status-log")
    suspend fun statusLog(
        @Path("id") shipmentId: Long,
        @Query("limit") limit: Int = 100,
        @Query("sort") sort: String = "created_at:desc",
    ): Response<JsonElement>
}
