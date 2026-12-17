package com.plataformapsicologos.documento;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface DocumentoRepository extends JpaRepository<Documento, Long> {

    Optional<Documento> findByIdAndPacientePsicologoId(Long id, Long psicologoId);

    // Os ids vêm de pacientes já filtrados pelo psicólogo (PacienteService.listar).
    List<Documento> findByPacienteIdInOrderByCriadoEmDesc(Collection<Long> pacienteIds);

    List<Documento> findBySessaoId(Long sessaoId);

    boolean existsByPacienteId(Long pacienteId);
}
