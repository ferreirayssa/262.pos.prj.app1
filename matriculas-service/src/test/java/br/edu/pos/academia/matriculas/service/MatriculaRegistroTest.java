package br.edu.pos.academia.matriculas.service;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class MatriculaRegistroTest {

    @ParameterizedTest
    @CsvSource({
            "2026-03-05, 10, 2026-03-10", // o dia ainda não chegou neste mês
            "2026-03-10, 10, 2026-04-10", // no próprio dia, vence só no mês seguinte
            "2026-12-29, 15, 2027-01-15", // virada de ano
            "2027-01-31, 28, 2027-02-28"  // mês curto
    })
    void calculaOPrimeiroVencimento(LocalDate inicio, int dia, LocalDate esperado) {
        assertThat(MatriculaRegistro.primeiroVencimento(inicio, dia)).isEqualTo(esperado);
    }
}
