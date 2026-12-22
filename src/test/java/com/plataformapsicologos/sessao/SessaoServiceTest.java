package com.plataformapsicologos.sessao;

import com.plataformapsicologos.documento.DocumentoRepository;
import com.plataformapsicologos.documento.DocumentoService;
import com.plataformapsicologos.google.FilaGoogle;
import com.plataformapsicologos.paciente.Paciente;
import com.plataformapsicologos.paciente.PacienteService;
import com.plataformapsicologos.psicologo.Psicologo;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SessaoServiceTest {

    private static final Long PSICOLOGO = 1L;
    private static final Long OUTRO_PSICOLOGO = 2L;
    private static final Long PACIENTE = 10L;
    private static final Long SESSAO = 20L;
    private static final LocalDateTime ONTEM = LocalDateTime.now().minusDays(1);

    private final SessaoRepository sessaoRepository = mock(SessaoRepository.class);
    private final DocumentoService documentoService = mock(DocumentoService.class);
    private final PacienteService pacienteService = mock(PacienteService.class);
    private final SessaoService service = new SessaoService(sessaoRepository, mock(DocumentoRepository.class),
            documentoService, pacienteService, mock(FilaGoogle.class));

    private final Paciente paciente = new Paciente(mock(Psicologo.class), "Ana", "52998224725");

    @Test
    void concluiMantendoODiaDaAgendaSemProntuario() {
        Sessao agendada = agendada(PACIENTE, ONTEM);

        service.concluir(PSICOLOGO, PACIENTE, ConclusaoForm.da(SESSAO), null);

        assertEquals(StatusSessao.REALIZADA, agendada.getStatus());
        assertEquals(ONTEM, agendada.getDataHora());
        verify(documentoService, never()).anexarProntuario(any(), any());
    }

    @Test
    void concluiComProntuario() {
        Sessao agendada = agendada(PACIENTE, ONTEM);
        MockMultipartFile arquivo = new MockMultipartFile("prontuario", "p.pdf", "application/pdf", new byte[] { 1 });

        service.concluir(PSICOLOGO, PACIENTE, ConclusaoForm.da(SESSAO), arquivo);

        verify(documentoService).anexarProntuario(agendada, arquivo);
    }

    @Test
    void naoConcluiAtendimentoFuturoNemDeOutroPaciente() {
        Sessao futura = agendada(PACIENTE, LocalDateTime.now().plusDays(1));
        assertThrows(SessaoNaoEncontradaException.class,
                () -> service.concluir(PSICOLOGO, PACIENTE, ConclusaoForm.da(SESSAO), null));
        assertEquals(StatusSessao.AGENDADA, futura.getStatus());

        Sessao deOutro = agendada(99L, ONTEM);
        assertThrows(SessaoNaoEncontradaException.class,
                () -> service.concluir(PSICOLOGO, PACIENTE, ConclusaoForm.da(SESSAO), null));
        assertEquals(StatusSessao.AGENDADA, deOutro.getStatus());
    }

    @Test
    void naoConcluiDuasVezes() {
        agendada(PACIENTE, ONTEM);
        service.concluir(PSICOLOGO, PACIENTE, ConclusaoForm.da(SESSAO), null);

        assertThrows(SessaoNaoEncontradaException.class,
                () -> service.concluir(PSICOLOGO, PACIENTE, ConclusaoForm.da(SESSAO), null));
    }

    @Test
    void naoPreparaSessaoNovaDePacienteInativo() {
        paciente.setAtivo(false);
        when(pacienteService.buscar(PSICOLOGO, PACIENTE)).thenReturn(paciente);

        assertThrows(PacienteInativoException.class, () -> service.pacienteParaNovaSessao(PSICOLOGO, PACIENTE));
    }

    @Test
    void semPacientesNaBuscaNaoConsultaSessoes() {
        when(pacienteService.listar(PSICOLOGO, "zzz", true)).thenReturn(List.of());

        assertEquals(List.of(), service.ficharios(PSICOLOGO, "zzz", true));
        verify(sessaoRepository, never()).findByPacienteIdInOrderByDataHoraDesc(any());
    }

    @Test
    void naoExcluiSessaoDeOutroPsicologo() {
        when(sessaoRepository.findByIdAndPacientePsicologoId(SESSAO, OUTRO_PSICOLOGO)).thenReturn(Optional.empty());

        assertThrows(SessaoNaoEncontradaException.class, () -> service.excluir(OUTRO_PSICOLOGO, SESSAO));
        verify(sessaoRepository, never()).delete(any());
        verify(documentoService, never()).soltarDaSessao(any());
    }

    private Sessao agendada(Long pacienteId, LocalDateTime inicio) {
        Paciente dono = mock(Paciente.class);
        when(dono.getId()).thenReturn(pacienteId);
        Sessao sessao = new Sessao(dono, inicio, 50, StatusSessao.AGENDADA);
        when(sessaoRepository.findByIdAndPacientePsicologoId(SESSAO, PSICOLOGO)).thenReturn(Optional.of(sessao));
        return sessao;
    }
}
