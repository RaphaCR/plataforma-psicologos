package com.plataformapsicologos.paciente;

import com.plataformapsicologos.psicologo.Psicologo;
import com.plataformapsicologos.documento.DocumentoRepository;
import com.plataformapsicologos.psicologo.PsicologoRepository;
import com.plataformapsicologos.sessao.SessaoRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Testa as regras do service sem banco: os repositórios são falsos (Mockito).
class PacienteServiceTest {

    private static final Long PSICOLOGO = 1L;
    private static final Long OUTRO_PSICOLOGO = 2L;
    private static final Long ID = 10L;

    // CPFs fictícios, mas válidos (passam no @CPF).
    private static final String CPF = "52998224725";
    private static final String CPF_COM_PONTOS = "529.982.247-25";
    private static final String OUTRO_CPF = "11144477735";

    private final PacienteRepository pacienteRepository = mock(PacienteRepository.class);
    private final PsicologoRepository psicologoRepository = mock(PsicologoRepository.class);
    private final SessaoRepository sessaoRepository = mock(SessaoRepository.class);
    private final DocumentoRepository documentoRepository = mock(DocumentoRepository.class);
    private final PacienteService service = new PacienteService(pacienteRepository, psicologoRepository,
            sessaoRepository, documentoRepository);

    private final Psicologo psicologo = mock(Psicologo.class);

    @BeforeEach
    void prepararRepositorios() {
        when(psicologoRepository.getReferenceById(PSICOLOGO)).thenReturn(psicologo);
        // save devolve o próprio paciente, como o JPA faz.
        when(pacienteRepository.save(any())).thenAnswer(chamada -> chamada.getArgument(0));
    }

    // ---------- cadastrar ----------

    @Test
    void cadastraComCpfSemPontuacaoEAtivo() {
        Paciente salvo = service.cadastrar(PSICOLOGO, form("Ana", CPF_COM_PONTOS));

        assertEquals(CPF, salvo.getCpf());
        assertTrue(salvo.isAtivo());
        assertEquals(psicologo, salvo.getPsicologo());
    }

    @Test
    void recusaCpfRepetidoMesmoComPontuacaoDiferente() {
        // O banco guarda sem pontuação: a checagem precisa comparar do mesmo jeito.
        when(pacienteRepository.existsByPsicologoIdAndCpf(PSICOLOGO, CPF)).thenReturn(true);

        assertThrows(CpfDuplicadoException.class, () -> service.cadastrar(PSICOLOGO, form("Ana", CPF_COM_PONTOS)));
        verify(pacienteRepository, never()).save(any());
    }

    @Test
    void cadastraObservacoes() {
        PacienteForm form = form("Ana", CPF);
        form.setObservacoes("Primeira sessão em março.");

        assertEquals("Primeira sessão em março.", service.cadastrar(PSICOLOGO, form).getObservacoes());
    }

    // ---------- buscar ----------

    @Test
    void naoAchaPacienteDeOutroPsicologo() {
        // O repositório só devolve se o id E o dono baterem.
        when(pacienteRepository.findByIdAndPsicologoId(ID, OUTRO_PSICOLOGO)).thenReturn(Optional.empty());

        assertThrows(PacienteNaoEncontradoException.class, () -> service.buscar(OUTRO_PSICOLOGO, ID));
    }

    // ---------- atualizar ----------

    @Test
    void atualizaOsDados() {
        Paciente existente = pacienteExistente();
        PacienteForm form = form("Ana Souza", CPF);
        form.setEmail("ana@exemplo.com");

        Paciente salvo = service.atualizar(PSICOLOGO, ID, form);

        assertEquals("Ana Souza", salvo.getNome());
        assertEquals("ana@exemplo.com", salvo.getEmail());
        assertEquals(existente, salvo);
    }

    @Test
    void mantemOProprioCpfSemAcusarRepetido() {
        pacienteExistente();
        // IdNot: o próprio paciente não conta. O repositório falso devolve false por padrão.

        service.atualizar(PSICOLOGO, ID, form("Ana", CPF));

        verify(pacienteRepository).existsByPsicologoIdAndCpfAndIdNot(PSICOLOGO, CPF, ID);
        verify(pacienteRepository).save(any());
    }

    @Test
    void recusaCpfDeOutroPacienteSemAlterarNada() {
        Paciente existente = pacienteExistente();
        when(pacienteRepository.existsByPsicologoIdAndCpfAndIdNot(PSICOLOGO, OUTRO_CPF, ID)).thenReturn(true);

        assertThrows(CpfDuplicadoException.class, () -> service.atualizar(PSICOLOGO, ID, form("Outro nome", OUTRO_CPF)));

        // Checa ANTES de mexer: se o paciente fosse alterado, o flush gravaria o CPF repetido.
        assertEquals(CPF, existente.getCpf());
        assertEquals("Ana", existente.getNome());
        verify(pacienteRepository, never()).save(any());
    }

    @Test
    void inativaEReativa() {
        Paciente existente = pacienteExistente();
        PacienteForm form = form("Ana", CPF);

        form.setAtivo(false);
        service.atualizar(PSICOLOGO, ID, form);
        assertFalse(existente.isAtivo());

        form.setAtivo(true);
        service.atualizar(PSICOLOGO, ID, form);
        assertTrue(existente.isAtivo());
    }

    @Test
    void naoAtualizaPacienteDeOutroPsicologo() {
        assertThrows(PacienteNaoEncontradoException.class,
                () -> service.atualizar(OUTRO_PSICOLOGO, ID, form("Invasor", CPF)));
        verify(pacienteRepository, never()).save(any());
    }

    // ---------- excluir ----------

    @Test
    void excluiPacienteDoPsicologo() {
        Paciente existente = pacienteExistente();

        service.excluir(PSICOLOGO, ID);

        verify(pacienteRepository).delete(existente);
    }

    @Test
    void naoExcluiPacienteDeOutroPsicologo() {
        pacienteExistente(); // existe, mas é do PSICOLOGO, não do OUTRO_PSICOLOGO

        assertThrows(PacienteNaoEncontradoException.class, () -> service.excluir(OUTRO_PSICOLOGO, ID));
        verify(pacienteRepository, never()).delete(any());
    }

    @Test
    void naoExcluiPacienteComSessoes() {
        pacienteExistente();
        when(sessaoRepository.existsByPacienteId(ID)).thenReturn(true);

        assertThrows(PacienteComHistoricoException.class, () -> service.excluir(PSICOLOGO, ID));
        verify(pacienteRepository, never()).delete(any());
    }

    @Test
    void naoExcluiPacienteComDocumentos() {
        pacienteExistente();
        when(documentoRepository.existsByPacienteId(ID)).thenReturn(true);

        assertThrows(PacienteComHistoricoException.class, () -> service.excluir(PSICOLOGO, ID));
        verify(pacienteRepository, never()).delete(any());
    }

    // ---------- listar ----------

    @Test
    void listaSemEspacosNaBusca() {
        service.listar(PSICOLOGO, "  Ana  ", true);

        verify(pacienteRepository).findByPsicologoIdAndAtivoAndNomeContainingIgnoreCaseOrderByNome(PSICOLOGO, true, "Ana");
    }

    @Test
    void listaComNomeNuloBuscaTodos() {
        service.listar(PSICOLOGO, null, false);

        ArgumentCaptor<String> termo = ArgumentCaptor.forClass(String.class);
        verify(pacienteRepository).findByPsicologoIdAndAtivoAndNomeContainingIgnoreCaseOrderByNome(
                any(), any(Boolean.class), termo.capture());
        assertEquals("", termo.getValue());
    }

    // ---------- ajudantes ----------

    private static PacienteForm form(String nome, String cpf) {
        PacienteForm form = new PacienteForm();
        form.setNome(nome);
        form.setCpf(cpf);
        return form;
    }

    // Paciente "Ana" já cadastrado pelo PSICOLOGO, com id ID.
    private Paciente pacienteExistente() {
        Paciente paciente = new Paciente(psicologo, "Ana", CPF);
        when(pacienteRepository.findByIdAndPsicologoId(ID, PSICOLOGO)).thenReturn(Optional.of(paciente));
        return paciente;
    }
}
