package com.plataformapsicologos.paciente;

// Prontuário tem guarda obrigatória: paciente com histórico só pode ser inativado.
public class PacienteComHistoricoException extends RuntimeException {

    public PacienteComHistoricoException() {
        super("Este paciente tem sessões ou documentos e não pode ser excluído. Marque como inativo.");
    }
}
