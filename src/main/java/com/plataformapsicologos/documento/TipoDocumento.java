package com.plataformapsicologos.documento;

// A tela não pergunta o tipo (o nome do arquivo já diz). Só separa o prontuário do resto;
// CONTRATO e TESTE continuam aqui por causa de registros já gravados.
public enum TipoDocumento {
    PRONTUARIO("Prontuário"),
    CONTRATO("Contrato"),
    TESTE("Teste"),
    OUTRO("Outro");

    private final String rotulo;

    TipoDocumento(String rotulo) {
        this.rotulo = rotulo;
    }

    public String getRotulo() {
        return rotulo;
    }
}
