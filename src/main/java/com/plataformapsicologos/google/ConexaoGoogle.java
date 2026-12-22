package com.plataformapsicologos.google;

import com.plataformapsicologos.paciente.TextoCriptografadoConverter;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

// A autorização que o psicólogo deu para a plataforma escrever no Google Agenda dele.
@Entity
@Table(name = "conexoes_google")
public class ConexaoGoogle {

    private static final int TOKEN_TAMANHO_MAXIMO = 2000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "psicologo_id", nullable = false, unique = true, updatable = false)
    private Long psicologoId;

    // Vale como uma senha da agenda: criptografado no banco e nunca em log ou tela.
    @Convert(converter = TextoCriptografadoConverter.class)
    @Column(name = "refresh_token", nullable = false, length = TOKEN_TAMANHO_MAXIMO)
    private String refreshToken;

    // Agenda "Consultório" criada pela plataforma. Vazia até a primeira sincronização.
    @Column(name = "agenda_id")
    private String agendaId;

    // O Google recusou o token (acesso removido, por exemplo): só autorizando de novo.
    @Column(name = "precisa_reconectar", nullable = false)
    private boolean precisaReconectar;

    protected ConexaoGoogle() {
    }

    public ConexaoGoogle(Long psicologoId, String refreshToken) {
        this.psicologoId = psicologoId;
        this.refreshToken = refreshToken;
    }

    public void renovar(String novoRefreshToken) {
        this.refreshToken = novoRefreshToken;
        this.precisaReconectar = false;
    }

    public Long getId() {
        return id;
    }

    public Long getPsicologoId() {
        return psicologoId;
    }

    public String getRefreshToken() {
        return refreshToken;
    }

    public String getAgendaId() {
        return agendaId;
    }

    public void setAgendaId(String agendaId) {
        this.agendaId = agendaId;
    }

    public boolean isPrecisaReconectar() {
        return precisaReconectar;
    }
}
