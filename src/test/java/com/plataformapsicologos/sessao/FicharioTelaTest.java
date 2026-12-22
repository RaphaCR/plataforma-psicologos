package com.plataformapsicologos.sessao;

import com.plataformapsicologos.SegurancaConfig;
import com.plataformapsicologos.paciente.Paciente;
import com.plataformapsicologos.psicologo.Psicologo;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.stringContainsInOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;

@WebMvcTest(FicharioController.class)
@Import(SegurancaConfig.class)
class FicharioTelaTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SessaoService sessaoService;

    private final Paciente paciente = new Paciente(mock(Psicologo.class), "Ana Ficticia", "52998224725");

    @Test
    void numeraDaMaisAntigaParaAMaisNovaEMarcaPendente() throws Exception {
        SessaoService.Linha nova = linha(LocalDateTime.of(2026, 2, 1, 10, 0), StatusSessao.REALIZADA);
        SessaoService.Linha antiga = linha(LocalDateTime.of(2026, 1, 1, 10, 0), StatusSessao.FALTOU);
        when(sessaoService.ficharios(1L, "", true))
                .thenReturn(List.of(new SessaoService.Fichario(paciente, List.of(nova, antiga), List.of(), List.of(), 0)));

        mockMvc.perform(get("/sessoes"))
                .andExpect(content().string(stringContainsInOrder("2º", "01/02/2026", "1º", "01/01/2026")))
                .andExpect(content().string(containsString("data-pendente=\"true\"")));
    }

    @Test
    void cancelarDeSessaoDePacienteInativoVoltaParaOsInativos() throws Exception {
        paciente.setAtivo(false);
        when(sessaoService.buscarConcluida(1L, 5L))
                .thenReturn(new Sessao(paciente, LocalDateTime.of(2026, 1, 1, 10, 0), 50, StatusSessao.REALIZADA));

        mockMvc.perform(get("/sessoes/5/editar"))
                .andExpect(content().string(containsString("situacao=inativos")));
    }

    @Test
    void avisaQueOArquivoPrecisaSerSelecionadoDeNovo() throws Exception {
        when(sessaoService.buscarPaciente(1L, 10L)).thenReturn(paciente);
        MockMultipartFile arquivo = new MockMultipartFile("prontuario", "p.pdf", "application/pdf", new byte[] { 1 });

        when(sessaoService.paraConcluir(1L, 10L)).thenReturn(
                List.of(new Sessao(paciente, LocalDateTime.of(2026, 1, 5, 10, 0), 50, StatusSessao.AGENDADA)));

        // Sem escolher o atendimento: o formulário volta com erro e o arquivo enviado é descartado.
        mockMvc.perform(multipart("/sessoes/paciente/10/concluir").file(arquivo).with(csrf())
                        .param("status", "REALIZADA"))
                .andExpect(content().string(containsString("selecione o arquivo de novo")));
        verify(sessaoService, never()).concluir(any(), any(), any(), any());
    }

    @Test
    void concluirOfereceOsAtendimentosDaAgenda() throws Exception {
        when(sessaoService.buscarPaciente(1L, 10L)).thenReturn(paciente);
        when(sessaoService.paraConcluir(1L, 10L)).thenReturn(
                List.of(new Sessao(paciente, LocalDateTime.of(2026, 1, 5, 10, 0), 50, StatusSessao.AGENDADA)));

        mockMvc.perform(get("/sessoes/paciente/10/concluir"))
                .andExpect(content().string(containsString("05/01/2026 10:00 às 10:50")))
                .andExpect(content().string(not(containsString("value=\"AGENDADA\""))));
    }

    @Test
    void semAtendimentoParaConcluirLevaParaAAgenda() throws Exception {
        when(sessaoService.buscarPaciente(1L, 10L)).thenReturn(paciente);

        mockMvc.perform(get("/sessoes/paciente/10/concluir"))
                .andExpect(content().string(containsString("Nenhum atendimento da agenda")));
    }

    @Test
    void naoAceitaAgendadaComoConclusao() throws Exception {
        when(sessaoService.buscarPaciente(1L, 10L)).thenReturn(paciente);

        mockMvc.perform(multipart("/sessoes/paciente/10/concluir").with(csrf())
                .param("sessaoId", "5").param("status", "AGENDADA"));
        verify(sessaoService, never()).concluir(any(), any(), any(), any());
    }

    private SessaoService.Linha linha(LocalDateTime data, StatusSessao status) {
        return new SessaoService.Linha(new Sessao(paciente, data, 50, status), List.of());
    }
}
