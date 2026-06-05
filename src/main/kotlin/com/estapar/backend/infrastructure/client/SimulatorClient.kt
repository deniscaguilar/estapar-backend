package com.estapar.backend.infrastructure.client

import com.fasterxml.jackson.annotation.JsonProperty
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient

@Component
class SimulatorClient {
    private val log = LoggerFactory.getLogger(SimulatorClient::class.java)

    @Value("\${simulator.url:http://localhost:8085}")
    private lateinit var simulatorUrl: String

    fun fetchGarageConfig(): SimulatorGarageResponse {
        log.debug("Calling simulator at $simulatorUrl/garage")
        val client = RestClient.create()
        val response = client.get()
            .uri("$simulatorUrl/garage")
            .retrieve()
            .body(SimulatorGarageResponse::class.java)
        return response ?: throw IllegalStateException("Empty response from simulator")
    }
}

data class SimulatorGarageResponse(
    val sectors: List<SimulatorSectorConfig> = emptyList()
)

data class SimulatorSectorConfig(
    val name: String = "",
    @JsonProperty("base_price")
    val basePrice: Double = 0.0,
    @JsonProperty("max_capacity")
    val maxCapacity: Int = 0,
    val spots: List<SimulatorSpotConfig> = emptyList()
)

data class SimulatorSpotConfig(
    val id: Long = 0,
    val sector: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0
)
