package com.plataformapsicologos.google;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface PendenciaGoogleRepository extends JpaRepository<PendenciaGoogle, Long> {

    List<PendenciaGoogle> findBySessaoIdIn(Collection<Long> sessaoIds);

    List<PendenciaGoogle> findTop50ByPsicologoIdAndProximaTentativaLessThanEqualOrderById(Long psicologoId,
            LocalDateTime agora);

    long countByPsicologoId(Long psicologoId);

    // Só apaga se a sessão não mudou enquanto era enviada.
    @Transactional
    @Modifying
    @Query("delete from PendenciaGoogle p where p.id = :id and p.versao = :versao")
    int concluir(@Param("id") Long id, @Param("versao") int versao);

    @Transactional
    @Modifying
    @Query("update PendenciaGoogle p set p.tentativas = p.tentativas + 1, p.proximaTentativa = :quando "
            + "where p.id = :id and p.versao = :versao")
    int adiar(@Param("id") Long id, @Param("versao") int versao, @Param("quando") LocalDateTime quando);

    @Transactional
    @Modifying
    @Query("delete from PendenciaGoogle p where p.psicologoId = :psicologoId")
    void apagarDoPsicologo(@Param("psicologoId") Long psicologoId);
}
