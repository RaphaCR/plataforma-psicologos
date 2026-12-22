package com.plataformapsicologos.sessao;

import java.util.Arrays;
import java.util.List;

// Status novo aqui exige atualizar o CHECK da tabela sessoes (veja a pasta banco/).
public enum StatusSessao {
    AGENDADA("Agendada", true),
    REALIZADA("Realizada", true),
    FALTOU("Faltou", false),
    REAGENDADA("Reagendada", false);

    private final String rotulo;
    private final boolean ocupaHorario;

    StatusSessao(String rotulo, boolean ocupaHorario) {
        this.rotulo = rotulo;
        this.ocupaHorario = ocupaHorario;
    }

    // Os que a tela de concluir sessão oferece: "Agendada" só nasce na Agenda.
    public static List<StatusSessao> deConclusao() {
        return Arrays.stream(values()).filter(status -> status != AGENDADA).toList();
    }

    public String getRotulo() {
        return rotulo;
    }

    public boolean isOcupaHorario() {
        return ocupaHorario;
    }
}
