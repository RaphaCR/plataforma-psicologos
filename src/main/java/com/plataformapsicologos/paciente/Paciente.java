package com.plataformapsicologos.paciente;

import com.plataformapsicologos.psicologo.Psicologo;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import org.hibernate.annotations.ColumnDefault;
import org.hibernate.validator.constraints.br.CPF;

import java.time.LocalDate;
import java.util.Locale;

@Entity
// CPF único por psicólogo: dois psicólogos podem atender a mesma pessoa.
@Table(name = "pacientes", uniqueConstraints = @UniqueConstraint(columnNames = { "psicologo_id", "cpf" }))
public class Paciente {

    public static final int NOME_TAMANHO_MAXIMO = 120;
    public static final int EMAIL_TAMANHO_MAXIMO = 254;
    // Tamanho da coluna: o CPF é gravado criptografado, bem maior que 11 dígitos.
    public static final int CPF_COLUNA_TAMANHO = 64;

    // Telefone só com dígitos, DDD + número (fixo 10, celular 11). Ex.: 11987654321
    public static final String TELEFONE_FORMATO = "\\d{10,11}";
    public static final int TELEFONE_TAMANHO_MAXIMO = 11;

    // Limite do texto digitado (a coluna é TEXT: o valor criptografado fica ~1/3 maior).
    public static final int OBSERVACOES_TAMANHO_MAXIMO = 5000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Dono do registro: toda busca de paciente precisa filtrar por ele.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "psicologo_id", nullable = false, updatable = false)
    private Psicologo psicologo;

    @NotBlank
    @Size(max = NOME_TAMANHO_MAXIMO)
    @Column(nullable = false, length = NOME_TAMANHO_MAXIMO)
    private String nome;

    // Dado pessoal: nunca registrar em log e mascarar na tela.
    @NotBlank
    @CPF
    @Convert(converter = CpfCriptografadoConverter.class)
    @Column(nullable = false, length = CPF_COLUNA_TAMANHO)
    private String cpf;

    @Email
    @Size(max = EMAIL_TAMANHO_MAXIMO)
    @Column(length = EMAIL_TAMANHO_MAXIMO)
    private String email;

    @Pattern(regexp = TELEFONE_FORMATO, message = "Telefone deve ter DDD + número, só dígitos")
    @Column(length = TELEFONE_TAMANHO_MAXIMO)
    private String telefone;

    @Past
    @Column(name = "data_nascimento")
    private LocalDate dataNascimento;

    // Anotações clínicas: dado de saúde (LGPD, dado sensível). Gravado criptografado,
    // nunca registrar em log. Sem busca por este campo: o banco só vê texto cifrado.
    @Size(max = OBSERVACOES_TAMANHO_MAXIMO)
    @Convert(converter = TextoCriptografadoConverter.class)
    @Column(columnDefinition = "text")
    private String observacoes;

    // Inativo = parou de atender, mas o histórico fica. Excluir é só para cadastro errado.
    // @ColumnDefault: a coluna nasce com DEFAULT true, então pacientes que já estão no banco
    // ficam ativos (sem isso o PostgreSQL recusa criar coluna NOT NULL numa tabela com linhas).
    @ColumnDefault("true")
    @Column(nullable = false)
    private boolean ativo = true;

    // Exigido pelo JPA para montar o objeto a partir do banco; não use no código.
    protected Paciente() {
    }

    public Paciente(Psicologo psicologo, String nome, String cpf) {
        this.psicologo = psicologo;
        this.nome = nome;
        setCpf(cpf);
    }

    public Long getId() {
        return id;
    }

    public Psicologo getPsicologo() {
        return psicologo;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getCpf() {
        return cpf;
    }

    public void setCpf(String cpf) {
        this.cpf = normalizarCpf(cpf);
    }

    // Tira a pontuação, senão o mesmo CPF passaria duas vezes pelo unique.
    // Público para o service comparar CPFs do mesmo jeito que o banco guarda.
    public static String normalizarCpf(String cpf) {
        return cpf == null ? null : cpf.replaceAll("[.\\-\\s]", "");
    }

    public String getEmail() {
        return email;
    }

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

    public String getObservacoes() {
        return observacoes;
    }

    public void setObservacoes(String observacoes) {
        this.observacoes = observacoes;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public void setAtivo(boolean ativo) {
        this.ativo = ativo;
    }
}
