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
import java.util.UUID;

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

    // Igual nas sessões marcadas juntas ("toda segunda às 10h"); vazia nas avulsas.
    @Column(updatable = false)
    private UUID serie;

    protected Sessao() {
    }

    public Sessao(Paciente paciente, LocalDateTime dataHora, int duracaoMinutos, StatusSessao status) {
        this(paciente, dataHora, duracaoMinutos, status, null);
    }

    public Sessao(Paciente paciente, LocalDateTime dataHora, int duracaoMinutos, StatusSessao status, UUID serie) {
        this.paciente = paciente;
        this.serie = serie;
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

    public LocalDateTime getFim() {
        return dataHora.plusMinutes(duracaoMinutos);
    }

    // Esta sessão ocupa algum minuto do intervalo [outroInicio, outroFim)?
    // Horários colados (uma termina 10:50 e a outra começa 10:50) NÃO se sobrepõem.
    public boolean sobrepoe(LocalDateTime outroInicio, LocalDateTime outroFim) {
        return dataHora.isBefore(outroFim) && outroInicio.isBefore(getFim());
    }

    public int getDuracaoMinutos() {
        return duracaoMinutos;
    }

    public UUID getSerie() {
        return serie;
    }

    public StatusSessao getStatus() {
        return status;
    }
}
