package com.plataformapsicologos.sessao;

import com.plataformapsicologos.SegurancaConfig;
import com.plataformapsicologos.paciente.Paciente;
import com.plataformapsicologos.psicologo.Psicologo;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(FicharioController.class)
@Import(SegurancaConfig.class)
class FicharioCsrfTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SessaoService sessaoService;

    private final Paciente paciente = new Paciente(mock(Psicologo.class), "Ana Ficticia", "52998224725");

    @Test
    void listaMostraAFichaEOTokenDoEnvio() throws Exception {
        when(sessaoService.ficharios(1L, "", true))
                .thenReturn(List.of(new SessaoService.Fichario(paciente, List.of(), List.of(), List.of(), 0)));

        mockMvc.perform(get("/sessoes"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Ana Ficticia")))
                .andExpect(content().string(containsString("name=\"_csrf\"")));
    }

    @Test
    void formularioDeConclusaoAbre() throws Exception {
        when(sessaoService.buscarPaciente(1L, 10L)).thenReturn(paciente);
        when(sessaoService.paraConcluir(1L, 10L))
                .thenReturn(List.of(new Sessao(paciente, LocalDateTime.of(2026, 1, 5, 10, 0), 50, StatusSessao.AGENDADA)));

        mockMvc.perform(get("/sessoes/paciente/10/concluir"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("multipart/form-data")));
    }

    @Test
    void recusaExclusaoSemToken() throws Exception {
        mockMvc.perform(post("/sessoes/1/excluir")).andExpect(status().isForbidden());
    }
}
