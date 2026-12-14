package com.coworkhub.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Beans generales de la aplicación.
 */
@Configuration
public class AppConfig {

    /**
     * Reloj de negocio: se usa para saber "ahora" en las reglas RN-03 y RN-08.
     * Al inyectarlo en lugar de llamar a LocalDateTime.now() se puede fijar la hora en las pruebas.
     */
    @Bean
    @Primary
    public Clock clock() {
        return Clock.systemDefaultZone();
    }

    /**
     * Reloj en UTC para los timestamps de las respuestas de error.
     */
    @Bean
    public Clock utcClock() {
        return Clock.systemUTC();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
