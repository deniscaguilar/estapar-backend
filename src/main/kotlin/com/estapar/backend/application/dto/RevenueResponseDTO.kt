package com.estapar.backend.application.dto

import java.math.BigDecimal
import java.time.LocalDateTime

data class RevenueResponseDTO(
    val amount: BigDecimal,
    val currency: String = "BRL",
    val timestamp: LocalDateTime = LocalDateTime.now()
)
