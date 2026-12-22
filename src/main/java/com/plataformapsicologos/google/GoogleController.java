package com.plataformapsicologos.google;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

// Conectar e desconectar o Google Agenda (OAuth 2.0, código de autorização com PKCE).
@Controller
@RequestMapping("/google")
public class GoogleController {

    // Provisório até o login.
    private static final Long PSICOLOGO_ID = 1L;
    private static final String TELA = "redirect:/google";
    private static final String PEDIDO = "pedidoGoogle";
    private static final Duration VALIDADE_DO_PEDIDO = Duration.ofMinutes(10);
    private static final int BYTES_ALEATORIOS = 32;
    private static final SecureRandom ALEATORIO = new SecureRandom();

    // Fica na sessão enquanto a pessoa está na tela do Google.
    record Pedido(String state, String verificador, Instant criadoEm) implements Serializable {
    }

    private final ConexaoGoogleService conexaoService;
    private final GoogleCliente google;

    public GoogleController(ConexaoGoogleService conexaoService, GoogleCliente google) {
        this.conexaoService = conexaoService;
        this.google = google;
    }

    @GetMapping
    String ver(Model model) {
        model.addAttribute("configurado", google.isConfigurado());
        model.addAttribute("conectado", conexaoService.buscar(PSICOLOGO_ID).isPresent());
        model.addAttribute("precisaReconectar", conexaoService.precisaReconectar(PSICOLOGO_ID));
        model.addAttribute("pendentes", conexaoService.pendentes(PSICOLOGO_ID));
        return "google/conexao";
    }

    @PostMapping("/conectar")
    String conectar(HttpSession sessao) {
        if (!google.isConfigurado()) {
            return TELA;
        }
        Pedido pedido = new Pedido(textoAleatorio(), textoAleatorio(), Instant.now());
        sessao.setAttribute(PEDIDO, pedido);
        return "redirect:" + google.enderecoDeAutorizacao(pedido.state(), desafio(pedido.verificador()));
    }

    // O Google devolve a pessoa aqui. O state prova que o pedido saiu deste navegador: sem ele,
    // alguém poderia conectar a agenda DELE à plataforma e receber os atendimentos.
    @GetMapping("/retorno")
    String retorno(@RequestParam(defaultValue = "") String code, @RequestParam(defaultValue = "") String state,
            HttpSession sessao, RedirectAttributes redirecionamento) {
        Pedido pedido = (Pedido) sessao.getAttribute(PEDIDO);
        sessao.removeAttribute(PEDIDO); // uso único
        if (!valido(pedido, state)) {
            redirecionamento.addFlashAttribute("falha",
                    "Não foi possível confirmar o pedido. Clique em Conectar e tente de novo.");
            return TELA;
        }
        if (code.isBlank()) {
            redirecionamento.addFlashAttribute("falha", "A autorização não foi concluída no Google.");
            return TELA;
        }
        try {
            conexaoService.conectar(PSICOLOGO_ID, google.trocarCodigo(code, pedido.verificador()));
            redirecionamento.addFlashAttribute("sucesso", "Google Agenda conectado.");
        } catch (GoogleException e) {
            redirecionamento.addFlashAttribute("falha",
                    "O Google não liberou o acesso. Tente de novo e deixe marcada a permissão da agenda.");
        }
        return TELA;
    }

    @PostMapping("/desconectar")
    String desconectar(RedirectAttributes redirecionamento) {
        if (conexaoService.desconectar(PSICOLOGO_ID)) {
            redirecionamento.addFlashAttribute("sucesso", "Google Agenda desconectado.");
        } else {
            redirecionamento.addFlashAttribute("falha", "Desconectado aqui, mas o Google não respondeu. "
                    + "Remova o acesso também em myaccount.google.com/permissions.");
        }
        return TELA;
    }

    private static boolean valido(Pedido pedido, String state) {
        return pedido != null
                && pedido.criadoEm().plus(VALIDADE_DO_PEDIDO).isAfter(Instant.now())
                && MessageDigest.isEqual(bytes(pedido.state()), bytes(state));
    }

    private static String textoAleatorio() {
        byte[] aleatorio = new byte[BYTES_ALEATORIOS];
        ALEATORIO.nextBytes(aleatorio);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(aleatorio);
    }

    // PKCE: o Google recebe só o hash; o original é mostrado na troca do código.
    static String desafio(String verificador) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(bytes(verificador));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponível", e);
        }
    }

    private static byte[] bytes(String texto) {
        return texto.getBytes(StandardCharsets.UTF_8);
    }
}
