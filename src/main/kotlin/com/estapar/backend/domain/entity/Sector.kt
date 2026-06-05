package com.estapar.backend.domain.entity

import jakarta.persistence.*
import java.math.BigDecimal

@Entity
@Table(name = "sectors")
class Sector(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @Column(nullable = false, unique = true, length = 50)
    val name: String = "",

    @Column(name = "base_price", nullable = false, precision = 10, scale = 2)
    val basePrice: BigDecimal = BigDecimal.ZERO,

    @Column(name = "max_capacity", nullable = false)
    val maxCapacity: Int = 0,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "garage_id", nullable = false)
    val garage: Garage = Garage()
)
