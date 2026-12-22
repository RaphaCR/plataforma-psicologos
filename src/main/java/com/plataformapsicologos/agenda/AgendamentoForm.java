package com.plataformapsicologos.agenda;

import com.plataformapsicologos.sessao.Sessao;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import org.springframework.format.annotation.DateTimeFormat;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

// Aceita data passada: um encaixe já atendido também precisa entrar na agenda para ser concluído.
public class AgendamentoForm {

    private static final String FORMATO_DATA_HORA = "yyyy-MM-dd'T'HH:mm";
    private static final LocalTime HORA_SUGERIDA = LocalTime.of(9, 0);
    private static final int MESES_SUGERIDOS = 3;
    private static final int MAXIMO_DE_ANOS = 1;

    @NotNull(message = "Informe a data e a hora")
    @DateTimeFormat(pattern = FORMATO_DATA_HORA)
    private LocalDateTime dataHora;

    @NotNull(message = "Informe a duração")
    @Min(Sessao.DURACAO_MINIMA_MINUTOS)
    @Max(Sessao.DURACAO_MAXIMA_MINUTOS)
    private Integer duracaoMinutos = Sessao.DURACAO_PADRAO_MINUTOS;

    // Vazio = atendimento avulso.
    private Set<DayOfWeek> diasDaSemana = EnumSet.noneOf(DayOfWeek.class);

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate repetirAte;

    // Sugere as 9h do dia escolhido; se já passou, a próxima hora cheia.
    public static AgendamentoForm para(LocalDate dia) {
        LocalDateTime agora = LocalDateTime.now();
        LocalDateTime sugerido = dia.atTime(HORA_SUGERIDA);
        AgendamentoForm form = new AgendamentoForm();
        form.setDataHora(sugerido.isAfter(agora) ? sugerido : agora.truncatedTo(ChronoUnit.HOURS).plusHours(1));
        form.setRepetirAte(form.getDataHora().toLocalDate().plusMonths(MESES_SUGERIDOS));
        return form;
    }

    public static AgendamentoForm de(Sessao sessao) {
        AgendamentoForm form = new AgendamentoForm();
        form.setDataHora(sessao.getDataHora());
        form.setDuracaoMinutos(sessao.getDuracaoMinutos());
        return form;
    }

    @AssertTrue(message = "Para repetir, informe até quando: no máximo 1 ano e com pelo menos um dos dias marcados")
    public boolean isRepeticaoValida() {
        if (diasDaSemana.isEmpty() || dataHora == null) {
            return true;
        }
        return repetirAte != null
                && !repetirAte.isAfter(dataHora.toLocalDate().plusYears(MAXIMO_DE_ANOS))
                && !horarios().isEmpty();
    }

    // Todos os horários a marcar: só o escolhido, ou os dias da semana marcados a partir dele.
    public List<LocalDateTime> horarios() {
        if (diasDaSemana.isEmpty()) {
            return List.of(dataHora);
        }
        LocalDate inicio = dataHora.toLocalDate();
        if (repetirAte.isBefore(inicio)) {
            return List.of();
        }
        return inicio.datesUntil(repetirAte.plusDays(1))
                .filter(dia -> diasDaSemana.contains(dia.getDayOfWeek()))
                .map(dia -> dia.atTime(dataHora.toLocalTime()))
                .toList();
    }

    public Set<DayOfWeek> getDiasDaSemana() {
        return diasDaSemana;
    }

    public void setDiasDaSemana(Set<DayOfWeek> diasDaSemana) {
        this.diasDaSemana = diasDaSemana == null ? EnumSet.noneOf(DayOfWeek.class) : diasDaSemana;
    }

    public LocalDate getRepetirAte() {
        return repetirAte;
    }

    public void setRepetirAte(LocalDate repetirAte) {
        this.repetirAte = repetirAte;
    }

    public LocalDateTime getDataHora() {
        return dataHora;
    }

    public void setDataHora(LocalDateTime dataHora) {
        this.dataHora = dataHora;
    }

    public Integer getDuracaoMinutos() {
        return duracaoMinutos;
    }

    public void setDuracaoMinutos(Integer duracaoMinutos) {
        this.duracaoMinutos = duracaoMinutos;
    }
}
