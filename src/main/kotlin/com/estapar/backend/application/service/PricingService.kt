package com.estapar.backend.application.service

import com.estapar.backend.domain.entity.Sector
import com.estapar.backend.domain.entity.Vehicle
import com.estapar.backend.domain.repository.ParkingSpotRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.temporal.ChronoUnit
import kotlin.math.ceil

@Service
class PricingService(
    private val parkingSpotRepository: ParkingSpotRepository
) {
    private val log = LoggerFactory.getLogger(PricingService::class.java)

    fun calculatePrice(vehicle: Vehicle, sector: Sector): BigDecimal {
        val entryTime = vehicle.entryTime ?: return BigDecimal.ZERO
        val exitTime = vehicle.exitTime ?: return BigDecimal.ZERO

        val durationMinutes = ChronoUnit.MINUTES.between(entryTime, exitTime)
        log.debug("Vehicle ${vehicle.licensePlate} parked for $durationMinutes minutes")

        if (durationMinutes <= 30) {
            log.debug("Free period (≤30min), price = R$ 0.00")
            return BigDecimal.ZERO
        }

        val billableMinutes = durationMinutes - 30
        val billableHours = ceil(billableMinutes / 60.0)

        val occupiedCount = parkingSpotRepository.countOccupiedBySector(sector)
        val occupancyPercentage = if (sector.maxCapacity > 0)
            (occupiedCount.toDouble() / sector.maxCapacity.toDouble()) * 100.0
        else 0.0

        val adjustedHourlyRate = applyDynamicPricing(sector.basePrice, occupancyPercentage)
        val price = BigDecimal(billableHours)
            .multiply(adjustedHourlyRate)
            .setScale(2, RoundingMode.HALF_UP)

        log.debug(
            "Price calculation: ${billableHours}h × R\$ $adjustedHourlyRate " +
            "(occupancy=${occupancyPercentage.toInt()}%) = R\$ $price"
        )
        return price
    }

    fun applyDynamicPricing(basePrice: BigDecimal, occupancy: Double): BigDecimal {
        val multiplier = when {
            occupancy < 25.0 -> BigDecimal("0.90")
            occupancy < 50.0 -> BigDecimal("1.00")
            occupancy < 75.0 -> BigDecimal("1.10")
            else -> BigDecimal("1.25")
        }
        log.debug("Dynamic pricing multiplier for occupancy ${occupancy.toInt()}%: $multiplier")
        return basePrice.multiply(multiplier).setScale(2, RoundingMode.HALF_UP)
    }
}
