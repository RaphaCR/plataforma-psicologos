package com.plataformapsicologos.google;

import com.plataformapsicologos.SegurancaConfig;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(GoogleController.class)
@Import(SegurancaConfig.class)
class GoogleTelaTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ConexaoGoogleService conexaoService;

    @MockitoBean
    private GoogleCliente google;

    @Test
    void semCredenciaisExplicaOQueFalta() throws Exception {
        mockMvc.perform(get("/google"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Falta configurar")));
    }

    @Test
    void conectaComOStateDoProprioPedido() throws Exception {
        MockHttpSession sessao = new MockHttpSession();
        String state = pedirConexao(sessao);
        when(google.trocarCodigo(eq("codigo"), any())).thenReturn("refresh");

        mockMvc.perform(get("/google/retorno").session(sessao).param("code", "codigo").param("state", state))
                .andExpect(redirectedUrl("/google"));
        verify(conexaoService).conectar(1L, "refresh");

        // Uso único: repetir o mesmo endereço não vale.
        mockMvc.perform(get("/google/retorno").session(sessao).param("code", "codigo").param("state", state))
                .andExpect(flash().attributeExists("falha"));
    }

    @Test
    void recusaRetornoQueNaoSaiuDesteNavegador() throws Exception {
        MockHttpSession sessao = new MockHttpSession();
        pedirConexao(sessao);

        mockMvc.perform(get("/google/retorno").session(sessao).param("code", "do-atacante").param("state", "outro"))
                .andExpect(flash().attributeExists("falha"));
        mockMvc.perform(get("/google/retorno").param("code", "do-atacante").param("state", ""))
                .andExpect(flash().attributeExists("falha"));
        verify(google, never()).trocarCodigo(any(), any());
    }

    @Test
    void conectarEDesconectarExigemCsrf() throws Exception {
        mockMvc.perform(post("/google/conectar")).andExpect(status().isForbidden());
        mockMvc.perform(post("/google/desconectar")).andExpect(status().isForbidden());
    }

    // Exemplo do apêndice B da RFC 7636.
    @Test
    void desafioPkceSegueAEspecificacao() {
        assertEquals("E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM",
                GoogleController.desafio("dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk"));
    }

    private String pedirConexao(MockHttpSession sessao) throws Exception {
        when(google.isConfigurado()).thenReturn(true);
        when(google.enderecoDeAutorizacao(any(), any())).thenReturn("https://google.exemplo/auth");
        mockMvc.perform(post("/google/conectar").session(sessao).with(csrf()))
                .andExpect(redirectedUrl("https://google.exemplo/auth"));
        ArgumentCaptor<String> state = ArgumentCaptor.forClass(String.class);
        verify(google).enderecoDeAutorizacao(state.capture(), any());
        return state.getValue();
    }
}
