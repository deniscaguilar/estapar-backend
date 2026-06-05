package com.estapar.backend.application.service

import com.estapar.backend.domain.entity.Garage
import com.estapar.backend.domain.entity.ParkingSpot
import com.estapar.backend.domain.entity.Sector
import com.estapar.backend.domain.repository.GarageRepository
import com.estapar.backend.domain.repository.ParkingSpotRepository
import com.estapar.backend.domain.repository.SectorRepository
import com.estapar.backend.infrastructure.client.SimulatorClient
import jakarta.annotation.PostConstruct
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal

@Service
class GarageService(
    private val garageRepository: GarageRepository,
    private val sectorRepository: SectorRepository,
    private val parkingSpotRepository: ParkingSpotRepository,
    private val simulatorClient: SimulatorClient
) {
    private val log = LoggerFactory.getLogger(GarageService::class.java)

    @Value("\${simulator.url:}")
    private var simulatorUrl: String = ""

    @PostConstruct
    @Transactional
    fun initializeGarage() {
        if (garageRepository.count() > 0L) {
            log.info("Garage already initialized, skipping simulator fetch.")
            return
        }
        if (simulatorUrl.isBlank()) {
            log.info("No simulator URL configured. Using Flyway seed data.")
            return
        }

        log.info("Fetching garage configuration from simulator at $simulatorUrl")
        try {
            val config = simulatorClient.fetchGarageConfig()
            val garage = garageRepository.save(Garage())

            config.sectors.forEach { sectorConfig ->
                val sector = sectorRepository.save(
                    Sector(
                        name = sectorConfig.name,
                        basePrice = BigDecimal(sectorConfig.basePrice.toString()),
                        maxCapacity = sectorConfig.maxCapacity,
                        garage = garage
                    )
                )
                sectorConfig.spots.forEach { spotConfig ->
                    parkingSpotRepository.save(
                        ParkingSpot(
                            sector = sector,
                            garage = garage,
                            lat = spotConfig.lat,
                            lng = spotConfig.lng
                        )
                    )
                }
                log.info("Sector '${sectorConfig.name}' created with ${sectorConfig.spots.size} spots")
            }
            log.info("Garage initialized from simulator with ${config.sectors.size} sectors")
        } catch (ex: Exception) {
            log.error("Failed to fetch simulator config: ${ex.message}. Using Flyway seed data.")
        }
    }
}
