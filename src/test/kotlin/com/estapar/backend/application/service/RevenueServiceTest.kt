package com.estapar.backend.application.service

import com.estapar.backend.domain.entity.Garage
import com.estapar.backend.domain.entity.Revenue
import com.estapar.backend.domain.entity.Sector
import com.estapar.backend.domain.entity.Vehicle
import com.estapar.backend.domain.repository.RevenueRepository
import io.mockk.every
import io.mockk.impl.annotations.InjectMockKs
import io.mockk.impl.annotations.MockK
import io.mockk.junit5.MockKExtension
import io.mockk.slot
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime

@ExtendWith(MockKExtension::class)
class RevenueServiceTest {

    @MockK
    lateinit var revenueRepository: RevenueRepository

    @InjectMockKs
    lateinit var revenueService: RevenueService

    private val garage = Garage(id = 1L)
    private val sector = Sector(id = 1L, name = "A", basePrice = BigDecimal("10.00"), maxCapacity = 10, garage = garage)

    @Test
    fun `recordRevenue should save revenue with correct data`() {
        val vehicle = Vehicle(
            id = 1L,
            licensePlate = "ABC1234",
            exitTime = LocalDateTime.of(2025, 1, 1, 12, 0)
        )
        val capturedRevenue = slot<Revenue>()

        every { revenueRepository.save(capture(capturedRevenue)) } answers { capturedRevenue.captured }

        revenueService.recordRevenue(vehicle, sector, BigDecimal("25.00"))

        assertEquals(BigDecimal("25.00"), capturedRevenue.captured.amount)
        assertEquals(sector, capturedRevenue.captured.sector)
        assertEquals(vehicle, capturedRevenue.captured.vehicle)
        assertEquals(LocalDate.of(2025, 1, 1), capturedRevenue.captured.revenueDate)
    }

    @Test
    fun `getRevenueBySectorAndDate should return total amount from repository`() {
        val date = LocalDate.of(2025, 1, 1)
        val expectedAmount = BigDecimal("75.00")

        every { revenueRepository.sumBySectorNameAndRevenueDate("A", date) } returns expectedAmount

        val result = revenueService.getRevenueBySectorAndDate("A", date)

        assertEquals(expectedAmount, result)
    }

    @Test
    fun `getRevenueBySectorAndDate should return zero when no revenues found`() {
        val date = LocalDate.of(2025, 1, 1)

        every { revenueRepository.sumBySectorNameAndRevenueDate("B", date) } returns BigDecimal.ZERO

        val result = revenueService.getRevenueBySectorAndDate("B", date)

        assertEquals(BigDecimal.ZERO, result)
    }
}
