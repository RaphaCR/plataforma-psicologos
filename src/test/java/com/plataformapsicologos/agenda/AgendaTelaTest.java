package com.plataformapsicologos.agenda;

import com.plataformapsicologos.SegurancaConfig;
import com.plataformapsicologos.google.ConexaoGoogleService;
import com.plataformapsicologos.paciente.Paciente;
import com.plataformapsicologos.psicologo.Psicologo;
import com.plataformapsicologos.sessao.Sessao;
import com.plataformapsicologos.sessao.StatusSessao;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AgendaController.class)
@Import(SegurancaConfig.class)
class AgendaTelaTest {

    private static final LocalDateTime FUTURO = LocalDateTime.of(2999, 1, 9, 10, 0);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AgendaService agendaService;

    @MockitoBean
    private ConexaoGoogleService conexaoGoogleService;

    private final Paciente paciente = new Paciente(mock(Psicologo.class), "Ana Ficticia", "52998224725");
    private final Sessao sessao = new Sessao(paciente, FUTURO, 50, StatusSessao.AGENDADA);

    @Test
    void semanaComecaNoDomingoEMostraOAtendimento() throws Exception {
        // 09/01/2999 é quarta-feira; o domingo da semana é dia 06.
        LocalDate domingo = LocalDate.of(2999, 1, 6);
        when(agendaService.dias(1L, domingo, 7))
                .thenReturn(List.of(new AgendaService.Dia(FUTURO.toLocalDate(), List.of(sessao))));

        mockMvc.perform(get("/agenda").param("dia", "2999-01-09"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Ana Ficticia")))
                .andExpect(content().string(containsString("10:00–10:50")))
                .andExpect(content().string(containsString("name=\"_csrf\"")))
                // Ainda não aconteceu: não dá para concluir.
                .andExpect(content().string(not(containsString("Concluir"))));
    }

    @Test
    void atendimentoQueJaComecouPodeSerConcluido() throws Exception {
        Sessao passada = new Sessao(paciente, LocalDateTime.of(2026, 1, 5, 10, 0), 50, StatusSessao.AGENDADA);
        when(agendaService.dias(1L, LocalDate.of(2026, 1, 5), 1))
                .thenReturn(List.of(new AgendaService.Dia(LocalDate.of(2026, 1, 5), List.of(passada))));

        mockMvc.perform(get("/agenda").param("dia", "2026-01-05").param("visao", "dia"))
                .andExpect(content().string(containsString("Concluir")));
    }

    @Test
    void marcaEVoltaParaASemanaDoAtendimento() throws Exception {
        when(agendaService.marcar(any(), any(), any())).thenReturn(List.of(sessao));

        mockMvc.perform(post("/agenda").with(csrf()).param("pacienteId", "10")
                        .param("dataHora", "2999-01-09T10:00").param("duracaoMinutos", "50"))
                .andExpect(redirectedUrl("/agenda?dia=2999-01-09"));
    }

    @Test
    void mesResumeEmTresELevaAoDia() throws Exception {
        LocalDate dia = FUTURO.toLocalDate();
        when(agendaService.dias(any(), any(), anyInt()))
                .thenReturn(List.of(new AgendaService.Dia(dia, List.of(sessao, sessao, sessao, sessao, sessao))));

        mockMvc.perform(get("/agenda").param("dia", "2999-01-09").param("visao", "mes"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Janeiro de 2999")))
                .andExpect(content().string(containsString(">+2</a>")))
                .andExpect(content().string(containsString("visao=dia&amp;de=mes")))
                .andExpect(content().string(not(containsString("aria-label=\"Voltar\""))));
    }

    @Test
    void diaVoltaParaAVisaoDeOndeFoiAberto() throws Exception {
        mockMvc.perform(get("/agenda").param("dia", "2999-01-09").param("visao", "dia").param("de", "mes"))
                .andExpect(content().string(containsString("href=\"/agenda?dia=2999-01-09&amp;visao=mes\">")));
        mockMvc.perform(get("/agenda").param("dia", "2999-01-09").param("visao", "dia"))
                .andExpect(content().string(containsString("href=\"/agenda?dia=2999-01-09&amp;visao=semana\">")));
    }

    @Test
    void repeticaoLongaDemaisVoltaComOsDiasMarcados() throws Exception {
        mockMvc.perform(post("/agenda").with(csrf()).param("pacienteId", "10")
                        .param("dataHora", "2027-01-04T10:00").param("duracaoMinutos", "50")
                        .param("diasDaSemana", "MONDAY", "WEDNESDAY").param("repetirAte", "2099-01-01"))
                .andExpect(content().string(containsString("no máximo 1 ano")))
                .andExpect(content().string(containsString("value=\"WEDNESDAY\" checked")));
        verify(agendaService, never()).marcar(any(), any(), any());
    }

    @Test
    void mostraOConflitoAoLadoDaData() throws Exception {
        when(agendaService.marcar(any(), any(), any())).thenThrow(new HorarioOcupadoException(List.of(sessao)));

        mockMvc.perform(post("/agenda").with(csrf()).param("pacienteId", "10")
                        .param("dataHora", "2999-01-09T10:20").param("duracaoMinutos", "50"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("das 10:00 às 10:50")));
    }

    @Test
    void recusaCancelamentoSemToken() throws Exception {
        mockMvc.perform(post("/agenda/1/cancelar")).andExpect(status().isForbidden());
    }
}
