package com.estapar.backend.application.service

import com.estapar.backend.domain.entity.Revenue
import com.estapar.backend.domain.entity.Sector
import com.estapar.backend.domain.entity.Vehicle
import com.estapar.backend.domain.repository.RevenueRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.LocalDate

@Service
class RevenueService(
    private val revenueRepository: RevenueRepository
) {
    private val log = LoggerFactory.getLogger(RevenueService::class.java)

    @Transactional
    fun recordRevenue(vehicle: Vehicle, sector: Sector, amount: BigDecimal) {
        val revenue = Revenue(
            sector = sector,
            vehicle = vehicle,
            amount = amount,
            revenueDate = vehicle.exitTime?.toLocalDate() ?: LocalDate.now()
        )
        revenueRepository.save(revenue)
        log.info("Revenue recorded: R\$ $amount for sector '${sector.name}', vehicle '${vehicle.licensePlate}'")
    }

    @Transactional(readOnly = true)
    fun getRevenueBySectorAndDate(sectorName: String, date: LocalDate): BigDecimal {
        val total = revenueRepository.sumBySectorNameAndRevenueDate(sectorName, date)
        log.info("Revenue query: sector='$sectorName', date=$date, total=R\$ $total")
        return total
    }
}
