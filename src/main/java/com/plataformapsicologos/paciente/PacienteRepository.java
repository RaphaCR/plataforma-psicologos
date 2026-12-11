package com.plataformapsicologos.paciente;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PacienteRepository extends JpaRepository<Paciente, Long> {

    List<Paciente> findByPsicologoIdOrderByNome(Long psicologoId);

    List<Paciente> findByPsicologoIdAndAtivoAndNomeContainingIgnoreCaseOrderByNome(Long psicologoId,
            boolean ativo, String nome);

    boolean existsByPsicologoIdAndCpf(Long psicologoId, String cpf);

    boolean existsByPsicologoIdAndCpfAndIdNot(Long psicologoId, String cpf, Long id);

    // Usar no lugar do findById: filtrar pelo dono impede ver paciente de outro psicólogo.
    Optional<Paciente> findByIdAndPsicologoId(Long id, Long psicologoId);
}
