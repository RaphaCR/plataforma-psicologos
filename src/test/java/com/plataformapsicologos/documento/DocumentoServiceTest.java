package com.plataformapsicologos.documento;

import com.plataformapsicologos.paciente.Paciente;
import com.plataformapsicologos.paciente.PacienteService;
import com.plataformapsicologos.psicologo.Psicologo;
import com.plataformapsicologos.sessao.Sessao;
import com.plataformapsicologos.sessao.StatusSessao;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Lixeira: remover e restaurar não tocam no disco; só "apagar de vez" tira o arquivo.
class DocumentoServiceTest {

    private static final Long PSICOLOGO = 1L;
    private static final Long OUTRO_PSICOLOGO = 2L;
    private static final Long ID = 30L;
    private static final String CODIGO = "3f9a1c2e-0000-4000-8000-000000000000";

    private final DocumentoRepository documentoRepository = mock(DocumentoRepository.class);
    private final ArmazenamentoArquivos armazenamento = mock(ArmazenamentoArquivos.class);
    private final DocumentoService service =
            new DocumentoService(documentoRepository, mock(PacienteService.class), armazenamento);

    private final Paciente paciente = new Paciente(mock(Psicologo.class), "Ana", "52998224725");
    private final Sessao sessao = new Sessao(paciente, LocalDateTime.of(2026, 1, 1, 10, 0), 50, StatusSessao.REALIZADA);

    @Test
    void removerSoMandaParaALixeira() {
        Documento documento = existente(null);

        service.moverParaLixeira(PSICOLOGO, ID);

        assertTrue(documento.isNaLixeira());
        verify(armazenamento, never()).excluir(any());
        verify(documentoRepository, never()).delete(any());
    }

    @Test
    void restaurarTiraDaLixeira() {
        Documento documento = existente(null);
        documento.moverParaLixeira();

        service.restaurar(PSICOLOGO, ID);

        assertFalse(documento.isNaLixeira());
    }

    @Test
    void apagaDeVezSoOQueEstaNaLixeira() {
        existente(null);

        assertThrows(DocumentoNaoEncontradoException.class, () -> service.apagarDeVez(PSICOLOGO, ID));
        verify(armazenamento, never()).excluir(any());
    }

    @Test
    void apagarDeVezTiraORegistroEOArquivo() {
        Documento documento = existente(null);
        documento.moverParaLixeira();

        service.apagarDeVez(PSICOLOGO, ID);

        verify(documentoRepository).delete(documento);
        verify(armazenamento).excluir(CODIGO);
    }

    @Test
    void excluirSessaoMandaOProntuarioParaALixeiraSemApagar() {
        Documento prontuario = existente(sessao);
        when(documentoRepository.findBySessaoId(any())).thenReturn(List.of(prontuario));

        service.soltarDaSessao(1L);

        assertNull(prontuario.getSessao());
        assertTrue(prontuario.isNaLixeira());
        verify(armazenamento, never()).excluir(any());
    }

    @Test
    void naoMexeEmDocumentoDeOutroPsicologo() {
        existente(null);

        assertThrows(DocumentoNaoEncontradoException.class, () -> service.moverParaLixeira(OUTRO_PSICOLOGO, ID));
        assertThrows(DocumentoNaoEncontradoException.class, () -> service.restaurar(OUTRO_PSICOLOGO, ID));
        assertThrows(DocumentoNaoEncontradoException.class, () -> service.apagarDeVez(OUTRO_PSICOLOGO, ID));
    }

    // Documento do PSICOLOGO com id ID. O repositório falso devolve vazio para qualquer outro dono.
    private Documento existente(Sessao daSessao) {
        TipoDocumento tipo = daSessao == null ? TipoDocumento.OUTRO : TipoDocumento.PRONTUARIO;
        Documento documento = new Documento(paciente, daSessao, tipo, "arquivo.pdf", CODIGO, FormatoArquivo.PDF);
        when(documentoRepository.findByIdAndPacientePsicologoId(ID, PSICOLOGO)).thenReturn(Optional.of(documento));
        return documento;
    }
}
