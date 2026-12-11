package com.plataformapsicologos.paciente;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import org.hibernate.validator.constraints.br.CPF;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

// Só os campos que o usuário pode preencher: id e psicólogo nunca vêm da tela.
public class PacienteForm {

    @NotBlank(message = "Informe o nome")
    @Size(max = Paciente.NOME_TAMANHO_MAXIMO, message = "Nome muito longo")
    private String nome;

    @NotBlank(message = "Informe o CPF")
    @CPF(message = "CPF inválido")
    private String cpf;

    @Email(message = "E-mail inválido")
    @Size(max = Paciente.EMAIL_TAMANHO_MAXIMO, message = "E-mail muito longo")
    private String email;

    @Pattern(regexp = Paciente.TELEFONE_FORMATO, message = "DDD + número, só dígitos")
    private String telefone;

    @Past(message = "A data deve estar no passado")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dataNascimento;

    @Size(max = Paciente.OBSERVACOES_TAMANHO_MAXIMO,
            message = "Observações muito longas (máximo " + Paciente.OBSERVACOES_TAMANHO_MAXIMO + " caracteres)")
    private String observacoes;

    // Só aparece na edição: paciente novo sempre nasce ativo.
    private boolean ativo = true;

    // Preenche o formulário de edição com os dados atuais.
    static PacienteForm de(Paciente paciente) {
        PacienteForm form = new PacienteForm();
        form.nome = paciente.getNome();
        form.cpf = paciente.getCpf();
        form.email = paciente.getEmail();
        form.telefone = paciente.getTelefone();
        form.dataNascimento = paciente.getDataNascimento();
        form.observacoes = paciente.getObservacoes();
        form.ativo = paciente.isAtivo();
        return form;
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
        this.cpf = cpf;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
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
