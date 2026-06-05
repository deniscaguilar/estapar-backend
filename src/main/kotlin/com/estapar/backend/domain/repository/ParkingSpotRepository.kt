package com.estapar.backend.domain.repository

import com.estapar.backend.domain.entity.ParkingSpot
import com.estapar.backend.domain.entity.Sector
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface ParkingSpotRepository : JpaRepository<ParkingSpot, Long> {

    fun findFirstBySectorAndIsOccupiedFalse(sector: Sector): ParkingSpot?

    fun findByLatAndLng(lat: Double, lng: Double): ParkingSpot?

    @Query("SELECT COUNT(p) FROM ParkingSpot p WHERE p.sector = :sector AND p.isOccupied = true")
    fun countOccupiedBySector(@Param("sector") sector: Sector): Long
}
