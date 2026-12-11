package com.plataformapsicologos.paciente;

// O psicólogo já tem um paciente com esse CPF. O controller mostra a mensagem no campo CPF.
public class CpfDuplicadoException extends RuntimeException {

    public CpfDuplicadoException() {
        super("Já existe um paciente com esse CPF");
    }
}
