package com.plataformapsicologos.psicologo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.Locale;

@Entity
@Table(name = "psicologos")
public class Psicologo {

    public static final int NOME_TAMANHO_MAXIMO = 120;
    public static final int EMAIL_TAMANHO_MAXIMO = 254;

    // CRP: região (2 dígitos) + barra + número de registro. Ex.: 06/123456
    public static final String CRP_FORMATO = "\\d{2}/\\d{1,6}";
    public static final int CRP_TAMANHO_MAXIMO = 9;

    // Telefone só com dígitos, DDD + número (fixo 10, celular 11). Ex.: 11987654321
    public static final String TELEFONE_FORMATO = "\\d{10,11}";
    public static final int TELEFONE_TAMANHO_MAXIMO = 11;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = NOME_TAMANHO_MAXIMO)
    @Column(nullable = false, length = NOME_TAMANHO_MAXIMO)
    private String nome;

    @NotBlank
    @Pattern(regexp = CRP_FORMATO, message = "CRP deve estar no formato 06/123456")
    @Column(nullable = false, unique = true, length = CRP_TAMANHO_MAXIMO)
    private String crp;

    @NotBlank
    @Email
    @Size(max = EMAIL_TAMANHO_MAXIMO)
    @Column(nullable = false, unique = true, length = EMAIL_TAMANHO_MAXIMO)
    private String email;

    @Pattern(regexp = TELEFONE_FORMATO, message = "Telefone deve ter DDD + número, só dígitos")
    @Column(length = TELEFONE_TAMANHO_MAXIMO)
    private String telefone;

    @Past
    @Column(name = "data_nascimento")
    private LocalDate dataNascimento;

    // Exigido pelo JPA para montar o objeto a partir do banco; não use no código.
    protected Psicologo() {
    }

    public Psicologo(String nome, String crp, String email) {
        this.nome = nome;
        this.crp = crp;
        setEmail(email);
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getCrp() {
        return crp;
    }

    public void setCrp(String crp) {
        this.crp = crp;
    }

    public String getEmail() {
        return email;
    }

    // E-mail sempre em minúsculo: o unique do Postgres diferencia maiúsculas (Ana@
    // ≠ ana@).
    public void setEmail(String email) {
        this.email = email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    public String getTelefone() {
        return telefone;
    }

    public void setTelefone(String telefone) {
        this.telefone = telefone;
    }

    public LocalDate getDataNascimento() {
        return dataNascimento;
    }

    public void setDataNascimento(LocalDate dataNascimento) {
        this.dataNascimento = dataNascimento;
    }
}
