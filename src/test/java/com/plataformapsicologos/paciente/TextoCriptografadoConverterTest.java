package com.plataformapsicologos.paciente;

import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TextoCriptografadoConverterTest {

    // Chave e texto fictícios, só para teste.
    private static final String CHAVE = Base64.getEncoder().encodeToString(new byte[32]);
    private static final String TEXTO = "Primeira sessão: queixa de ansiedade. Acentuação: çãé.";

    private final TextoCriptografadoConverter converter = new TextoCriptografadoConverter(CHAVE);

    @Test
    void cifraEDecifraOTexto() {
        String noBanco = converter.convertToDatabaseColumn(TEXTO);

        assertFalse(noBanco.contains("ansiedade"));
        assertEquals(TEXTO, converter.convertToEntityAttribute(noBanco));
    }

    @Test
    void mesmoTextoGeraCifradoDiferente() {
        // IV aleatório: no banco não dá para ver que duas observações são iguais.
        assertNotEquals(converter.convertToDatabaseColumn(TEXTO), converter.convertToDatabaseColumn(TEXTO));
    }

    @Test
    void textoNuloContinuaNulo() {
        assertNull(converter.convertToDatabaseColumn(null));
        assertNull(converter.convertToEntityAttribute(null));
    }

    @Test
    void chaveDoCpfNaoAbreObservacoes() {
        // Chaves derivadas diferentes: mesmo com a mesma chave mestra, uma não decifra a outra.
        String cifradoComoCpf = new CpfCriptografadoConverter(CHAVE).convertToDatabaseColumn(TEXTO);

        assertThrows(IllegalStateException.class, () -> converter.convertToEntityAttribute(cifradoComoCpf));
    }
}
