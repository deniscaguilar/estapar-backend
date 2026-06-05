package com.estapar.backend.domain.repository

import com.estapar.backend.domain.entity.Vehicle
import org.springframework.data.jpa.repository.JpaRepository

interface VehicleRepository : JpaRepository<Vehicle, Long> {
    fun findByLicensePlate(licensePlate: String): Vehicle?
}
