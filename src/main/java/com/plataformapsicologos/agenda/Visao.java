package com.plataformapsicologos.agenda;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.Locale;

// O que a agenda mostra de uma vez. A semana começa no domingo, como no Google Agenda.
public enum Visao {
    DIA("Dia", ChronoUnit.DAYS),
    SEMANA("Semana", ChronoUnit.WEEKS),
    MES("Mês", ChronoUnit.MONTHS);

    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");
    private static final DateTimeFormatter TITULO_DIA = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", PT_BR);
    private static final DateTimeFormatter TITULO_MES = DateTimeFormatter.ofPattern("MMMM 'de' yyyy", PT_BR);

    private final String rotulo;
    private final ChronoUnit passo;

    Visao(String rotulo, ChronoUnit passo) {
        this.rotulo = rotulo;
        this.passo = passo;
    }

    // Valor desconhecido na URL cai na semana, em vez de dar erro.
    public static Visao de(String nome) {
        for (Visao visao : values()) {
            if (visao.name().equalsIgnoreCase(nome)) {
                return visao;
            }
        }
        return SEMANA;
    }

    public LocalDate primeiroDia(LocalDate dia) {
        return switch (this) {
            case DIA -> dia;
            case SEMANA -> domingoDe(dia);
            case MES -> domingoDe(dia.withDayOfMonth(1));
        };
    }

    // O mês vai até o sábado da última semana, para a grade ficar completa.
    public int quantidadeDeDias(LocalDate dia) {
        return switch (this) {
            case DIA -> 1;
            case SEMANA -> 7;
            case MES -> {
                LocalDate sabado = YearMonth.from(dia).atEndOfMonth()
                        .with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY));
                yield (int) ChronoUnit.DAYS.between(primeiroDia(dia), sabado) + 1;
            }
        };
    }

    public LocalDate mover(LocalDate dia, int passos) {
        return dia.plus(passos, passo);
    }

    public String titulo(LocalDate dia) {
        String texto = dia.format(this == DIA ? TITULO_DIA : TITULO_MES);
        return texto.substring(0, 1).toUpperCase(PT_BR) + texto.substring(1);
    }

    public String getRotulo() {
        return rotulo;
    }

    private static LocalDate domingoDe(LocalDate dia) {
        return dia.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY));
    }
}
