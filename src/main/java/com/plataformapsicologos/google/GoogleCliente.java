package com.plataformapsicologos.google;

import com.plataformapsicologos.google.GoogleException.Motivo;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

// Única classe que fala com o Google. Endereços fixos: nenhum vem do usuário (evita SSRF).
@Component
public class GoogleCliente {

    // A menor permissão que resolve: só a agenda que a plataforma criar, nunca as pessoais.
    static final String PERMISSAO = "https://www.googleapis.com/auth/calendar.app.created";

    private static final String NOME_DA_AGENDA = "Consultório";
    private static final int LEMBRETE_MINUTOS = 30;
    private static final Duration LIMITE_CONEXAO = Duration.ofSeconds(5);
    private static final Duration LIMITE_RESPOSTA = Duration.ofSeconds(15);
    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");
    private static final ParameterizedTypeReference<Map<String, Object>> MAPA = new ParameterizedTypeReference<>() {
    };

    // O que vai para o Google sobre um atendimento. Nada além disto sai da plataforma.
    public record Evento(String id, String titulo, LocalDateTime inicio, LocalDateTime fim) {
    }

    private record Resposta(int status, Map<String, Object> corpo) {

        boolean deuCerto() {
            return status >= 200 && status < 300;
        }
    }

    private final RestClient http;
    private final String clientId;
    private final String clientSecret;
    private final String urlDeRetorno;
    private final String urlAutorizacao;
    private final String urlToken;
    private final String urlRevogacao;
    private final String urlAgenda;

    public GoogleCliente(@Value("${app.google.client-id}") String clientId,
            @Value("${app.google.client-secret}") String clientSecret,
            @Value("${app.google.url-retorno}") String urlDeRetorno,
            @Value("${app.google.url-autorizacao:https://accounts.google.com/o/oauth2/v2/auth}") String urlAutorizacao,
            @Value("${app.google.url-token:https://oauth2.googleapis.com/token}") String urlToken,
            @Value("${app.google.url-revogacao:https://oauth2.googleapis.com/revoke}") String urlRevogacao,
            @Value("${app.google.url-agenda:https://www.googleapis.com/calendar/v3}") String urlAgenda) {
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.urlDeRetorno = urlDeRetorno;
        this.urlAutorizacao = urlAutorizacao;
        this.urlToken = urlToken;
        this.urlRevogacao = urlRevogacao;
        this.urlAgenda = urlAgenda;
        JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(LIMITE_CONEXAO)
                .followRedirects(HttpClient.Redirect.NEVER)
                .build());
        fabrica.setReadTimeout(LIMITE_RESPOSTA);
        this.http = RestClient.builder().requestFactory(fabrica).build();
    }

    public boolean isConfigurado() {
        return !clientId.isBlank() && !clientSecret.isBlank();
    }

    // Tela do Google onde a pessoa autoriza. "offline" pede o refresh token; "consent" garante
    // que ele venha de novo em uma reconexão.
    public String enderecoDeAutorizacao(String state, String desafioPkce) {
        return UriComponentsBuilder.fromUriString(urlAutorizacao)
                .queryParam("client_id", "{cliente}")
                .queryParam("redirect_uri", "{retorno}")
                .queryParam("response_type", "code")
                .queryParam("scope", "{permissao}")
                .queryParam("access_type", "offline")
                .queryParam("prompt", "consent")
                .queryParam("state", "{state}")
                .queryParam("code_challenge", "{desafio}")
                .queryParam("code_challenge_method", "S256")
                .encode()
                .buildAndExpand(clientId, urlDeRetorno, PERMISSAO, state, desafioPkce)
                .toUriString();
    }

    // Troca o código de uso único pelo refresh token.
    public String trocarCodigo(String codigo, String verificadorPkce) {
        Resposta resposta = pedirToken(Map.of(
                "grant_type", "authorization_code",
                "code", codigo,
                "code_verifier", verificadorPkce,
                "redirect_uri", urlDeRetorno));
        // Na tela do Google dá para desmarcar a permissão: sem ela, nada funcionaria depois.
        boolean permitiu = Arrays.asList(texto(resposta, "scope").split(" ")).contains(PERMISSAO);
        String refreshToken = texto(resposta, "refresh_token");
        if (!resposta.deuCerto() || !permitiu || refreshToken.isBlank()) {
            throw new GoogleException(Motivo.SEM_AUTORIZACAO, "Autorização incompleta, status " + resposta.status());
        }
        return refreshToken;
    }

    public String novoAccessToken(String refreshToken) {
        Resposta resposta = pedirToken(Map.of("grant_type", "refresh_token", "refresh_token", refreshToken));
        if ("invalid_grant".equals(texto(resposta, "error"))) {
            throw new GoogleException(Motivo.SEM_AUTORIZACAO, "O Google recusou o token");
        }
        exigirSucesso(resposta, "renovar o token");
        return texto(resposta, "access_token");
    }

    public void revogar(String refreshToken) {
        exigirSucesso(enviarFormulario(urlRevogacao, Map.of("token", refreshToken)), "revogar o acesso");
    }

    public String criarAgenda(String accessToken) {
        Resposta resposta = chamar(HttpMethod.POST, "/calendars", accessToken,
                Map.of("summary", NOME_DA_AGENDA, "timeZone", ZoneId.systemDefault().getId()));
        exigirSucesso(resposta, "criar a agenda");
        return texto(resposta, "id");
    }

    // Cria ou atualiza. O id é sempre o mesmo para a mesma sessão, então repetir o envio não duplica.
    public void gravarEvento(String accessToken, String agendaId, Evento evento) {
        Map<String, Object> corpo = corpoDo(evento);
        Resposta resposta = chamar(HttpMethod.PUT, "/calendars/{agenda}/events/{evento}", accessToken, corpo,
                agendaId, evento.id());
        if (resposta.status() == 404) {
            resposta = chamar(HttpMethod.POST, "/calendars/{agenda}/events", accessToken, corpo, agendaId);
            if (resposta.status() == 404) {
                throw new GoogleException(Motivo.AGENDA_APAGADA, "Agenda não encontrada no Google");
            }
        }
        exigirSucesso(resposta, "gravar o evento");
    }

    // 404 e 410: já não existe lá, que é o que se queria.
    public void apagarEvento(String accessToken, String agendaId, String eventoId) {
        Resposta resposta = chamar(HttpMethod.DELETE, "/calendars/{agenda}/events/{evento}", accessToken, null,
                agendaId, eventoId);
        if (resposta.status() != 404 && resposta.status() != 410) {
            exigirSucesso(resposta, "apagar o evento");
        }
    }

    private static Map<String, Object> corpoDo(Evento evento) {
        String fuso = ZoneId.systemDefault().getId();
        return Map.of(
                "id", evento.id(),
                "status", "confirmed",
                "summary", evento.titulo(),
                "visibility", "private",
                "start", Map.of("dateTime", evento.inicio().format(DATA_HORA), "timeZone", fuso),
                "end", Map.of("dateTime", evento.fim().format(DATA_HORA), "timeZone", fuso),
                "reminders", Map.of("useDefault", false,
                        "overrides", List.of(Map.of("method", "popup", "minutes", LEMBRETE_MINUTOS))));
    }

    private Resposta pedirToken(Map<String, String> campos) {
        MultiValueMap<String, String> formulario = new LinkedMultiValueMap<>();
        formulario.setAll(campos);
        formulario.add("client_id", clientId);
        formulario.add("client_secret", clientSecret);
        return enviarFormulario(urlToken, formulario);
    }

    private Resposta enviarFormulario(String url, Map<String, String> campos) {
        MultiValueMap<String, String> formulario = new LinkedMultiValueMap<>();
        formulario.setAll(campos);
        return enviarFormulario(url, formulario);
    }

    private Resposta enviarFormulario(String url, MultiValueMap<String, String> formulario) {
        return executar(http.post().uri(URI.create(url))
                .contentType(MediaType.APPLICATION_FORM_URLENCODED).body(formulario));
    }

    private Resposta chamar(HttpMethod metodo, String caminho, String accessToken, Object corpo, Object... partes) {
        RestClient.RequestBodySpec pedido = http.method(metodo).uri(urlAgenda + caminho, partes)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken);
        if (corpo != null) {
            pedido.contentType(MediaType.APPLICATION_JSON).body(corpo);
        }
        return executar(pedido);
    }

    private static Resposta executar(RestClient.RequestHeadersSpec<?> pedido) {
        try {
            return pedido.exchange((enviado, recebido) -> {
                MediaType tipo = recebido.getHeaders().getContentType();
                boolean json = tipo != null && MediaType.APPLICATION_JSON.isCompatibleWith(tipo);
                Map<String, Object> corpo = json ? recebido.bodyTo(MAPA) : null;
                return new Resposta(recebido.getStatusCode().value(), corpo == null ? Map.of() : corpo);
            });
        } catch (RestClientException e) {
            // Sem a causa: a mensagem original pode trazer pedaços da resposta.
            throw new GoogleException(Motivo.TEMPORARIO, "Sem resposta do Google: " + e.getClass().getSimpleName());
        }
    }

    private static void exigirSucesso(Resposta resposta, String acao) {
        if (!resposta.deuCerto()) {
            throw new GoogleException(Motivo.TEMPORARIO, "Falha ao " + acao + ", status " + resposta.status());
        }
    }

    private static String texto(Resposta resposta, String campo) {
        return resposta.corpo().get(campo) instanceof String valor ? valor : "";
    }
}
