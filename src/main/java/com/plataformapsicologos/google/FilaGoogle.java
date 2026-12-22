package com.plataformapsicologos.google;

import com.plataformapsicologos.sessao.Sessao;
import com.plataformapsicologos.sessao.SessaoRepository;
import com.plataformapsicologos.sessao.StatusSessao;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

// Anota o que precisa ir para o Google. Não acessa a internet: quem envia é o SincronizadorGoogle.
@Service
public class FilaGoogle {

    private final ConexaoGoogleRepository conexaoRepository;
    private final PendenciaGoogleRepository pendenciaRepository;
    private final SessaoRepository sessaoRepository;

    public FilaGoogle(ConexaoGoogleRepository conexaoRepository, PendenciaGoogleRepository pendenciaRepository,
            SessaoRepository sessaoRepository) {
        this.conexaoRepository = conexaoRepository;
        this.pendenciaRepository = pendenciaRepository;
        this.sessaoRepository = sessaoRepository;
    }

    // Chamado dentro da transação que mudou as sessões: ou grava tudo, ou nada.
    @Transactional
    public void anotar(Long psicologoId, List<Sessao> sessoes) {
        if (sessoes.isEmpty() || !conexaoRepository.existsByPsicologoId(psicologoId)) {
            return;
        }
        LocalDateTime agora = LocalDateTime.now();
        List<Long> ids = sessoes.stream().map(sessao -> sessao.getId()).toList();
        Map<Long, PendenciaGoogle> jaAnotadas = pendenciaRepository.findBySessaoIdIn(ids).stream()
                .collect(Collectors.toMap(pendencia -> pendencia.getSessaoId(), Function.identity()));
        jaAnotadas.values().forEach(pendencia -> pendencia.mudouDeNovo(agora));
        pendenciaRepository.saveAll(ids.stream()
                .filter(id -> !jaAnotadas.containsKey(id))
                .map(id -> new PendenciaGoogle(psicologoId, id, agora))
                .toList());
    }

    // Ao conectar (ou recriar a agenda): leva o que já estava marcado daqui para a frente.
    @Transactional
    public void anotarFuturas(Long psicologoId) {
        anotar(psicologoId, sessaoRepository.findByPacientePsicologoIdAndStatusAndDataHoraGreaterThanEqual(
                psicologoId, StatusSessao.AGENDADA, LocalDateTime.now()));
    }
}
