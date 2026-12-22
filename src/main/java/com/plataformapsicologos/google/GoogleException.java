package com.plataformapsicologos.google;

// Mensagens sem token nem dado de paciente: elas vão para o log.
public class GoogleException extends RuntimeException {

    public enum Motivo {
        // Fora do ar, limite de uso, resposta inesperada: tentar de novo depois.
        TEMPORARIO,
        // O psicólogo tirou o acesso ou o token venceu: só autorizando de novo.
        SEM_AUTORIZACAO,
        // A agenda "Consultório" foi apagada no Google.
        AGENDA_APAGADA
    }

    private final Motivo motivo;

    public GoogleException(Motivo motivo, String mensagem) {
        super(mensagem);
        this.motivo = motivo;
    }

    public Motivo getMotivo() {
        return motivo;
    }
}
