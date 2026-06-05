package com.estapar.backend.infrastructure.config

import com.estapar.backend.domain.exception.GarageException
import com.estapar.backend.domain.exception.SectorFullException
import com.estapar.backend.domain.exception.VehicleNotFoundException
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

@RestControllerAdvice
class GlobalExceptionHandler {
    private val log = LoggerFactory.getLogger(GlobalExceptionHandler::class.java)

    @ExceptionHandler(SectorFullException::class)
    fun handleSectorFull(ex: SectorFullException): ResponseEntity<Map<String, String>> {
        log.error("Sector full: ${ex.message}")
        return ResponseEntity.status(HttpStatus.CONFLICT)
            .body(mapOf("error" to (ex.message ?: "Sector is at full capacity")))
    }

    @ExceptionHandler(VehicleNotFoundException::class)
    fun handleVehicleNotFound(ex: VehicleNotFoundException): ResponseEntity<Map<String, String>> {
        log.error("Vehicle not found: ${ex.message}")
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
            .body(mapOf("error" to (ex.message ?: "Vehicle not found")))
    }

    @ExceptionHandler(GarageException::class)
    fun handleGarageException(ex: GarageException): ResponseEntity<Map<String, String>> {
        log.error("Garage error: ${ex.message}")
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
            .body(mapOf("error" to (ex.message ?: "Garage error")))
    }

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidation(ex: MethodArgumentNotValidException): ResponseEntity<Map<String, String>> {
        val errors = ex.bindingResult.fieldErrors
            .joinToString("; ") { "${it.field}: ${it.defaultMessage}" }
        log.error("Validation error: $errors")
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
            .body(mapOf("error" to errors))
    }

    @ExceptionHandler(Exception::class)
    fun handleGeneral(ex: Exception): ResponseEntity<Map<String, String>> {
        log.error("Unexpected error", ex)
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(mapOf("error" to "Internal server error"))
    }
}
