package com.ait.examen.api.got.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

import java.time.Clock;

/**
 * Auditoría JPA (createdAt/updatedAt) y reloj del sistema.
 * Va separada de la clase principal para que las pruebas de controladores (@WebMvcTest) no requieran JPA.
 */
@Configuration
@EnableJpaAuditing
public class AppConfig {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
