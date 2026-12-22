package com.plataformapsicologos.agenda;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class VisaoTest {

    private static final LocalDate DIA = LocalDate.of(2026, 12, 21);

    @Test
    void mesMostraSemanasCompletasDeDomingoASabado() {
        assertEquals(LocalDate.of(2026, 11, 29), Visao.MES.primeiroDia(DIA));
        assertEquals(35, Visao.MES.quantidadeDeDias(DIA));
        assertEquals("Dezembro de 2026", Visao.MES.titulo(DIA));
    }

    @Test
    void semanaComecaNoDomingo() {
        assertEquals(LocalDate.of(2026, 12, 20), Visao.SEMANA.primeiroDia(DIA));
        assertEquals(LocalDate.of(2026, 12, 20), Visao.SEMANA.primeiroDia(LocalDate.of(2026, 12, 20)));
    }

    @Test
    void navegaPeloPassoDaVisao() {
        assertEquals(LocalDate.of(2027, 1, 21), Visao.MES.mover(DIA, 1));
        assertEquals(LocalDate.of(2026, 12, 14), Visao.SEMANA.mover(DIA, -1));
    }

    @Test
    void valorDesconhecidoCaiNaSemana() {
        assertEquals(Visao.SEMANA, Visao.de("xyz"));
        assertEquals(Visao.MES, Visao.de("mes"));
    }
}
