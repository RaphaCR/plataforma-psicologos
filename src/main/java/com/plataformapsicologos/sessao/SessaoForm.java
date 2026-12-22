package com.plataformapsicologos.sessao;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;

import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

// Correção de uma sessão já concluída. Só os campos que a tela pode mudar (evita mass assignment).
public class SessaoForm {

    // Formato que o <input type="datetime-local"> envia e espera.
    private static final String FORMATO_DATA_HORA = "yyyy-MM-dd'T'HH:mm";

    @NotNull(message = "Informe a data e a hora")
    @PastOrPresent(message = "A sessão concluída não pode ser no futuro")
    @DateTimeFormat(pattern = FORMATO_DATA_HORA)
    private LocalDateTime dataHora;

    @NotNull(message = "Informe a duração")
    @Min(Sessao.DURACAO_MINIMA_MINUTOS)
    @Max(Sessao.DURACAO_MAXIMA_MINUTOS)
    private Integer duracaoMinutos = Sessao.DURACAO_PADRAO_MINUTOS;

    @NotNull
    private StatusSessao status = StatusSessao.REALIZADA;

    public static SessaoForm de(Sessao sessao) {
        SessaoForm form = new SessaoForm();
        form.setDataHora(sessao.getDataHora());
        form.setDuracaoMinutos(sessao.getDuracaoMinutos());
        form.setStatus(sessao.getStatus());
        return form;
    }

    // A tela não oferece "Agendada"; isto barra quem mandar o valor direto.
    @AssertTrue
    public boolean isStatusDeConclusao() {
        return status != StatusSessao.AGENDADA;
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

    public StatusSessao getStatus() {
        return status;
    }

    public void setStatus(StatusSessao status) {
        this.status = status;
    }
}
