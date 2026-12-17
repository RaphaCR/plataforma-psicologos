package com.plataformapsicologos.documento;

import com.plataformapsicologos.paciente.Paciente;
import com.plataformapsicologos.paciente.TextoCriptografadoConverter;
import com.plataformapsicologos.sessao.Sessao;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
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

// Dados de um arquivo importado. O conteúdo fica no disco (ArmazenamentoArquivos).
@Entity
@Table(name = "documentos")
public class Documento {

    public static final int NOME_TAMANHO_MAXIMO = 150;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "paciente_id", nullable = false, updatable = false)
    private Paciente paciente;

    // Preenchido só no prontuário de uma sessão. Vira null se a sessão for excluída.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sessao_id")
    private Sessao sessao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoDocumento tipo;

    // Criptografado: o nome do arquivo costuma conter o nome do paciente ou o diagnóstico.
    @Convert(converter = TextoCriptografadoConverter.class)
    @Column(name = "nome_original", nullable = false, columnDefinition = "text")
    private String nomeOriginal;

    @Column(name = "codigo_arquivo", nullable = false, unique = true, length = 36)
    private String codigoArquivo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private FormatoArquivo formato;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    // Preenchido = está na lixeira do fichário. O arquivo continua no disco até "apagar de vez".
    @Column(name = "removido_em")
    private LocalDateTime removidoEm;

    protected Documento() {
    }

    Documento(Paciente paciente, Sessao sessao, TipoDocumento tipo, String nomeOriginal,
            String codigoArquivo, FormatoArquivo formato) {
        this.paciente = paciente;
        this.sessao = sessao;
        this.tipo = tipo;
        this.nomeOriginal = nomeOriginal;
        this.codigoArquivo = codigoArquivo;
        this.formato = formato;
        this.criadoEm = LocalDateTime.now();
    }

    void moverParaLixeira() {
        if (removidoEm == null) {
            removidoEm = LocalDateTime.now();
        }
    }

    // A sessão foi excluída: o prontuário vai para a lixeira e, se restaurado, para a Documentação.
    void soltarDaSessao() {
        sessao = null;
        moverParaLixeira();
    }

    void restaurar() {
        removidoEm = null;
    }

    public boolean isNaLixeira() {
        return removidoEm != null;
    }

    public LocalDateTime getRemovidoEm() {
        return removidoEm;
    }

    public Long getId() {
        return id;
    }

    public Paciente getPaciente() {
        return paciente;
    }

    public Sessao getSessao() {
        return sessao;
    }

    public TipoDocumento getTipo() {
        return tipo;
    }

    public String getNomeOriginal() {
        return nomeOriginal;
    }

    String getCodigoArquivo() {
        return codigoArquivo;
    }

    public FormatoArquivo getFormato() {
        return formato;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }
}
