package com.plataformapsicologos.sessao;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

// Toda consulta filtra pelo psicólogo dono do paciente.
public interface SessaoRepository extends JpaRepository<Sessao, Long> {

    Optional<Sessao> findByIdAndPacientePsicologoId(Long id, Long psicologoId);

    // Os ids vêm de pacientes já filtrados pelo psicólogo (PacienteService.listar).
    List<Sessao> findByPacienteIdInOrderByDataHoraDesc(Collection<Long> pacienteIds);

    // Sessões que COMEÇAM no período [inicio, fim). O fetch já traz o paciente, que a agenda mostra.
    @Query("""
            select s from Sessao s join fetch s.paciente p
            where p.psicologo.id = :psicologoId and s.dataHora >= :inicio and s.dataHora < :fim
            order by s.dataHora""")
    List<Sessao> noPeriodo(@Param("psicologoId") Long psicologoId, @Param("inicio") LocalDateTime inicio,
            @Param("fim") LocalDateTime fim);

    List<Sessao> findByPacienteIdAndStatusAndDataHoraLessThanEqualOrderByDataHoraDesc(Long pacienteId,
            StatusSessao status, LocalDateTime limite);

    List<Sessao> findBySerieAndPacientePsicologoIdAndStatusAndDataHoraGreaterThanEqual(UUID serie,
            Long psicologoId, StatusSessao status, LocalDateTime desde);

    List<Sessao> findByPacientePsicologoIdAndStatusAndDataHoraGreaterThanEqual(Long psicologoId,
            StatusSessao status, LocalDateTime desde);

    @Query("select s from Sessao s join fetch s.paciente p where s.id = :id and p.psicologo.id = :psicologoId")
    Optional<Sessao> comPaciente(@Param("id") Long id, @Param("psicologoId") Long psicologoId);

    boolean existsByPacienteId(Long pacienteId);
}
