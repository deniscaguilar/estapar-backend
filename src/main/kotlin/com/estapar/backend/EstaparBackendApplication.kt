package com.estapar.backend

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class EstaparBackendApplication

fun main(args: Array<String>) {
    runApplication<EstaparBackendApplication>(*args)
}