package com.corebancario.cuentas.application.port.in.reporte;

import com.corebancario.cuentas.domain.exception.ReglaNegocioException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GenerarReporteQueryTest {

    private static final UUID CLIENTE_ID = UUID.randomUUID();

    @ParameterizedTest(name = "{0} a {1}")
    @CsvSource({
            "2026-01-10, 2026-01-10", // un solo día
            "2026-01-10, 2026-02-10",
            "2025-01-10, 2026-01-10", // justo un año
            "2024-02-29, 2025-02-28"  // un año desde un 29 de febrero
    })
    void admiteRangosDeHastaUnAnio(LocalDate desde, LocalDate hasta) {
        assertThatCode(() -> new GenerarReporteQuery(CLIENTE_ID, desde, hasta)).doesNotThrowAnyException();
    }

    @Test
    void fallaSiHastaEsAnteriorADesde() {
        assertThatThrownBy(() -> new GenerarReporteQuery(CLIENTE_ID,
                LocalDate.of(2026, 1, 10), LocalDate.of(2026, 1, 9)))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("no puede ser anterior");
    }

    @ParameterizedTest(name = "{0} a {1}")
    @CsvSource({
            "2025-01-10, 2026-01-11",
            "2024-02-29, 2025-03-01"
    })
    void fallaSiElRangoSuperaUnAnio(LocalDate desde, LocalDate hasta) {
        assertThatThrownBy(() -> new GenerarReporteQuery(CLIENTE_ID, desde, hasta))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("mayor a un año");
    }
}
