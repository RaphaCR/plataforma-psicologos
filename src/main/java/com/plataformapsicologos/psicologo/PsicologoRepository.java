package com.plataformapsicologos.psicologo;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PsicologoRepository extends JpaRepository<Psicologo, Long> {

    // SELECT ... FOR UPDATE: segura a linha até o fim da transação (um agendamento por vez).
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Psicologo p where p.id = :id")
    Optional<Psicologo> travar(@Param("id") Long id);

}
