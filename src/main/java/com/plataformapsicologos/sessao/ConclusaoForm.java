package com.plataformapsicologos.sessao;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;

// Data e duração não entram: vêm do atendimento marcado na agenda.
public class ConclusaoForm {

    @NotNull(message = "Escolha o atendimento")
    private Long sessaoId;

    @NotNull
    private StatusSessao status = StatusSessao.REALIZADA;

    public static ConclusaoForm da(Long sessaoId) {
        ConclusaoForm form = new ConclusaoForm();
        form.setSessaoId(sessaoId);
        return form;
    }

    // A tela não oferece "Agendada"; isto barra quem mandar o valor direto.
    @AssertTrue
    public boolean isStatusDeConclusao() {
        return status != StatusSessao.AGENDADA;
    }

    public Long getSessaoId() {
        return sessaoId;
    }

    public void setSessaoId(Long sessaoId) {
        this.sessaoId = sessaoId;
    }

    public StatusSessao getStatus() {
        return status;
    }

    public void setStatus(StatusSessao status) {
        this.status = status;
    }
}
