package com.estapar.backend.domain.exception

class SectorFullException(sector: String) : RuntimeException("Sector '$sector' is at full capacity")
