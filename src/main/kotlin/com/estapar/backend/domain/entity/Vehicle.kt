package com.estapar.backend.domain.entity

import jakarta.persistence.*
import java.math.BigDecimal
import java.time.LocalDateTime

@Entity
@Table(
    name = "vehicles",
    indexes = [
        Index(name = "idx_vehicles_status", columnList = "status"),
        Index(name = "idx_vehicles_license_plate", columnList = "license_plate")
    ]
)
class Vehicle(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @Column(name = "license_plate", nullable = false, unique = true, length = 20)
    val licensePlate: String = "",

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parking_spot_id")
    var parkingSpot: ParkingSpot? = null,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sector_id")
    var sector: Sector? = null,

    @Column(name = "entry_time")
    var entryTime: LocalDateTime? = null,

    @Column(name = "exit_time")
    var exitTime: LocalDateTime? = null,

    @Column(name = "paid_amount", precision = 10, scale = 2)
    var paidAmount: BigDecimal? = null,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    var status: VehicleStatus = VehicleStatus.ENTRY
)
