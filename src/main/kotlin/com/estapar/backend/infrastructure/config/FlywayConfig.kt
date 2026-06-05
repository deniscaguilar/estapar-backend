package com.estapar.backend.infrastructure.config

import org.flywaydb.core.Flyway
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.NoSuchBeanDefinitionException
import org.springframework.beans.factory.config.BeanFactoryPostProcessor
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import javax.sql.DataSource

@Configuration
class FlywayConfig {

    @Bean
    fun flyway(dataSource: DataSource): Flyway {
        log.info("Initializing Flyway migrations...")
        val flyway = Flyway.configure()
            .dataSource(dataSource)
            .locations("classpath:db/migration")
            .loggers("slf4j")
            .load()

        val result = flyway.migrate()
        log.info("Flyway: ${result.migrationsExecuted} migration(s) applied, " +
                 "target schema version: ${result.targetSchemaVersion ?: "none"}")
        return flyway
    }

    companion object {
        private val log = LoggerFactory.getLogger(FlywayConfig::class.java)

        // BeanFactoryPostProcessor deve ser @Bean static para nao quebrar o ciclo
        // de inicializacao do Spring (@Autowired/@PostConstruct na propria classe)
        @JvmStatic
        @Bean
        fun flywayJpaDependencyPostProcessor(): BeanFactoryPostProcessor {
            return BeanFactoryPostProcessor { beanFactory: ConfigurableListableBeanFactory ->
                try {
                    val def = beanFactory.getBeanDefinition("entityManagerFactory")
                    val existing = def.dependsOn ?: emptyArray()
                    if ("flyway" !in existing) {
                        def.setDependsOn(*existing, "flyway")
                    }
                } catch (_: NoSuchBeanDefinitionException) {
                    // entityManagerFactory ainda nao registrado — sem acao necessaria
                }
            }
        }
    }
}
