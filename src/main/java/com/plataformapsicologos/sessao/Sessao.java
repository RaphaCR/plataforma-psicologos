package com.plataformapsicologos.sessao;

import com.plataformapsicologos.paciente.Paciente;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "sessoes")
public class Sessao {

    public static final int DURACAO_PADRAO_MINUTOS = 50;
    public static final int DURACAO_MINIMA_MINUTOS = 1;
    public static final int DURACAO_MAXIMA_MINUTOS = 480;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Muitas sessões para um paciente. O dono (psicólogo) é o do paciente.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "paciente_id", nullable = false, updatable = false)
    private Paciente paciente;

    @Column(name = "data_hora", nullable = false)
    private LocalDateTime dataHora;

    @Column(name = "duracao_minutos", nullable = false)
    private int duracaoMinutos;

    // STRING: se a ordem do enum mudar, o que está no banco continua certo.
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusSessao status;

    protected Sessao() {
    }

    public Sessao(Paciente paciente, LocalDateTime dataHora, int duracaoMinutos, StatusSessao status) {
        this.paciente = paciente;
        atualizar(dataHora, duracaoMinutos, status);
    }

    public void atualizar(LocalDateTime dataHora, int duracaoMinutos, StatusSessao status) {
        this.dataHora = dataHora;
        this.duracaoMinutos = duracaoMinutos;
        this.status = status;
    }

    public Long getId() {
        return id;
    }

    public Paciente getPaciente() {
        return paciente;
    }

    public LocalDateTime getDataHora() {
        return dataHora;
    }

    public int getDuracaoMinutos() {
        return duracaoMinutos;
    }

    public StatusSessao getStatus() {
        return status;
    }
}
