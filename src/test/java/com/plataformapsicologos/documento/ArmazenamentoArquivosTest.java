package com.plataformapsicologos.documento;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ArmazenamentoArquivosTest {

    // Chave só de teste (32 bytes zerados).
    private static final String CHAVE = Base64.getEncoder().encodeToString(new byte[32]);
    private static final byte[] CONTEUDO = "texto clinico ficticio".getBytes(StandardCharsets.UTF_8);

    @TempDir
    Path pasta;

    @Test
    void gravaCriptografadoELeDeVolta() throws IOException {
        ArmazenamentoArquivos armazenamento = new ArmazenamentoArquivos(pasta.toString(), CHAVE);

        String codigo = armazenamento.salvar(CONTEUDO);

        String noDisco = Files.readString(pasta.resolve(codigo), StandardCharsets.ISO_8859_1);
        assertFalse(noDisco.contains("clinico"));
        assertArrayEquals(CONTEUDO, armazenamento.ler(codigo));
    }

    @Test
    void detectaArquivoTrocadoNoDisco() throws IOException {
        ArmazenamentoArquivos armazenamento = new ArmazenamentoArquivos(pasta.toString(), CHAVE);
        String primeiro = armazenamento.salvar(CONTEUDO);
        String segundo = armazenamento.salvar(CONTEUDO);
        Files.write(pasta.resolve(primeiro), Files.readAllBytes(pasta.resolve(segundo)));

        assertThrows(IllegalStateException.class, () -> armazenamento.ler(primeiro));
    }

    @Test
    void recusaCaminhoNoLugarDoCodigo() {
        ArmazenamentoArquivos armazenamento = new ArmazenamentoArquivos(pasta.toString(), CHAVE);

        assertThrows(IllegalArgumentException.class, () -> armazenamento.ler("../segredo"));
    }
}
