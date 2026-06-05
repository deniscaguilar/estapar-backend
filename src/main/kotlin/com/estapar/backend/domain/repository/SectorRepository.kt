package com.estapar.backend.domain.repository

import com.estapar.backend.domain.entity.Sector
import org.springframework.data.jpa.repository.JpaRepository

interface SectorRepository : JpaRepository<Sector, Long> {
    fun findByName(name: String): Sector?
}
