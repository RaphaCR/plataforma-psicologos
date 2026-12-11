package com.plataformapsicologos.paciente;

import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CpfCriptografadoConverterTest {

    // Chave e CPF fictícios, só para teste.
    private static final String CHAVE = Base64.getEncoder().encodeToString(new byte[32]);
    private static final String CPF = "52998224725";

    private final CpfCriptografadoConverter converter = new CpfCriptografadoConverter(CHAVE);

    @Test
    void cifraEDecifraOCpf() {
        String noBanco = converter.convertToDatabaseColumn(CPF);

        assertNotEquals(CPF, noBanco);
        assertEquals(CPF, converter.convertToEntityAttribute(noBanco));
    }

    @Test
    void mesmoCpfGeraMesmoTextoCifrado() {
        assertEquals(converter.convertToDatabaseColumn(CPF), converter.convertToDatabaseColumn(CPF));
    }

    @Test
    void recusaChaveCurta() {
        String chaveCurta = Base64.getEncoder().encodeToString(new byte[16]);

        assertThrows(IllegalStateException.class, () -> new CpfCriptografadoConverter(chaveCurta));
    }
}
