package com.estapar.backend.application.dto

import java.math.BigDecimal

data class WebhookResponseDTO(
    val status: String,
    val amount: BigDecimal? = null
)
