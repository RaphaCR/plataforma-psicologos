package com.plataformapsicologos.paciente;

import com.plataformapsicologos.psicologo.PsicologoRepository;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PacienteControllerTest {

    // Repositórios falsos: o teste não precisa de banco.
    private final PacienteRepository pacienteRepository = mock(PacienteRepository.class);
    private final MockMvc mockMvc = MockMvcBuilders
            .standaloneSetup(new PacienteController(pacienteRepository, mock(PsicologoRepository.class)))
            .build();

    @Test
    void listaSemInformarNome() throws Exception {
        mockMvc.perform(get("/pacientes")).andExpect(status().isOk());

        verify(pacienteRepository).findByPsicologoIdAndNomeContainingIgnoreCaseOrderByNome(1L, "");
    }

    @Test
    void listaComBuscaVazia() throws Exception {
        mockMvc.perform(get("/pacientes").param("nome", "")).andExpect(status().isOk());

        verify(pacienteRepository).findByPsicologoIdAndNomeContainingIgnoreCaseOrderByNome(1L, "");
    }
}
