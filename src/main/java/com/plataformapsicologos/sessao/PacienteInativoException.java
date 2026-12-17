package com.plataformapsicologos.sessao;

public class PacienteInativoException extends RuntimeException {

    public PacienteInativoException() {
        super("Paciente inativo: reative o cadastro para registrar uma sessão.");
    }
}
