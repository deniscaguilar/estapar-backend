package com.estapar.backend.domain.entity

import jakarta.persistence.*

@Entity
@Table(
    name = "parking_spots",
    indexes = [
        Index(name = "idx_parking_spots_sector", columnList = "sector_id"),
        Index(name = "idx_parking_spots_occupied", columnList = "is_occupied")
    ]
)
class ParkingSpot(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sector_id", nullable = false)
    val sector: Sector = Sector(),

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "garage_id", nullable = false)
    val garage: Garage = Garage(),

    @Column(nullable = false)
    val lat: Double = 0.0,

    @Column(nullable = false)
    val lng: Double = 0.0,

    @Column(name = "is_occupied", nullable = false)
    var isOccupied: Boolean = false
)
