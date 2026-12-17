package com.plataformapsicologos.paciente;

import com.plataformapsicologos.documento.DocumentoRepository;
import com.plataformapsicologos.psicologo.PsicologoRepository;
import com.plataformapsicologos.sessao.SessaoRepository;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;

class PacienteControllerTest {

    // Repositórios falsos: o teste não precisa de banco. O service é o de verdade.
    private final PacienteRepository pacienteRepository = mock(PacienteRepository.class);
    private final PacienteService pacienteService =
            new PacienteService(pacienteRepository, mock(PsicologoRepository.class),
                    mock(SessaoRepository.class), mock(DocumentoRepository.class));
    private final MockMvc mockMvc = MockMvcBuilders
            .standaloneSetup(new PacienteController(pacienteService))
            .build();

    @Test
    void naoEditaPacienteDeOutroPsicologo() throws Exception {
        when(pacienteRepository.findByIdAndPsicologoId(10L, 1L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/pacientes/10/editar")).andExpect(status().isNotFound());
        mockMvc.perform(post("/pacientes/10").param("nome", "Teste").param("cpf", "52998224725"))
                .andExpect(status().isNotFound());

        verify(pacienteRepository, never()).save(any());
    }

    @Test
    void avisaQuandoSalva() throws Exception {
        mockMvc.perform(post("/pacientes").param("nome", "Teste").param("cpf", "52998224725"))
                .andExpect(flash().attribute("sucesso", "Salvo com sucesso!"));
    }

    @Test
    void listaSemInformarNome() throws Exception {
        mockMvc.perform(get("/pacientes")).andExpect(status().isOk());

        verify(pacienteRepository).findByPsicologoIdAndAtivoAndNomeContainingIgnoreCaseOrderByNome(1L, true, "");
    }

    @Test
    void listaComBuscaVazia() throws Exception {
        mockMvc.perform(get("/pacientes").param("nome", "")).andExpect(status().isOk());

        verify(pacienteRepository).findByPsicologoIdAndAtivoAndNomeContainingIgnoreCaseOrderByNome(1L, true, "");
    }
}
