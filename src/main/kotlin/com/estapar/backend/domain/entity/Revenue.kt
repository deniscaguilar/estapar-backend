package com.estapar.backend.domain.entity

import jakarta.persistence.*
import java.math.BigDecimal
import java.time.LocalDate

@Entity
@Table(
    name = "revenues",
    indexes = [
        Index(name = "idx_revenues_sector_date", columnList = "sector_id,revenue_date")
    ]
)
class Revenue(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sector_id", nullable = false)
    val sector: Sector = Sector(),

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "vehicle_id", nullable = false)
    val vehicle: Vehicle = Vehicle(),

    @Column(nullable = false, precision = 10, scale = 2)
    val amount: BigDecimal = BigDecimal.ZERO,

    @Column(name = "revenue_date", nullable = false)
    val revenueDate: LocalDate = LocalDate.now()
)
