package com.coworkhub.config;

import java.math.BigDecimal;
import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;

/**
 * Parámetros de las reglas de reserva y cancelación, leídos de application.properties.
 */
@Component
public class BookingRulesConfig {

    @Value("${coworkhub.reservas.bloque-minutos:30}")
    private int slotMinutes;

    @Value("${coworkhub.reservas.duracion-minima-minutos:30}")
    private int minDurationMinutes;

    @Value("${coworkhub.reservas.duracion-maxima-minutos:480}")
    private int maxDurationMinutes;

    @Value("${coworkhub.reservas.anticipacion-minima-minutos:60}")
    private int minAdvanceMinutes;

    @Value("${coworkhub.cancelacion.horas-sin-cargo:24}")
    private int freeCancellationHours;

    @Value("${coworkhub.cancelacion.horas-minimas:2}")
    private int minCancellationHours;

    @Value("${coworkhub.cancelacion.porcentaje-cargo:50}")
    private int cancellationFeePercent;

    /**
     * Valida al arrancar que la configuración sea coherente; si no lo es, la aplicación no inicia.
     */
    @PostConstruct
    void validate() {
        require(slotMinutes > 0, "coworkhub.reservas.bloque-minutos debe ser mayor que 0");
        require(minDurationMinutes >= slotMinutes,
                "coworkhub.reservas.duracion-minima-minutos no puede ser menor que el bloque");
        require(maxDurationMinutes >= minDurationMinutes,
                "coworkhub.reservas.duracion-maxima-minutos no puede ser menor que la mínima");
        require(minDurationMinutes % slotMinutes == 0 && maxDurationMinutes % slotMinutes == 0,
                "Las duraciones mínima y máxima deben ser múltiplos del bloque");
        require(minAdvanceMinutes >= 0, "coworkhub.reservas.anticipacion-minima-minutos no puede ser negativa");
        require(minCancellationHours >= 0 && freeCancellationHours > minCancellationHours,
                "coworkhub.cancelacion.horas-sin-cargo debe ser mayor que coworkhub.cancelacion.horas-minimas");
        require(cancellationFeePercent >= 0 && cancellationFeePercent <= 100,
                "coworkhub.cancelacion.porcentaje-cargo debe estar entre 0 y 100");
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException("Configuración inválida: " + message);
        }
    }

    public Duration slot() {
        return Duration.ofMinutes(slotMinutes);
    }

    public Duration minDuration() {
        return Duration.ofMinutes(minDurationMinutes);
    }

    public Duration maxDuration() {
        return Duration.ofMinutes(maxDurationMinutes);
    }

    public Duration minAdvance() {
        return Duration.ofMinutes(minAdvanceMinutes);
    }

    public Duration freeCancellationWindow() {
        return Duration.ofHours(freeCancellationHours);
    }

    public Duration minCancellationWindow() {
        return Duration.ofHours(minCancellationHours);
    }

    public BigDecimal cancellationFeeRate() {
        return BigDecimal.valueOf(cancellationFeePercent).movePointLeft(2);
    }
}
