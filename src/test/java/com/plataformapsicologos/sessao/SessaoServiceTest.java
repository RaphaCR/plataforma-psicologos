package com.plataformapsicologos.sessao;

import com.plataformapsicologos.documento.DocumentoRepository;
import com.plataformapsicologos.documento.DocumentoService;
import com.plataformapsicologos.paciente.Paciente;
import com.plataformapsicologos.paciente.PacienteService;
import com.plataformapsicologos.psicologo.Psicologo;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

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

    private final SessaoRepository sessaoRepository = mock(SessaoRepository.class);
    private final DocumentoService documentoService = mock(DocumentoService.class);
    private final PacienteService pacienteService = mock(PacienteService.class);
    private final SessaoService service = new SessaoService(sessaoRepository, mock(DocumentoRepository.class),
            documentoService, pacienteService);

    private final Paciente paciente = new Paciente(mock(Psicologo.class), "Ana", "52998224725");

    @Test
    void concluiSemProntuario() {
        when(pacienteService.buscar(PSICOLOGO, PACIENTE)).thenReturn(paciente);
        when(sessaoRepository.save(any())).thenAnswer(chamada -> chamada.getArgument(0));

        Sessao salva = service.concluir(PSICOLOGO, PACIENTE, SessaoForm.agora(), null);

        assertEquals(StatusSessao.REALIZADA, salva.getStatus());
        assertEquals(Sessao.DURACAO_PADRAO_MINUTOS, salva.getDuracaoMinutos());
        verify(documentoService, never()).anexarProntuario(any(), any());
    }

    @Test
    void concluiComProntuario() {
        when(pacienteService.buscar(PSICOLOGO, PACIENTE)).thenReturn(paciente);
        when(sessaoRepository.save(any())).thenAnswer(chamada -> chamada.getArgument(0));
        MockMultipartFile arquivo = new MockMultipartFile("prontuario", "p.pdf", "application/pdf", new byte[] { 1 });

        Sessao salva = service.concluir(PSICOLOGO, PACIENTE, SessaoForm.agora(), arquivo);

        verify(documentoService).anexarProntuario(salva, arquivo);
    }

    @Test
    void naoRegistraSessaoDePacienteInativo() {
        paciente.setAtivo(false);
        when(pacienteService.buscar(PSICOLOGO, PACIENTE)).thenReturn(paciente);

        assertThrows(PacienteInativoException.class,
                () -> service.concluir(PSICOLOGO, PACIENTE, SessaoForm.agora(), null));
        verify(sessaoRepository, never()).save(any());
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
}
