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
import java.util.Arrays;
import java.util.Base64;

// Criptografa o CPF ao gravar no banco e descriptografa ao ler (AES-256-GCM).
@Component
@Converter
public class CpfCriptografadoConverter implements AttributeConverter<String, String> {

    private static final int CHAVE_BYTES = 32;
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;

    private final SecretKeySpec chaveCifra;
    private final SecretKeySpec chaveIv;

    public CpfCriptografadoConverter(@Value("${app.cpf.chave}") String chaveBase64) {
        byte[] chaveMestra = Base64.getDecoder().decode(chaveBase64);
        if (chaveMestra.length != CHAVE_BYTES) {
            throw new IllegalStateException("CPF_CHAVE deve ter 32 bytes em Base64");
        }
        // Duas chaves derivadas: uma para cifrar, outra para gerar o IV.
        this.chaveCifra = new SecretKeySpec(hmac(chaveMestra, "cifra"), "AES");
        this.chaveIv = new SecretKeySpec(hmac(chaveMestra, "iv"), "HmacSHA256");
    }

    @Override
    public String convertToDatabaseColumn(String cpf) {
        if (cpf == null) {
            return null;
        }
        // IV calculado a partir do CPF: o mesmo CPF gera sempre o mesmo texto cifrado,
        // e assim o unique do banco continua funcionando.
        byte[] iv = Arrays.copyOf(hmac(chaveIv.getEncoded(), cpf), IV_BYTES);
        byte[] cifrado = aplicarCifra(Cipher.ENCRYPT_MODE, iv, cpf.getBytes(StandardCharsets.UTF_8));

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

    private byte[] aplicarCifra(int modo, byte[] iv, byte[] entrada) {
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(modo, chaveCifra, new GCMParameterSpec(TAG_BITS, iv));
            return cipher.doFinal(entrada);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Falha ao processar o CPF", e);
        }
    }

    private static byte[] hmac(byte[] chave, String texto) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(chave, "HmacSHA256"));
            return mac.doFinal(texto.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Falha ao processar o CPF", e);
        }
    }
}
