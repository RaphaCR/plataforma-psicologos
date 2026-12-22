package com.plataformapsicologos.sessao;

import com.plataformapsicologos.documento.Documento;
import com.plataformapsicologos.documento.DocumentoRepository;
import com.plataformapsicologos.documento.DocumentoService;
import com.plataformapsicologos.google.FilaGoogle;
import com.plataformapsicologos.paciente.Paciente;
import com.plataformapsicologos.paciente.PacienteService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class SessaoService {

    // O que a tela mostra: uma ficha por paciente.
    public record Fichario(Paciente paciente, List<Linha> sessoes, List<Documento> documentos,
            List<Documento> lixeira, long aConcluir) {
    }

    public record Linha(Sessao sessao, List<Documento> prontuarios) {

        public boolean isProntuarioPendente() {
            return sessao.getStatus() == StatusSessao.REALIZADA && prontuarios.isEmpty();
        }
    }

    private final SessaoRepository sessaoRepository;
    private final DocumentoRepository documentoRepository;
    private final DocumentoService documentoService;
    private final PacienteService pacienteService;
    private final FilaGoogle filaGoogle;

    public SessaoService(SessaoRepository sessaoRepository, DocumentoRepository documentoRepository,
            DocumentoService documentoService, PacienteService pacienteService, FilaGoogle filaGoogle) {
        this.sessaoRepository = sessaoRepository;
        this.documentoRepository = documentoRepository;
        this.documentoService = documentoService;
        this.pacienteService = pacienteService;
        this.filaGoogle = filaGoogle;
    }

    // Roda a cada tecla da busca ao vivo: carrega (e descriptografa) só o que vai
    // aparecer.
    public List<Fichario> ficharios(Long psicologoId, String nome, boolean ativos) {
        List<Paciente> pacientes = pacienteService.listar(psicologoId, nome, ativos);
        if (pacientes.isEmpty()) {
            return List.of();
        }
        List<Long> ids = pacientes.stream().map(paciente -> paciente.getId()).toList();
        List<Sessao> todas = sessaoRepository.findByPacienteIdInOrderByDataHoraDesc(ids);
        LocalDateTime agora = LocalDateTime.now();
        Map<Long, Long> aConcluirPorPaciente = todas.stream()
                .filter(sessao -> podeConcluir(sessao, agora))
                .collect(Collectors.groupingBy(s -> s.getPaciente().getId(), Collectors.counting()));
        List<Sessao> sessoes = todas.stream()
                // Agendada ainda não é histórico: aparece só na Agenda.
                .filter(sessao -> sessao.getStatus() != StatusSessao.AGENDADA)
                .toList();
        List<Documento> documentos = documentoRepository.findByPacienteIdInOrderByCriadoEmDesc(ids);

        Map<Long, List<Sessao>> sessoesPorPaciente = sessoes.stream()
                .collect(Collectors.groupingBy(s -> s.getPaciente().getId()));
        Map<Long, List<Documento>> prontuariosPorSessao = documentos.stream()
                .filter(d -> !d.isNaLixeira() && d.getSessao() != null)
                .collect(Collectors.groupingBy(d -> d.getSessao().getId()));
        // Sem sessão: contrato, teste... e prontuário restaurado de uma sessão
        // excluída.
        Map<Long, List<Documento>> documentacaoPorPaciente = documentos.stream()
                .filter(d -> !d.isNaLixeira() && d.getSessao() == null)
                .collect(Collectors.groupingBy(d -> d.getPaciente().getId()));
        Map<Long, List<Documento>> lixeiraPorPaciente = documentos.stream()
                .filter(documento -> documento.isNaLixeira())
                .sorted(Comparator.comparing((Documento documento) -> documento.getRemovidoEm()).reversed())
                .collect(Collectors.groupingBy(d -> d.getPaciente().getId()));

        return pacientes.stream()
                .map(paciente -> new Fichario(paciente,
                        sessoesPorPaciente.getOrDefault(paciente.getId(), List.of()).stream()
                                .map(s -> new Linha(s, prontuariosPorSessao.getOrDefault(s.getId(), List.of())))
                                .toList(),
                        documentacaoPorPaciente.getOrDefault(paciente.getId(), List.of()),
                        lixeiraPorPaciente.getOrDefault(paciente.getId(), List.of()),
                        aConcluirPorPaciente.getOrDefault(paciente.getId(), 0L)))
                .toList();
    }

    public Sessao buscar(Long psicologoId, Long id) {
        Sessao sessao = sessaoRepository.findByIdAndPacientePsicologoId(id, psicologoId)
                .orElseThrow(SessaoNaoEncontradaException::new);
        // Carrega o paciente aqui: a tela usa o nome e não há sessão do JPA lá
        // (open-in-view=false).
        sessao.getPaciente().getNome();
        return sessao;
    }

    // Agendada não se edita por aqui: ou se conclui, ou se remarca na agenda.
    public Sessao buscarConcluida(Long psicologoId, Long id) {
        Sessao sessao = buscar(psicologoId, id);
        if (sessao.getStatus() == StatusSessao.AGENDADA) {
            throw new SessaoNaoEncontradaException();
        }
        return sessao;
    }

    public Paciente buscarPaciente(Long psicologoId, Long pacienteId) {
        return pacienteService.buscar(psicologoId, pacienteId);
    }

    // Atendimentos da agenda que já começaram e esperam a conclusão.
    public List<Sessao> paraConcluir(Long psicologoId, Long pacienteId) {
        buscarPaciente(psicologoId, pacienteId);
        return sessaoRepository.findByPacienteIdAndStatusAndDataHoraLessThanEqualOrderByDataHoraDesc(
                pacienteId, StatusSessao.AGENDADA, LocalDateTime.now());
    }

    // Paciente para quem se pode registrar uma sessão nova.
    public Paciente pacienteParaNovaSessao(Long psicologoId, Long pacienteId) {
        Paciente paciente = pacienteService.buscar(psicologoId, pacienteId);
        if (!paciente.isAtivo()) {
            throw new PacienteInativoException();
        }
        return paciente;
    }

    // O prontuário é opcional. Se for inválido, a sessão continua agendada
    // (transação).
    @Transactional(rollbackFor = Exception.class)
    public Sessao concluir(Long psicologoId, Long pacienteId, ConclusaoForm form, MultipartFile prontuario) {
        Sessao sessao = buscar(psicologoId, form.getSessaoId());
        // O id vem do navegador: confere se é deste paciente e se pode mesmo ser concluída.
        if (!pacienteId.equals(sessao.getPaciente().getId()) || !podeConcluir(sessao, LocalDateTime.now())) {
            throw new SessaoNaoEncontradaException();
        }
        sessao.atualizar(sessao.getDataHora(), sessao.getDuracaoMinutos(), form.getStatus());
        anexarSeEnviado(sessao, prontuario);
        filaGoogle.anotar(psicologoId, List.of(sessao));
        return sessao;
    }

    @Transactional(rollbackFor = Exception.class)
    public Sessao atualizar(Long psicologoId, Long id, SessaoForm form, MultipartFile prontuario) {
        Sessao sessao = buscarConcluida(psicologoId, id);
        sessao.atualizar(form.getDataHora(), form.getDuracaoMinutos(), form.getStatus());
        anexarSeEnviado(sessao, prontuario);
        filaGoogle.anotar(psicologoId, List.of(sessao));
        return sessao;
    }

    // Para corrigir lançamento errado. O prontuário não some: vai para a lixeira do
    // fichário.
    @Transactional
    public Paciente excluir(Long psicologoId, Long id) {
        Sessao sessao = buscar(psicologoId, id);
        documentoService.soltarDaSessao(id);
        sessaoRepository.delete(sessao);
        filaGoogle.anotar(psicologoId, List.of(sessao));
        return sessao.getPaciente();
    }

    private static boolean podeConcluir(Sessao sessao, LocalDateTime agora) {
        return sessao.getStatus() == StatusSessao.AGENDADA && !sessao.getDataHora().isAfter(agora);
    }

    private void anexarSeEnviado(Sessao sessao, MultipartFile prontuario) {
        if (prontuario != null && !prontuario.isEmpty()) {
            documentoService.anexarProntuario(sessao, prontuario);
        }
    }
}
