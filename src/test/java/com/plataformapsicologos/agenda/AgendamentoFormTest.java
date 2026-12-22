package com.plataformapsicologos.agenda;

import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AgendamentoFormTest {

    // 04/01/2027 é segunda-feira.
    private static final LocalDateTime SEGUNDA = LocalDateTime.of(2027, 1, 4, 10, 0);

    @Test
    void semDiaMarcadoEAvulso() {
        assertEquals(List.of(SEGUNDA), form(null).horarios());
        assertTrue(form(null).isRepeticaoValida());
    }

    @Test
    void repeteNosDiasMarcadosIncluindoOUltimo() {
        AgendamentoForm form = form(LocalDate.of(2027, 1, 13), DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY);

        assertEquals(List.of(SEGUNDA, SEGUNDA.plusDays(2), SEGUNDA.plusDays(7), SEGUNDA.plusDays(9)),
                form.horarios());
    }

    @Test
    void recusaRepeticaoSemFimLongaDemaisOuSemNenhumaData() {
        assertFalse(form(null, DayOfWeek.MONDAY).isRepeticaoValida());
        assertFalse(form(LocalDate.of(9999, 1, 1), DayOfWeek.MONDAY).isRepeticaoValida());
        assertFalse(form(LocalDate.of(2027, 1, 1), DayOfWeek.MONDAY).isRepeticaoValida());
        assertFalse(form(LocalDate.of(2027, 1, 5), DayOfWeek.FRIDAY).isRepeticaoValida());
        assertTrue(form(LocalDate.of(2028, 1, 4), DayOfWeek.MONDAY).isRepeticaoValida());
    }

    private static AgendamentoForm form(LocalDate ate, DayOfWeek... dias) {
        AgendamentoForm form = new AgendamentoForm();
        form.setDataHora(SEGUNDA);
        form.setRepetirAte(ate);
        EnumSet<DayOfWeek> marcados = EnumSet.noneOf(DayOfWeek.class);
        marcados.addAll(List.of(dias));
        form.setDiasDaSemana(marcados);
        return form;
    }
}
