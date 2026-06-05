package com.estapar.backend.domain.repository

import com.estapar.backend.domain.entity.Revenue
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.math.BigDecimal
import java.time.LocalDate

interface RevenueRepository : JpaRepository<Revenue, Long> {

    @Query("SELECT COALESCE(SUM(r.amount), 0) FROM Revenue r WHERE r.sector.name = :sectorName AND r.revenueDate = :revenueDate")
    fun sumBySectorNameAndRevenueDate(
        @Param("sectorName") sectorName: String,
        @Param("revenueDate") revenueDate: LocalDate
    ): BigDecimal
}
