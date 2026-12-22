package com.plataformapsicologos.google;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

public interface ConexaoGoogleRepository extends JpaRepository<ConexaoGoogle, Long> {

    Optional<ConexaoGoogle> findByPsicologoId(Long psicologoId);

    boolean existsByPsicologoId(Long psicologoId);

    List<ConexaoGoogle> findByPrecisaReconectarFalse();

    // Mudam só uma coluna: salvar o objeto inteiro poderia devolver um token antigo ao banco,
    // se a pessoa reconectasse durante o envio.
    @Transactional
    @Modifying
    @Query("update ConexaoGoogle c set c.agendaId = :agendaId where c.id = :id")
    int definirAgenda(@Param("id") Long id, @Param("agendaId") String agendaId);

    @Transactional
    @Modifying
    @Query("update ConexaoGoogle c set c.precisaReconectar = true where c.id = :id")
    int marcarParaReconectar(@Param("id") Long id);
}
