package ec.edu.monster.service;
import java.math.BigDecimal;
import java.time.LocalDate;
public record ResultadoConversion(BigDecimal importeOriginal, String monedaOrigen,
                                  BigDecimal importeConvertido, String monedaDestino,
                                  BigDecimal tasa, LocalDate fechaTasa) { }
