package com.estapar.backend.infrastructure.controller

import com.estapar.backend.application.dto.WebhookEventDTO
import com.estapar.backend.application.service.VehicleService
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test
import org.springframework.http.HttpStatus
import java.math.BigDecimal
import java.time.LocalDateTime

class WebhookControllerTest {

    private val vehicleService = mockk<VehicleService>()
    private val controller = WebhookController(vehicleService)

    @Test
    fun `POST webhook ENTRY should return 200 OK`() {
        val event = WebhookEventDTO(
            eventType = "ENTRY",
            licensePlate = "ABC1234",
            entryTime = LocalDateTime.of(2025, 1, 1, 10, 0),
            sector = "A"
        )
        every { vehicleService.handleEntry("ABC1234", any(), "A") } just runs

        val response = controller.handleWebhook(event)

        assertEquals(HttpStatus.OK, response.statusCode)
        assertEquals("OK", response.body?.status)
    }

    @Test
    fun `POST webhook PARKED should return 200 OK`() {
        val event = WebhookEventDTO(
            eventType = "PARKED",
            licensePlate = "ABC1234",
            lat = -23.561684,
            lng = -46.655981
        )
        every { vehicleService.handleParked("ABC1234", -23.561684, -46.655981) } just runs

        val response = controller.handleWebhook(event)

        assertEquals(HttpStatus.OK, response.statusCode)
        assertEquals("OK", response.body?.status)
    }

    @Test
    fun `POST webhook EXIT should return 200 OK with amount`() {
        val event = WebhookEventDTO(
            eventType = "EXIT",
            licensePlate = "ABC1234",
            exitTime = LocalDateTime.of(2025, 1, 1, 12, 0)
        )
        every { vehicleService.handleExit("ABC1234", any()) } returns BigDecimal("25.00")

        val response = controller.handleWebhook(event)

        assertEquals(HttpStatus.OK, response.statusCode)
        assertEquals("OK", response.body?.status)
        assertEquals(BigDecimal("25.00"), response.body?.amount)
    }

    @Test
    fun `POST webhook with unknown event type should return 400`() {
        val event = WebhookEventDTO(eventType = "UNKNOWN")

        val response = controller.handleWebhook(event)

        assertEquals(HttpStatus.BAD_REQUEST, response.statusCode)
    }

    @Test
    fun `POST webhook EXIT amount should not be null`() {
        val event = WebhookEventDTO(
            eventType = "EXIT",
            licensePlate = "XYZ9999",
            exitTime = LocalDateTime.of(2025, 6, 5, 18, 0)
        )
        every { vehicleService.handleExit("XYZ9999", any()) } returns BigDecimal("40.50")

        val response = controller.handleWebhook(event)

        assertNotNull(response.body?.amount)
        assertEquals(BigDecimal("40.50"), response.body?.amount)
    }
}
