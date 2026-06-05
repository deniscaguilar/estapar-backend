package com.estapar.backend.infrastructure.controller

import com.estapar.backend.application.dto.WebhookEventDTO
import com.estapar.backend.application.dto.WebhookResponseDTO
import com.estapar.backend.application.service.VehicleService
import com.estapar.backend.domain.exception.GarageException
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.slf4j.LoggerFactory
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/webhook")
@Tag(name = "Webhook", description = "Receives vehicle entry/parked/exit events")
class WebhookController(
    private val vehicleService: VehicleService
) {
    private val log = LoggerFactory.getLogger(WebhookController::class.java)

    @PostMapping
    @Operation(summary = "Handle vehicle event", description = "Processes ENTRY, PARKED, or EXIT events")
    fun handleWebhook(@RequestBody @Valid event: WebhookEventDTO): ResponseEntity<WebhookResponseDTO> {
        log.info("Webhook received: event_type='${event.eventType}', plate='${event.licensePlate}'")
        return when (event.eventType.uppercase()) {
            "ENTRY" -> {
                val plate = event.licensePlate ?: throw GarageException("license_plate is required for ENTRY")
                val entryTime = event.entryTime ?: throw GarageException("entry_time is required for ENTRY")
                val sector = event.sector ?: throw GarageException("sector is required for ENTRY")
                vehicleService.handleEntry(plate, entryTime, sector)
                ResponseEntity.ok(WebhookResponseDTO(status = "OK"))
            }
            "PARKED" -> {
                val plate = event.licensePlate ?: throw GarageException("license_plate is required for PARKED")
                val lat = event.lat ?: throw GarageException("lat is required for PARKED")
                val lng = event.lng ?: throw GarageException("lng is required for PARKED")
                vehicleService.handleParked(plate, lat, lng)
                ResponseEntity.ok(WebhookResponseDTO(status = "OK"))
            }
            "EXIT" -> {
                val plate = event.licensePlate ?: throw GarageException("license_plate is required for EXIT")
                val exitTime = event.exitTime ?: throw GarageException("exit_time is required for EXIT")
                val amount = vehicleService.handleExit(plate, exitTime)
                ResponseEntity.ok(WebhookResponseDTO(status = "OK", amount = amount))
            }
            else -> {
                log.warn("Unknown event type: ${event.eventType}")
                ResponseEntity.badRequest().body(WebhookResponseDTO(status = "ERROR"))
            }
        }
    }
}
