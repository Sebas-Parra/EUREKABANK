package com.eurekabank.integration;
import java.math.BigDecimal;
import java.time.LocalDate;
public record TasaCambio(String monedaOrigen, String monedaDestino, BigDecimal tasa, LocalDate fecha) { }
