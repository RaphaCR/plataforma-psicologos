package com.plataformapsicologos.sessao;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

// Toda consulta filtra pelo psicólogo dono do paciente.
public interface SessaoRepository extends JpaRepository<Sessao, Long> {

    Optional<Sessao> findByIdAndPacientePsicologoId(Long id, Long psicologoId);

    // Os ids vêm de pacientes já filtrados pelo psicólogo (PacienteService.listar).
    List<Sessao> findByPacienteIdInOrderByDataHoraDesc(Collection<Long> pacienteIds);

    boolean existsByPacienteId(Long pacienteId);
}
