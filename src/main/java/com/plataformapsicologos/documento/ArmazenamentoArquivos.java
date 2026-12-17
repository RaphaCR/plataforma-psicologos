package com.plataformapsicologos.documento;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.UUID;

// Grava os arquivos no disco criptografados (AES-256-GCM, IV aleatório), numa pasta fora do projeto.
// No disco o nome é um código gerado aqui: o nome enviado pelo usuário nunca vira caminho.
@Component
public class ArmazenamentoArquivos {

    private static final int CHAVE_BYTES = 32;
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;
    private static final SecureRandom ALEATORIO = new SecureRandom();

    private final Path pasta;
    private final SecretKeySpec chave;

    public ArmazenamentoArquivos(@Value("${app.arquivos.pasta}") String pasta,
            @Value("${app.cpf.chave}") String chaveBase64) {
        byte[] chaveMestra = Base64.getDecoder().decode(chaveBase64);
        if (chaveMestra.length != CHAVE_BYTES) {
            throw new IllegalStateException("CPF_CHAVE deve ter 32 bytes em Base64");
        }
        this.pasta = Path.of(pasta).toAbsolutePath().normalize();
        // Chave derivada: cada uso da chave mestra tem a sua.
        this.chave = new SecretKeySpec(derivar(chaveMestra, "arquivos"), "AES");
    }

    // Devolve o código com que o arquivo foi salvo.
    public String salvar(byte[] conteudo) {
        String codigo = UUID.randomUUID().toString();
        byte[] iv = new byte[IV_BYTES];
        ALEATORIO.nextBytes(iv);
        byte[] cifrado = aplicarCifra(Cipher.ENCRYPT_MODE, codigo, iv, conteudo);

        byte[] resultado = Arrays.copyOf(iv, IV_BYTES + cifrado.length);
        System.arraycopy(cifrado, 0, resultado, IV_BYTES, cifrado.length);
        try {
            Files.createDirectories(pasta);
            Files.write(caminho(codigo), resultado);
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao gravar o arquivo", e);
        }
        return codigo;
    }

    public byte[] ler(String codigo) {
        Path origem = caminho(codigo);
        try {
            byte[] dados = Files.readAllBytes(origem);
            byte[] iv = Arrays.copyOf(dados, IV_BYTES);
            byte[] cifrado = Arrays.copyOfRange(dados, IV_BYTES, dados.length);
            return aplicarCifra(Cipher.DECRYPT_MODE, codigo, iv, cifrado);
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao ler o arquivo", e);
        }
    }

    public void excluir(String codigo) {
        try {
            Files.deleteIfExists(caminho(codigo));
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao excluir o arquivo", e);
        }
    }

    // fromString recusa qualquer coisa que não seja um código nosso (ex.: "../").
    private Path caminho(String codigo) {
        return pasta.resolve(UUID.fromString(codigo).toString());
    }

    // O código entra como dado autenticado: trocar um arquivo pelo outro no disco é detectado.
    private byte[] aplicarCifra(int modo, String codigo, byte[] iv, byte[] entrada) {
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(modo, chave, new GCMParameterSpec(TAG_BITS, iv));
            cipher.updateAAD(codigo.getBytes(StandardCharsets.UTF_8));
            return cipher.doFinal(entrada);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Falha ao processar arquivo criptografado", e);
        }
    }

    private static byte[] derivar(byte[] chaveMestra, String rotulo) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(chaveMestra, "HmacSHA256"));
            return mac.doFinal(rotulo.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Falha ao derivar a chave", e);
        }
    }
}
