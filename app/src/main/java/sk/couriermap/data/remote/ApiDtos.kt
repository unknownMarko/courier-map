package sk.couriermap.data.remote

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull

object LooseStringSerializer : KSerializer<String?> {
    override val descriptor = PrimitiveSerialDescriptor("LooseString", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): String? {
        val element = (decoder as JsonDecoder).decodeJsonElement()
        return (element as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content
    }

    @OptIn(ExperimentalSerializationApi::class)
    override fun serialize(encoder: Encoder, value: String?) {
        if (value == null) encoder.encodeNull() else encoder.encodeString(value)
    }
}

object LooseDoubleSerializer : KSerializer<Double?> {
    override val descriptor = PrimitiveSerialDescriptor("LooseDouble", PrimitiveKind.DOUBLE)

    override fun deserialize(decoder: Decoder): Double? {
        val element = (decoder as JsonDecoder).decodeJsonElement()
        val primitive = element as? JsonPrimitive ?: return null
        if (primitive is JsonNull) return null
        return primitive.doubleOrNull ?: primitive.content.trim().replace(',', '.').toDoubleOrNull()
    }

    @OptIn(ExperimentalSerializationApi::class)
    override fun serialize(encoder: Encoder, value: Double?) {
        if (value == null) encoder.encodeNull() else encoder.encodeDouble(value)
    }
}

object LooseBooleanSerializer : KSerializer<Boolean?> {
    override val descriptor = PrimitiveSerialDescriptor("LooseBoolean", PrimitiveKind.BOOLEAN)

    override fun deserialize(decoder: Decoder): Boolean? {
        val element = (decoder as JsonDecoder).decodeJsonElement()
        val primitive = element as? JsonPrimitive ?: return null
        if (primitive is JsonNull) return null
        return primitive.booleanOrNull ?: primitive.doubleOrNull?.let { it != 0.0 }
    }

    @OptIn(ExperimentalSerializationApi::class)
    override fun serialize(encoder: Encoder, value: Boolean?) {
        if (value == null) encoder.encodeNull() else encoder.encodeBoolean(value)
    }
}

typealias LooseString = @Serializable(LooseStringSerializer::class) String?
typealias LooseDouble = @Serializable(LooseDoubleSerializer::class) Double?
typealias LooseBoolean = @Serializable(LooseBooleanSerializer::class) Boolean?

@Serializable
data class DepotDto(
    val id: Long,
    val code: LooseString = null,
    val name: LooseString = null,
)

@Serializable
data class RunDto(
    val id: Long,
    val number: LooseString = null,
    @SerialName("transports_types_id") val typeId: Int,
    @SerialName("status_id") val statusId: Int = 0,
    @SerialName("drivers_id") val driverId: Long,
    @SerialName("drivers_name") val driverName: LooseString = null,
    val distance: LooseDouble = null,
    @SerialName("ride_start_at") val rideStartAt: String,
    @SerialName("ride_end_at") val rideEndAt: LooseString = null,
)

@Serializable
data class AddressDto(
    @SerialName("shipments_addresses_types_id") val typeId: Int,
    val name: LooseString = null,
    val address: LooseString = null,
    val city: LooseString = null,
    val zip: LooseString = null,
    val phone: LooseString = null,
    val email: LooseString = null,
    @SerialName("contact_name") val contactName: LooseString = null,
    val note: LooseString = null,
    @SerialName("addresses_geocodes_id") val geocodeId: Long? = null,
    @SerialName("status_id") val statusId: Int = 0,
)

@Serializable
data class PackageDto(
    val id: Long,
    val barcode: LooseString = null,
    @SerialName("packings_name") val packingName: LooseString = null,
    val weight: LooseDouble = null,
    val quantity: LooseDouble = null,
)

@Serializable
data class ShipmentDto(
    val id: Long,
    val number: LooseString = null,
    @SerialName("status_id") val statusId: Int = 0,
    @SerialName("status_updated_at") val statusUpdatedAt: LooseString = null,
    @SerialName("created_at") val createdAt: LooseString = null,
    @SerialName("is_top_customer") val isTopCustomer: LooseBoolean = null,
    @SerialName("shipments_status_name") val statusName: LooseString = null,
    @SerialName("shipments_status_reasons_name") val reasonName: LooseString = null,
    val addresses: List<AddressDto>? = null,
    val packages: List<PackageDto>? = null,
)

@Serializable
data class GeocodeDto(
    val id: Long,
    @SerialName("gps_lat") val lat: LooseDouble = null,
    @SerialName("gps_lng") val lng: LooseDouble = null,
    val type: LooseString = null,
    @SerialName("status_id") val statusId: Int = 0,
)

@Serializable
data class TrackingDto(
    val id: Long,
    @SerialName("gps_lat") val lat: LooseDouble = null,
    @SerialName("gps_lng") val lng: LooseDouble = null,
    @SerialName("created_at") val createdAt: String,
)

@Serializable
data class StatusLogDto(
    val id: Long,
    @SerialName("created_at") val createdAt: LooseString = null,
    @SerialName("shipments_status_name") val statusName: LooseString = null,
    @SerialName("shipments_status_reasons_name") val reasonName: LooseString = null,
    val note: LooseString = null,
    @SerialName("created_by_name") val createdByName: LooseString = null,
)
