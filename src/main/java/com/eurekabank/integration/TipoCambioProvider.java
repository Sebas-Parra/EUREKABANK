package com.eurekabank.integration;
@FunctionalInterface
public interface TipoCambioProvider { TasaCambio obtenerTasa(String monedaOrigen, String monedaDestino); }
