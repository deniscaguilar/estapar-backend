package com.estapar.backend.application.dto

import com.fasterxml.jackson.annotation.JsonProperty
import jakarta.validation.constraints.NotBlank
import java.time.LocalDateTime

data class WebhookEventDTO(
    @field:NotBlank(message = "event_type is required")
    @JsonProperty("event_type")
    val eventType: String,

    @JsonProperty("license_plate")
    val licensePlate: String? = null,

    @JsonProperty("entry_time")
    val entryTime: LocalDateTime? = null,

    @JsonProperty("exit_time")
    val exitTime: LocalDateTime? = null,

    val lat: Double? = null,
    val lng: Double? = null,
    val sector: String? = null
)
