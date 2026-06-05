package com.estapar.backend.application.service

import com.estapar.backend.domain.entity.*
import com.estapar.backend.domain.exception.SectorFullException
import com.estapar.backend.domain.exception.VehicleNotFoundException
import com.estapar.backend.domain.repository.ParkingSpotRepository
import com.estapar.backend.domain.repository.SectorRepository
import com.estapar.backend.domain.repository.VehicleRepository
import io.mockk.*
import io.mockk.impl.annotations.InjectMockKs
import io.mockk.impl.annotations.MockK
import io.mockk.junit5.MockKExtension
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.extension.ExtendWith
import java.math.BigDecimal
import java.time.LocalDateTime

@ExtendWith(MockKExtension::class)
class VehicleServiceTest {

    @MockK
    lateinit var vehicleRepository: VehicleRepository

    @MockK
    lateinit var sectorRepository: SectorRepository

    @MockK
    lateinit var parkingSpotRepository: ParkingSpotRepository

    @MockK
    lateinit var pricingService: PricingService

    @MockK
    lateinit var revenueService: RevenueService

    @InjectMockKs
    lateinit var vehicleService: VehicleService

    private val garage = Garage(id = 1L)
    private val sector = Sector(id = 1L, name = "A", basePrice = BigDecimal("10.00"), maxCapacity = 10, garage = garage)

    @Test
    fun `handleEntry should create vehicle when sector has available spots`() {
        val capturedVehicle = slot<Vehicle>()

        every { sectorRepository.findByName("A") } returns sector
        every { parkingSpotRepository.countOccupiedBySector(sector) } returns 5L
        every { vehicleRepository.findByLicensePlate("ABC1234") } returns null
        every { vehicleRepository.save(capture(capturedVehicle)) } answers { capturedVehicle.captured }

        vehicleService.handleEntry("ABC1234", LocalDateTime.of(2025, 1, 1, 10, 0), "A")

        assertEquals("ABC1234", capturedVehicle.captured.licensePlate)
        assertEquals(VehicleStatus.ENTRY, capturedVehicle.captured.status)
        assertEquals(sector, capturedVehicle.captured.sector)
    }

    @Test
    fun `handleEntry should throw SectorFullException when sector is at full capacity`() {
        every { sectorRepository.findByName("A") } returns sector
        every { parkingSpotRepository.countOccupiedBySector(sector) } returns 10L

        assertThrows<SectorFullException> {
            vehicleService.handleEntry("ABC1234", LocalDateTime.of(2025, 1, 1, 10, 0), "A")
        }
    }

    @Test
    fun `handleParked should mark spot as occupied and update vehicle status`() {
        val spot = ParkingSpot(id = 1L, sector = sector, garage = garage, lat = -23.5, lng = -46.6)
        val vehicle = Vehicle(id = 1L, licensePlate = "ABC1234", sector = sector, status = VehicleStatus.ENTRY)

        every { vehicleRepository.findByLicensePlate("ABC1234") } returns vehicle
        every { parkingSpotRepository.findByLatAndLng(-23.5, -46.6) } returns spot
        every { parkingSpotRepository.save(spot) } returns spot
        every { vehicleRepository.save(vehicle) } returns vehicle

        vehicleService.handleParked("ABC1234", -23.5, -46.6)

        assertTrue(spot.isOccupied)
        assertEquals(VehicleStatus.PARKED, vehicle.status)
        assertEquals(spot, vehicle.parkingSpot)
    }

    @Test
    fun `handleExit should calculate price, free spot and return amount`() {
        val spot = ParkingSpot(id = 1L, sector = sector, garage = garage, lat = -23.5, lng = -46.6, isOccupied = true)
        val vehicle = Vehicle(
            id = 1L,
            licensePlate = "ABC1234",
            sector = sector,
            parkingSpot = spot,
            entryTime = LocalDateTime.of(2025, 1, 1, 10, 0),
            status = VehicleStatus.PARKED
        )
        val exitTime = LocalDateTime.of(2025, 1, 1, 12, 0)
        val expectedPrice = BigDecimal("20.00")

        every { vehicleRepository.findByLicensePlate("ABC1234") } returns vehicle
        every { pricingService.calculatePrice(vehicle, sector) } returns expectedPrice
        every { parkingSpotRepository.save(spot) } returns spot
        every { vehicleRepository.save(vehicle) } returns vehicle
        every { revenueService.recordRevenue(vehicle, sector, expectedPrice) } just runs

        val result = vehicleService.handleExit("ABC1234", exitTime)

        assertEquals(expectedPrice, result)
        assertEquals(VehicleStatus.EXIT, vehicle.status)
        assertEquals(expectedPrice, vehicle.paidAmount)
        assertFalse(spot.isOccupied)
        assertNull(vehicle.parkingSpot)
    }

    @Test
    fun `handleExit should throw VehicleNotFoundException when vehicle does not exist`() {
        every { vehicleRepository.findByLicensePlate("NOTFOUND") } returns null

        assertThrows<VehicleNotFoundException> {
            vehicleService.handleExit("NOTFOUND", LocalDateTime.now())
        }
    }
}
