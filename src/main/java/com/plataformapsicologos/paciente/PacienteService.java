package com.plataformapsicologos.paciente;

import com.plataformapsicologos.documento.DocumentoRepository;
import com.plataformapsicologos.psicologo.PsicologoRepository;
import com.plataformapsicologos.sessao.SessaoRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// Regras do cadastro de pacientes. O controller só traduz HTTP <-> service.
// Todo método recebe o psicologoId: é ele que garante que um psicólogo só mexe nos próprios pacientes.
@Service
@Transactional(readOnly = true)
public class PacienteService {

    private final PacienteRepository pacienteRepository;
    private final PsicologoRepository psicologoRepository;

    private final SessaoRepository sessaoRepository;
    private final DocumentoRepository documentoRepository;

    public PacienteService(PacienteRepository pacienteRepository, PsicologoRepository psicologoRepository,
            SessaoRepository sessaoRepository, DocumentoRepository documentoRepository) {
        this.sessaoRepository = sessaoRepository;
        this.documentoRepository = documentoRepository;
        this.pacienteRepository = pacienteRepository;
        this.psicologoRepository = psicologoRepository;
    }

    public List<Paciente> listar(Long psicologoId, String nome, boolean ativos) {
        String termo = nome == null ? "" : nome.trim();
        return pacienteRepository.findByPsicologoIdAndAtivoAndNomeContainingIgnoreCaseOrderByNome(
                psicologoId, ativos, termo);
    }

    // Paciente de outro psicólogo dá o mesmo erro de um que não existe.
    public Paciente buscar(Long psicologoId, Long id) {
        return pacienteRepository.findByIdAndPsicologoId(id, psicologoId)
                .orElseThrow(PacienteNaoEncontradoException::new);
    }

    @Transactional
    public Paciente cadastrar(Long psicologoId, PacienteForm form) {
        String cpf = Paciente.normalizarCpf(form.getCpf());
        if (pacienteRepository.existsByPsicologoIdAndCpf(psicologoId, cpf)) {
            throw new CpfDuplicadoException();
        }

        Paciente paciente = new Paciente(psicologoRepository.getReferenceById(psicologoId), form.getNome(), cpf);
        copiarDadosOpcionais(form, paciente);
        return pacienteRepository.save(paciente);
    }

    @Transactional
    public Paciente atualizar(Long psicologoId, Long id, PacienteForm form) {
        Paciente paciente = buscar(psicologoId, id);

        // Checa o CPF ANTES de mexer no paciente. Se mudasse primeiro, o Hibernate gravaria o
        // CPF novo no banco antes da consulta (flush automático) e o unique estouraria com um
        // erro feio, em vez da mensagem amigável.
        String cpf = Paciente.normalizarCpf(form.getCpf());
        // IdNot: o próprio paciente não conta como CPF repetido.
        if (pacienteRepository.existsByPsicologoIdAndCpfAndIdNot(psicologoId, cpf, id)) {
            throw new CpfDuplicadoException();
        }

        paciente.setCpf(cpf);
        paciente.setNome(form.getNome());
        paciente.setAtivo(form.isAtivo());
        copiarDadosOpcionais(form, paciente);
        return pacienteRepository.save(paciente);
    }

    @Transactional
    public void excluir(Long psicologoId, Long id) {
        Paciente paciente = buscar(psicologoId, id);
        if (sessaoRepository.existsByPacienteId(id) || documentoRepository.existsByPacienteId(id)) {
            throw new PacienteComHistoricoException();
        }
        pacienteRepository.delete(paciente);
    }

    private void copiarDadosOpcionais(PacienteForm form, Paciente paciente) {
        paciente.setEmail(form.getEmail());
        paciente.setTelefone(form.getTelefone());
        paciente.setDataNascimento(form.getDataNascimento());
        paciente.setObservacoes(form.getObservacoes());
    }
}
