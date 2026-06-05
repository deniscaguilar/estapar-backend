package com.estapar.backend.application.service

import com.estapar.backend.domain.entity.Vehicle
import com.estapar.backend.domain.entity.VehicleStatus
import com.estapar.backend.domain.exception.GarageException
import com.estapar.backend.domain.exception.SectorFullException
import com.estapar.backend.domain.exception.VehicleNotFoundException
import com.estapar.backend.domain.repository.ParkingSpotRepository
import com.estapar.backend.domain.repository.SectorRepository
import com.estapar.backend.domain.repository.VehicleRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.LocalDateTime

@Service
class VehicleService(
    private val vehicleRepository: VehicleRepository,
    private val sectorRepository: SectorRepository,
    private val parkingSpotRepository: ParkingSpotRepository,
    private val pricingService: PricingService,
    private val revenueService: RevenueService
) {
    private val log = LoggerFactory.getLogger(VehicleService::class.java)

    @Transactional
    fun handleEntry(plate: String, entryTime: LocalDateTime, sectorName: String) {
        log.info("Vehicle ENTRY: plate='$plate', sector='$sectorName', time=$entryTime")

        val sector = sectorRepository.findByName(sectorName)
            ?: throw GarageException("Sector '$sectorName' not found")

        val occupiedCount = parkingSpotRepository.countOccupiedBySector(sector)
        if (occupiedCount >= sector.maxCapacity) {
            log.warn("Sector '$sectorName' is full ($occupiedCount/${sector.maxCapacity})")
            throw SectorFullException(sectorName)
        }

        val vehicle = vehicleRepository.findByLicensePlate(plate) ?: Vehicle(licensePlate = plate)
        vehicle.sector = sector
        vehicle.entryTime = entryTime
        vehicle.exitTime = null
        vehicle.paidAmount = null
        vehicle.parkingSpot = null
        vehicle.status = VehicleStatus.ENTRY

        vehicleRepository.save(vehicle)
        log.info("Vehicle '$plate' registered in sector '$sectorName' (${occupiedCount + 1}/${sector.maxCapacity} spots used)")
    }

    @Transactional
    fun handleParked(plate: String, lat: Double, lng: Double) {
        log.info("Vehicle PARKED: plate='$plate', lat=$lat, lng=$lng")

        val vehicle = vehicleRepository.findByLicensePlate(plate)
            ?: throw VehicleNotFoundException(plate)

        val spot = parkingSpotRepository.findByLatAndLng(lat, lng)
            ?: throw GarageException("No parking spot found at coordinates ($lat, $lng)")

        spot.isOccupied = true
        vehicle.parkingSpot = spot
        vehicle.status = VehicleStatus.PARKED

        parkingSpotRepository.save(spot)
        vehicleRepository.save(vehicle)
        log.info("Vehicle '$plate' parked at spot ${spot.id} (lat=$lat, lng=$lng)")
    }

    @Transactional
    fun handleExit(plate: String, exitTime: LocalDateTime): BigDecimal {
        log.info("Vehicle EXIT: plate='$plate', time=$exitTime")

        val vehicle = vehicleRepository.findByLicensePlate(plate)
            ?: throw VehicleNotFoundException(plate)

        val sector = vehicle.sector
            ?: throw GarageException("Vehicle '$plate' has no sector assigned")

        vehicle.exitTime = exitTime
        val price = pricingService.calculatePrice(vehicle, sector)

        vehicle.paidAmount = price
        vehicle.status = VehicleStatus.EXIT

        val spot = vehicle.parkingSpot
        if (spot != null) {
            spot.isOccupied = false
            parkingSpotRepository.save(spot)
            vehicle.parkingSpot = null
        }

        vehicleRepository.save(vehicle)
        revenueService.recordRevenue(vehicle, sector, price)

        log.info("Vehicle '$plate' exited. Charged: R\$ $price")
        return price
    }
}
