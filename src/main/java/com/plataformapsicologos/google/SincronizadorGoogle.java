package com.plataformapsicologos.google;

import com.plataformapsicologos.google.GoogleException.Motivo;
import com.plataformapsicologos.sessao.Sessao;
import com.plataformapsicologos.sessao.SessaoRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

// Esvazia a fila de tempos em tempos. Sem @Transactional: não se segura o banco esperando a internet.
@Component
public class SincronizadorGoogle {

    private static final Logger log = LoggerFactory.getLogger(SincronizadorGoogle.class);
    private static final int INTERVALO_SEGUNDOS = 10;

    private final ConexaoGoogleRepository conexaoRepository;
    private final PendenciaGoogleRepository pendenciaRepository;
    private final SessaoRepository sessaoRepository;
    private final FilaGoogle fila;
    private final GoogleCliente google;

    public SincronizadorGoogle(ConexaoGoogleRepository conexaoRepository,
            PendenciaGoogleRepository pendenciaRepository, SessaoRepository sessaoRepository, FilaGoogle fila,
            GoogleCliente google) {
        this.conexaoRepository = conexaoRepository;
        this.pendenciaRepository = pendenciaRepository;
        this.sessaoRepository = sessaoRepository;
        this.fila = fila;
        this.google = google;
    }

    @Scheduled(fixedDelay = INTERVALO_SEGUNDOS, timeUnit = TimeUnit.SECONDS)
    public void sincronizar() {
        if (google.isConfigurado()) {
            conexaoRepository.findByPrecisaReconectarFalse().forEach(this::sincronizar);
        }
    }

    private void sincronizar(ConexaoGoogle conexao) {
        List<PendenciaGoogle> pendencias = pendenciaRepository
                .findTop50ByPsicologoIdAndProximaTentativaLessThanEqualOrderById(
                        conexao.getPsicologoId(), LocalDateTime.now());
        if (pendencias.isEmpty()) {
            return;
        }
        PendenciaGoogle atual = pendencias.getFirst();
        try {
            String accessToken = google.novoAccessToken(conexao.getRefreshToken());
            if (conexao.getAgendaId() == null) {
                conexao.setAgendaId(google.criarAgenda(accessToken));
                conexaoRepository.definirAgenda(conexao.getId(), conexao.getAgendaId());
            }
            for (PendenciaGoogle pendencia : pendencias) {
                atual = pendencia;
                enviar(accessToken, conexao, pendencia);
                pendenciaRepository.concluir(pendencia.getId(), pendencia.getVersao());
            }
        } catch (GoogleException e) {
            log.warn("Google Agenda: {}", e.getMessage());
            tratar(e.getMotivo(), conexao, atual);
        }
    }

    // Olha como a sessão está AGORA, e não o que mudou: assim a ordem dos avisos não importa.
    private void enviar(String accessToken, ConexaoGoogle conexao, PendenciaGoogle pendencia) {
        String eventoId = "sessao" + pendencia.getSessaoId();
        Optional<Sessao> sessao = sessaoRepository.comPaciente(pendencia.getSessaoId(), conexao.getPsicologoId())
                .filter(encontrada -> encontrada.getStatus().isOcupaHorario());
        if (sessao.isPresent()) {
            google.gravarEvento(accessToken, conexao.getAgendaId(), evento(eventoId, sessao.get()));
        } else {
            google.apagarEvento(accessToken, conexao.getAgendaId(), eventoId);
        }
    }

    // Só o primeiro nome sai da plataforma: sobrenome, observações e prontuário nunca vão.
    private static GoogleCliente.Evento evento(String id, Sessao sessao) {
        String primeiroNome = sessao.getPaciente().getNome().strip().split("\\s+")[0];
        return new GoogleCliente.Evento(id, "Atendimento: " + primeiroNome, sessao.getDataHora(), sessao.getFim());
    }

    private void tratar(Motivo motivo, ConexaoGoogle conexao, PendenciaGoogle pendencia) {
        switch (motivo) {
            case SEM_AUTORIZACAO -> conexaoRepository.marcarParaReconectar(conexao.getId());
            case AGENDA_APAGADA -> {
                // A próxima rodada cria outra agenda e reenvia o que está marcado.
                conexaoRepository.definirAgenda(conexao.getId(), null);
                fila.anotarFuturas(conexao.getPsicologoId());
            }
            case TEMPORARIO -> {
                LocalDateTime agora = LocalDateTime.now();
                pendencia.adiar(agora);
                pendenciaRepository.adiar(pendencia.getId(), pendencia.getVersao(), pendencia.getProximaTentativa());
            }
        }
    }
}
