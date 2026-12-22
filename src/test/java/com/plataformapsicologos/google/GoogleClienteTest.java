package com.plataformapsicologos.google;

import com.plataformapsicologos.google.GoogleException.Motivo;

import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Servidor HTTP de verdade no lugar do Google: confere o que sai e como cada resposta é tratada.
class GoogleClienteTest {

    private static final GoogleCliente.Evento EVENTO = new GoogleCliente.Evento("sessao7", "Atendimento: Ana",
            LocalDateTime.of(2027, 1, 4, 10, 0), LocalDateTime.of(2027, 1, 4, 10, 50));

    private record Resposta(int status, String corpo) {
    }

    private final List<String> pedidos = new ArrayList<>();
    private final Deque<Resposta> respostas = new ArrayDeque<>();
    private HttpServer servidor;
    private GoogleCliente google;

    @BeforeEach
    void ligar() throws IOException {
        servidor = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        servidor.createContext("/", troca -> {
            String corpo = new String(troca.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            pedidos.add(troca.getRequestMethod() + " " + troca.getRequestURI() + " " + corpo);
            Resposta resposta = respostas.remove();
            byte[] bytes = resposta.corpo().getBytes(StandardCharsets.UTF_8);
            troca.getResponseHeaders().add("Content-Type", "application/json; charset=UTF-8");
            troca.sendResponseHeaders(resposta.status(), bytes.length == 0 ? -1 : bytes.length);
            troca.getResponseBody().write(bytes);
            troca.close();
        });
        servidor.start();
        String base = "http://" + servidor.getAddress().getHostString() + ":" + servidor.getAddress().getPort();
        google = new GoogleCliente("cliente", "segredo", "http://localhost:8080/google/retorno", base + "/auth",
                base + "/token", base + "/revoke", base);
    }

    @AfterEach
    void desligar() {
        servidor.stop(0);
    }

    @Test
    void trocaOCodigoPeloRefreshToken() {
        responder(200, "{\"refresh_token\":\"r1\",\"access_token\":\"a1\",\"scope\":\"" + GoogleCliente.PERMISSAO + "\"}");

        assertEquals("r1", google.trocarCodigo("codigo", "verificador"));
        assertTrue(pedidos.getFirst().contains("code_verifier=verificador"));
    }

    @Test
    void recusaQuandoAPermissaoFoiDesmarcada() {
        responder(200, "{\"refresh_token\":\"r1\",\"scope\":\"openid\"}");

        assertEquals(Motivo.SEM_AUTORIZACAO, motivo(() -> google.trocarCodigo("codigo", "verificador")));
    }

    @Test
    void separaTokenRecusadoDeGoogleForaDoAr() {
        responder(400, "{\"error\":\"invalid_grant\"}");
        assertEquals(Motivo.SEM_AUTORIZACAO, motivo(() -> google.novoAccessToken("r1")));

        responder(503, "");
        assertEquals(Motivo.TEMPORARIO, motivo(() -> google.novoAccessToken("r1")));
    }

    @Test
    void criaOEventoQuandoEleAindaNaoExiste() {
        responder(404, "{}");
        responder(200, "{}");

        google.gravarEvento("a1", "agenda@x", EVENTO);

        assertTrue(pedidos.get(0).startsWith("PUT /calendars/agenda%40x/events/sessao7")
                || pedidos.get(0).startsWith("PUT /calendars/agenda@x/events/sessao7"), pedidos.get(0));
        assertTrue(pedidos.get(1).startsWith("POST /calendars/"));
        assertTrue(pedidos.get(1).contains("\"summary\":\"Atendimento: Ana\""));
        assertTrue(pedidos.get(1).contains("2027-01-04T10:50:00"));
    }

    @Test
    void percebeQueAAgendaFoiApagada() {
        responder(404, "{}");
        responder(404, "{}");

        assertEquals(Motivo.AGENDA_APAGADA, motivo(() -> google.gravarEvento("a1", "agenda", EVENTO)));
    }

    @Test
    void apagarOQueJaNaoExisteNaoEErro() {
        responder(204, "");
        google.apagarEvento("a1", "agenda", "sessao7");
        responder(410, "{}");
        google.apagarEvento("a1", "agenda", "sessao7");

        assertEquals(2, pedidos.size());
    }

    @Test
    void semServidorETemporarioESemVazarToken() {
        servidor.stop(0);

        GoogleException erro = assertThrows(GoogleException.class, () -> google.novoAccessToken("token-secreto"));
        assertEquals(Motivo.TEMPORARIO, erro.getMotivo());
        assertFalse(erro.getMessage().contains("token-secreto"));
    }

    private void responder(int status, String corpo) {
        respostas.add(new Resposta(status, corpo));
    }

    private static Motivo motivo(Runnable acao) {
        return assertThrows(GoogleException.class, acao::run).getMotivo();
    }
}
