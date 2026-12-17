package com.plataformapsicologos.documento;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FormatoArquivoTest {

    private static final byte[] PDF = "%PDF-1.7 teste".getBytes(StandardCharsets.US_ASCII);

    @Test
    void aceitaPdfComExtensaoEmMaiusculas() {
        assertEquals(FormatoArquivo.PDF, FormatoArquivo.identificar("Contrato.PDF", PDF));
    }

    @Test
    void aceitaDocx() throws IOException {
        assertEquals(FormatoArquivo.DOCX,
                FormatoArquivo.identificar("prontuario.docx", zip("word/document.xml")));
    }

    @Test
    void recusaExtensaoForaDaLista() {
        assertThrows(ArquivoInvalidoException.class, () -> FormatoArquivo.identificar("virus.exe", PDF));
    }

    @Test
    void recusaConteudoQueNaoBateComAExtensao() {
        assertThrows(ArquivoInvalidoException.class, () -> FormatoArquivo.identificar("foto.png", PDF));
    }

    @Test
    void recusaDocxComMacro() throws IOException {
        byte[] comMacro = zip("word/document.xml", "word/vbaProject.bin");

        assertThrows(ArquivoInvalidoException.class, () -> FormatoArquivo.identificar("a.docx", comMacro));
    }

    @Test
    void recusaZipQualquerRenomeadoParaDocx() throws IOException {
        byte[] outro = zip("leia-me.txt");

        assertThrows(ArquivoInvalidoException.class, () -> FormatoArquivo.identificar("a.docx", outro));
    }

    private static byte[] zip(String... nomes) throws IOException {
        ByteArrayOutputStream saida = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(saida)) {
            for (String nome : nomes) {
                zip.putNextEntry(new ZipEntry(nome));
                zip.write('x');
                zip.closeEntry();
            }
        }
        return saida.toByteArray();
    }
}
