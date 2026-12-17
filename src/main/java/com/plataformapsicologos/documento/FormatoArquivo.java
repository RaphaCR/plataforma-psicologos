package com.plataformapsicologos.documento;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

// Formatos aceitos (lista de permitidos). A extensão E o conteúdo precisam bater:
// só a extensão qualquer um troca renomeando o arquivo.
public enum FormatoArquivo {
    PDF("application/pdf", List.of(".pdf"), new int[] { '%', 'P', 'D', 'F', '-' }),
    DOCX("application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            List.of(".docx"), new int[] { 'P', 'K', 3, 4 }),
    JPG("image/jpeg", List.of(".jpg", ".jpeg"), new int[] { 0xFF, 0xD8, 0xFF }),
    PNG("image/png", List.of(".png"), new int[] { 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n' });

    private static final String MENSAGEM = "Arquivo não aceito. Envie PDF, DOCX, JPG ou PNG.";
    // DOCX é um zip: limite do tamanho descompactado, contra "zip bomb".
    private static final long DESCOMPACTADO_MAXIMO = 100L * 1024 * 1024;

    private final String tipoMime;
    private final List<String> extensoes;
    private final int[] assinatura;

    FormatoArquivo(String tipoMime, List<String> extensoes, int[] assinatura) {
        this.tipoMime = tipoMime;
        this.extensoes = extensoes;
        this.assinatura = assinatura;
    }

    public String getTipoMime() {
        return tipoMime;
    }

    public static FormatoArquivo identificar(String nome, byte[] conteudo) {
        String minusculo = nome.toLowerCase(Locale.ROOT);
        FormatoArquivo formato = Arrays.stream(values())
                .filter(f -> f.extensoes.stream().anyMatch(minusculo::endsWith))
                .findFirst()
                .orElseThrow(() -> new ArquivoInvalidoException(MENSAGEM));
        if (!formato.temAssinatura(conteudo) || (formato == DOCX && !ehDocumentoWordSemMacro(conteudo))) {
            throw new ArquivoInvalidoException(MENSAGEM);
        }
        return formato;
    }

    private boolean temAssinatura(byte[] conteudo) {
        if (conteudo.length < assinatura.length) {
            return false;
        }
        for (int i = 0; i < assinatura.length; i++) {
            if (conteudo[i] != (byte) assinatura[i]) {
                return false;
            }
        }
        return true;
    }

    private static boolean ehDocumentoWordSemMacro(byte[] conteudo) {
        boolean temDocumento = false;
        long total = 0;
        byte[] bloco = new byte[8192];
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(conteudo))) {
            for (ZipEntry entrada = zip.getNextEntry(); entrada != null; entrada = zip.getNextEntry()) {
                String nome = entrada.getName().toLowerCase(Locale.ROOT);
                if (nome.endsWith("vbaproject.bin")) {
                    return false;
                }
                temDocumento |= nome.equals("word/document.xml");
                for (int lidos = zip.read(bloco); lidos != -1; lidos = zip.read(bloco)) {
                    total += lidos;
                    if (total > DESCOMPACTADO_MAXIMO) {
                        return false;
                    }
                }
            }
        } catch (IOException | IllegalArgumentException e) {
            return false;
        }
        return temDocumento;
    }
}
