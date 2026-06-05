package com.estapar.backend.application.service

import com.estapar.backend.domain.entity.Garage
import com.estapar.backend.domain.entity.Sector
import com.estapar.backend.domain.entity.Vehicle
import com.estapar.backend.domain.repository.ParkingSpotRepository
import io.mockk.every
import io.mockk.impl.annotations.InjectMockKs
import io.mockk.impl.annotations.MockK
import io.mockk.junit5.MockKExtension
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import java.math.BigDecimal
import java.time.LocalDateTime

@ExtendWith(MockKExtension::class)
class PricingServiceTest {

    @MockK
    lateinit var parkingSpotRepository: ParkingSpotRepository

    @InjectMockKs
    lateinit var pricingService: PricingService

    private val garage = Garage(id = 1L)
    private val sector = Sector(id = 1L, name = "A", basePrice = BigDecimal("10.00"), maxCapacity = 10, garage = garage)

    @BeforeEach
    fun setUp() {
        every { parkingSpotRepository.countOccupiedBySector(any()) } returns 0L
    }

    @Test
    fun `should return zero for parking duration of exactly 30 minutes`() {
        val vehicle = Vehicle(
            licensePlate = "ABC1234",
            entryTime = LocalDateTime.of(2025, 1, 1, 10, 0),
            exitTime = LocalDateTime.of(2025, 1, 1, 10, 30)
        )

        val price = pricingService.calculatePrice(vehicle, sector)

        assertEquals(BigDecimal.ZERO, price)
    }

    @Test
    fun `should return zero for parking duration less than 30 minutes`() {
        val vehicle = Vehicle(
            licensePlate = "ABC1234",
            entryTime = LocalDateTime.of(2025, 1, 1, 10, 0),
            exitTime = LocalDateTime.of(2025, 1, 1, 10, 20)
        )

        val price = pricingService.calculatePrice(vehicle, sector)

        assertEquals(BigDecimal.ZERO, price)
    }

    @Test
    fun `should apply 10 percent discount for occupancy less than 25 percent`() {
        // 2 occupied / 10 max = 20% occupancy → -10% discount
        every { parkingSpotRepository.countOccupiedBySector(sector) } returns 2L

        val vehicle = Vehicle(
            licensePlate = "ABC1234",
            entryTime = LocalDateTime.of(2025, 1, 1, 10, 0),
            exitTime = LocalDateTime.of(2025, 1, 1, 12, 0) // 2h total → 90 billable min → 2h (ceil)
        )

        val price = pricingService.calculatePrice(vehicle, sector)

        // 2h × R$10.00 × 0.90 = R$18.00
        assertEquals(BigDecimal("18.00"), price)
    }

    @Test
    fun `should apply no adjustment for occupancy between 50 and 75 percent`() {
        // 6 occupied / 10 max = 60% occupancy → 0% adjustment
        every { parkingSpotRepository.countOccupiedBySector(sector) } returns 6L

        val vehicle = Vehicle(
            licensePlate = "ABC1234",
            entryTime = LocalDateTime.of(2025, 1, 1, 10, 0),
            exitTime = LocalDateTime.of(2025, 1, 1, 12, 0)
        )

        val price = pricingService.calculatePrice(vehicle, sector)

        // 2h × R$10.00 × 1.10 = R$22.00 (60% falls in <75% bracket)
        assertEquals(BigDecimal("22.00"), price)
    }

    @Test
    fun `should apply 25 percent increase for occupancy 75 percent or more`() {
        // 8 occupied / 10 max = 80% occupancy → +25%
        every { parkingSpotRepository.countOccupiedBySector(sector) } returns 8L

        val vehicle = Vehicle(
            licensePlate = "ABC1234",
            entryTime = LocalDateTime.of(2025, 1, 1, 10, 0),
            exitTime = LocalDateTime.of(2025, 1, 1, 12, 0)
        )

        val price = pricingService.calculatePrice(vehicle, sector)

        // 2h × R$10.00 × 1.25 = R$25.00
        assertEquals(BigDecimal("25.00"), price)
    }

    @Test
    fun `applyDynamicPricing should return 90 percent for occupancy below 25`() {
        val result = pricingService.applyDynamicPricing(BigDecimal("10.00"), 20.0)
        assertEquals(BigDecimal("9.00"), result)
    }

    @Test
    fun `applyDynamicPricing should return full price for occupancy between 25 and 50`() {
        val result = pricingService.applyDynamicPricing(BigDecimal("10.00"), 40.0)
        assertEquals(BigDecimal("10.00"), result)
    }

    @Test
    fun `applyDynamicPricing should return 125 percent for occupancy 75 or above`() {
        val result = pricingService.applyDynamicPricing(BigDecimal("10.00"), 75.0)
        assertEquals(BigDecimal("12.50"), result)
    }
}
