package com.plataformapsicologos.paciente;

import com.plataformapsicologos.SegurancaConfig;
import com.plataformapsicologos.psicologo.PsicologoRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PacienteController.class)
@Import(SegurancaConfig.class)
class PacienteCsrfTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PacienteRepository pacienteRepository;

    @MockitoBean
    private PsicologoRepository psicologoRepository;

    @Test
    void recusaPostSemToken() throws Exception {
        mockMvc.perform(post("/pacientes").param("nome", "Teste").param("cpf", "52998224725"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/pacientes/1").param("nome", "Teste").param("cpf", "52998224725"))
                .andExpect(status().isForbidden());
    }

    @Test
    void aceitaPostComToken() throws Exception {
        mockMvc.perform(post("/pacientes").with(csrf()).param("nome", "Teste").param("cpf", "52998224725"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    void formularioLevaOToken() throws Exception {
        mockMvc.perform(get("/pacientes/novo"))
                .andExpect(content().string(containsString("name=\"_csrf\"")));
    }
}
