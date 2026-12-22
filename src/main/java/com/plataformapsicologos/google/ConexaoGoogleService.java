package com.plataformapsicologos.google;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class ConexaoGoogleService {

    private static final Logger log = LoggerFactory.getLogger(ConexaoGoogleService.class);

    private final ConexaoGoogleRepository conexaoRepository;
    private final PendenciaGoogleRepository pendenciaRepository;
    private final FilaGoogle fila;
    private final GoogleCliente google;

    public ConexaoGoogleService(ConexaoGoogleRepository conexaoRepository,
            PendenciaGoogleRepository pendenciaRepository, FilaGoogle fila, GoogleCliente google) {
        this.conexaoRepository = conexaoRepository;
        this.pendenciaRepository = pendenciaRepository;
        this.fila = fila;
        this.google = google;
    }

    public Optional<ConexaoGoogle> buscar(Long psicologoId) {
        return conexaoRepository.findByPsicologoId(psicologoId);
    }

    public boolean precisaReconectar(Long psicologoId) {
        return buscar(psicologoId).filter(conexao -> conexao.isPrecisaReconectar()).isPresent();
    }

    public long pendentes(Long psicologoId) {
        return pendenciaRepository.countByPsicologoId(psicologoId);
    }

    // Reconectar aproveita a mesma agenda "Consultório".
    @Transactional
    public void conectar(Long psicologoId, String refreshToken) {
        ConexaoGoogle conexao = buscar(psicologoId).orElse(null);
        if (conexao == null) {
            conexaoRepository.saveAndFlush(new ConexaoGoogle(psicologoId, refreshToken));
        } else {
            conexao.renovar(refreshToken);
        }
        fila.anotarFuturas(psicologoId);
    }

    // Tira o acesso também no Google. Se ele não responder, apaga o token daqui mesmo assim.
    @Transactional
    public boolean desconectar(Long psicologoId) {
        ConexaoGoogle conexao = buscar(psicologoId).orElse(null);
        if (conexao == null) {
            return true;
        }
        pendenciaRepository.apagarDoPsicologo(psicologoId);
        conexaoRepository.delete(conexao);
        try {
            google.revogar(conexao.getRefreshToken());
            return true;
        } catch (GoogleException e) {
            log.warn("Google Agenda: {}", e.getMessage());
            return conexao.isPrecisaReconectar();
        }
    }
}
