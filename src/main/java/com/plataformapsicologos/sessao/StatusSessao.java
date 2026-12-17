package com.plataformapsicologos.sessao;

// "Agendada" entra só na etapa 3 (Agenda).
public enum StatusSessao {
    REALIZADA("Realizada"),
    FALTOU("Faltou"),
    REAGENDADA("Reagendada");

    private final String rotulo;

    StatusSessao(String rotulo) {
        this.rotulo = rotulo;
    }

    public String getRotulo() {
        return rotulo;
    }
}
