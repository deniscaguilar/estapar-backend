package com.estapar.backend.domain.repository

import com.estapar.backend.domain.entity.Garage
import org.springframework.data.jpa.repository.JpaRepository

interface GarageRepository : JpaRepository<Garage, Long>
