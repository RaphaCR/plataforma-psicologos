package com.plataformapsicologos.paciente;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

// Criptografa texto livre sensível (observações clínicas) ao gravar e descriptografa ao ler.
// AES-256-GCM com IV ALEATÓRIO: o mesmo texto gera um resultado diferente a cada gravação,
// então quem olha o banco não descobre nem que duas observações são iguais.
// (O CPF usa IV fixo de propósito, para o unique funcionar. Aqui não há busca nem unique.)
@Component
@Converter
public class TextoCriptografadoConverter implements AttributeConverter<String, String> {

    private static final int CHAVE_BYTES = 32;
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;
    private static final SecureRandom ALEATORIO = new SecureRandom();

    private final SecretKeySpec chave;

    // Mesma chave mestra do CPF, mas derivada com outro rótulo: cada uso tem sua própria chave.
    public TextoCriptografadoConverter(@Value("${app.cpf.chave}") String chaveBase64) {
        byte[] chaveMestra = Base64.getDecoder().decode(chaveBase64);
        if (chaveMestra.length != CHAVE_BYTES) {
            throw new IllegalStateException("CPF_CHAVE deve ter 32 bytes em Base64");
        }
        this.chave = new SecretKeySpec(hmac(chaveMestra, "texto-livre"), "AES");
    }

    @Override
    public String convertToDatabaseColumn(String texto) {
        if (texto == null) {
            return null;
        }
        byte[] iv = new byte[IV_BYTES];
        ALEATORIO.nextBytes(iv);
        byte[] cifrado = aplicarCifra(Cipher.ENCRYPT_MODE, iv, texto.getBytes(StandardCharsets.UTF_8));

        // Guarda o IV junto: ele não é segredo, só não pode se repetir com a mesma chave.
        byte[] resultado = Arrays.copyOf(iv, IV_BYTES + cifrado.length);
        System.arraycopy(cifrado, 0, resultado, IV_BYTES, cifrado.length);
        return Base64.getEncoder().encodeToString(resultado);
    }

    @Override
    public String convertToEntityAttribute(String valorNoBanco) {
        if (valorNoBanco == null) {
            return null;
        }
        byte[] dados = Base64.getDecoder().decode(valorNoBanco);
        byte[] iv = Arrays.copyOf(dados, IV_BYTES);
        byte[] cifrado = Arrays.copyOfRange(dados, IV_BYTES, dados.length);
        return new String(aplicarCifra(Cipher.DECRYPT_MODE, iv, cifrado), StandardCharsets.UTF_8);
    }

    // A mensagem de erro nunca inclui o texto: ele é dado de saúde.
    private byte[] aplicarCifra(int modo, byte[] iv, byte[] entrada) {
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(modo, chave, new GCMParameterSpec(TAG_BITS, iv));
            return cipher.doFinal(entrada);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Falha ao processar texto criptografado", e);
        }
    }

    private static byte[] hmac(byte[] chave, String texto) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(chave, "HmacSHA256"));
            return mac.doFinal(texto.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Falha ao derivar a chave", e);
        }
    }
}
