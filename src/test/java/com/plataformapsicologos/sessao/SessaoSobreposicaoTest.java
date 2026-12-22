package com.plataformapsicologos.sessao;

import com.plataformapsicologos.paciente.Paciente;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

class SessaoSobreposicaoTest {

    private static final LocalDate DIA = LocalDate.of(2026, 1, 5);

    // A sessão existente vai das 10:00 às 10:50.
    private final Sessao existente = new Sessao(mock(Paciente.class), as("10:00"), 50, StatusSessao.AGENDADA);

    @ParameterizedTest(name = "{0} às {1}: {3}")
    @CsvSource({
            "10:00, 10:50, true,  mesmo horário",
            "09:30, 10:20, true,  termina no meio",
            "10:30, 11:20, true,  começa no meio",
            "10:10, 10:30, true,  dentro da existente",
            "09:00, 12:00, true,  engole a existente",
            "09:10, 10:00, false, colada antes",
            "10:50, 11:40, false, colada depois",
            "08:00, 08:50, false, bem antes",
            "14:00, 14:50, false, bem depois"
    })
    void detectaSobreposicao(String inicio, String fim, boolean esperado, String caso) {
        assertEquals(esperado, existente.sobrepoe(as(inicio), as(fim)), caso);
    }

    private static LocalDateTime as(String hora) {
        return DIA.atTime(LocalTime.parse(hora));
    }
}
