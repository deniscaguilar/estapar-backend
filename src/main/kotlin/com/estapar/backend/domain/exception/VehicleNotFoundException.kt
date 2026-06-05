package com.estapar.backend.domain.exception

class VehicleNotFoundException(plate: String) : RuntimeException("Vehicle with plate '$plate' not found")
