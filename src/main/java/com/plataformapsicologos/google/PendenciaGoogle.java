package com.plataformapsicologos.google;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

// "Esta sessão mudou, avise o Google." Gravada na mesma transação da mudança: se o Google
// ou a internet cair, o aviso continua aqui e é reenviado depois (padrão outbox).
@Entity
@Table(name = "pendencias_google")
public class PendenciaGoogle {

    private static final int ESPERA_MAXIMA_MINUTOS = 60;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "psicologo_id", nullable = false, updatable = false)
    private Long psicologoId;

    // Sem chave estrangeira de propósito: a sessão cancelada já foi apagada.
    @Column(name = "sessao_id", nullable = false, unique = true, updatable = false)
    private Long sessaoId;

    // Sobe a cada mudança. Se mudou durante o envio, a pendência não é apagada.
    @Column(nullable = false)
    private int versao;

    @Column(nullable = false)
    private int tentativas;

    @Column(name = "proxima_tentativa", nullable = false)
    private LocalDateTime proximaTentativa;

    protected PendenciaGoogle() {
    }

    public PendenciaGoogle(Long psicologoId, Long sessaoId, LocalDateTime agora) {
        this.psicologoId = psicologoId;
        this.sessaoId = sessaoId;
        this.proximaTentativa = agora;
    }

    public void mudouDeNovo(LocalDateTime agora) {
        this.versao++;
        this.tentativas = 0;
        this.proximaTentativa = agora;
    }

    // Espera cada vez mais (1, 2, 4... até 60 min) para não insistir com o Google fora do ar.
    public void adiar(LocalDateTime agora) {
        int espera = tentativas >= 6 ? ESPERA_MAXIMA_MINUTOS : 1 << tentativas;
        this.tentativas++;
        this.proximaTentativa = agora.plusMinutes(espera);
    }

    public Long getId() {
        return id;
    }

    public Long getSessaoId() {
        return sessaoId;
    }

    public int getVersao() {
        return versao;
    }

    public LocalDateTime getProximaTentativa() {
        return proximaTentativa;
    }
}
