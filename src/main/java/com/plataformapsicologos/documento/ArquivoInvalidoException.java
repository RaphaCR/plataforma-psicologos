package com.plataformapsicologos.documento;

// A mensagem vai para a tela: nunca incluir o nome nem o conteúdo do arquivo.
public class ArquivoInvalidoException extends RuntimeException {

    public ArquivoInvalidoException(String mensagem) {
        super(mensagem);
    }
}
