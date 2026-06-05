package com.estapar.backend.infrastructure.controller

import com.estapar.backend.application.dto.RevenueResponseDTO
import com.estapar.backend.application.service.RevenueService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.slf4j.LoggerFactory
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDate

@RestController
@RequestMapping("/revenue")
@Tag(name = "Revenue", description = "Revenue reporting by sector and date")
class RevenueController(
    private val revenueService: RevenueService
) {
    private val log = LoggerFactory.getLogger(RevenueController::class.java)

    @GetMapping
    @Operation(summary = "Get revenue", description = "Returns total revenue for a sector on a given date")
    fun getRevenue(
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) date: LocalDate,
        @RequestParam sector: String
    ): RevenueResponseDTO {
        log.info("Revenue request: sector='$sector', date=$date")
        val amount = revenueService.getRevenueBySectorAndDate(sector, date)
        return RevenueResponseDTO(amount = amount)
    }
}
