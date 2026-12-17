package com.plataformapsicologos.documento;

import com.plataformapsicologos.paciente.Paciente;
import com.plataformapsicologos.paciente.PacienteService;
import com.plataformapsicologos.sessao.Sessao;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;

@Service
@Transactional(readOnly = true)
public class DocumentoService {

    // Arquivo pronto para download.
    public record Download(String nome, String tipoMime, byte[] conteudo) {
    }

    private final DocumentoRepository documentoRepository;
    private final PacienteService pacienteService;
    private final ArmazenamentoArquivos armazenamento;

    public DocumentoService(DocumentoRepository documentoRepository, PacienteService pacienteService,
            ArmazenamentoArquivos armazenamento) {
        this.documentoRepository = documentoRepository;
        this.pacienteService = pacienteService;
        this.armazenamento = armazenamento;
    }

    // Documentação do paciente (contrato, teste...). Prontuário entra pela sessão.
    @Transactional
    public void importar(Long psicologoId, Long pacienteId, MultipartFile arquivo) {
        Paciente paciente = pacienteService.buscar(psicologoId, pacienteId);
        gravar(paciente, null, TipoDocumento.OUTRO, arquivo);
    }

    // Quem chama (SessaoService) já conferiu que a sessão é do psicólogo.
    @Transactional
    public void anexarProntuario(Sessao sessao, MultipartFile arquivo) {
        gravar(sessao.getPaciente(), sessao, TipoDocumento.PRONTUARIO, arquivo);
    }

    public Download baixar(Long psicologoId, Long id) {
        Documento documento = buscar(psicologoId, id);
        return new Download(documento.getNomeOriginal(), documento.getFormato().getTipoMime(),
                armazenamento.ler(documento.getCodigoArquivo()));
    }

    // Os três devolvem o id do paciente, para a tela voltar à ficha certa.

    @Transactional
    public Long moverParaLixeira(Long psicologoId, Long id) {
        Documento documento = buscar(psicologoId, id);
        documento.moverParaLixeira();
        return documento.getPaciente().getId();
    }

    @Transactional
    public Long restaurar(Long psicologoId, Long id) {
        Documento documento = buscar(psicologoId, id);
        documento.restaurar();
        return documento.getPaciente().getId();
    }

    // Só sai de vez o que já está na lixeira: são sempre dois passos para perder um arquivo.
    @Transactional
    public Long apagarDeVez(Long psicologoId, Long id) {
        Documento documento = buscar(psicologoId, id);
        if (!documento.isNaLixeira()) {
            throw new DocumentoNaoEncontradoException();
        }
        Long pacienteId = documento.getPaciente().getId();
        apagar(documento);
        return pacienteId;
    }

    // Antes de excluir uma sessão: o prontuário dela vai para a lixeira em vez de sumir.
    @Transactional
    public void soltarDaSessao(Long sessaoId) {
        documentoRepository.findBySessaoId(sessaoId).forEach(documento -> documento.soltarDaSessao());
    }

    private Documento buscar(Long psicologoId, Long id) {
        return documentoRepository.findByIdAndPacientePsicologoId(id, psicologoId)
                .orElseThrow(DocumentoNaoEncontradoException::new);
    }

    private void gravar(Paciente paciente, Sessao sessao, TipoDocumento tipo, MultipartFile arquivo) {
        if (arquivo == null || arquivo.isEmpty()) {
            throw new ArquivoInvalidoException("Escolha um arquivo.");
        }
        String nome = limparNome(arquivo.getOriginalFilename());
        byte[] conteudo = conteudoDe(arquivo);
        FormatoArquivo formato = FormatoArquivo.identificar(nome, conteudo);

        String codigo = armazenamento.salvar(conteudo);
        // Se o banco falhar, o arquivo não pode ficar órfão no disco.
        aoTerminarTransacao(false, () -> armazenamento.excluir(codigo));
        documentoRepository.save(new Documento(paciente, sessao, tipo, nome, codigo, formato));
    }

    // O arquivo só sai do disco depois que o banco confirmar a exclusão.
    private void apagar(Documento documento) {
        String codigo = documento.getCodigoArquivo();
        documentoRepository.delete(documento);
        if (!aoTerminarTransacao(true, () -> armazenamento.excluir(codigo))) {
            armazenamento.excluir(codigo);
        }
    }

    // Devolve false se não há transação (nos testes sem banco).
    private static boolean aoTerminarTransacao(boolean comSucesso, Runnable acao) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return false;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                int esperado = comSucesso ? STATUS_COMMITTED : STATUS_ROLLED_BACK;
                if (status == esperado) {
                    acao.run();
                }
            }
        });
        return true;
    }

    // Tira caminho e caracteres de controle; o nome só é usado para mostrar e baixar.
    static String limparNome(String original) {
        String nome = original == null ? "" : original;
        nome = nome.substring(Math.max(nome.lastIndexOf('/'), nome.lastIndexOf('\\')) + 1)
                .replaceAll("\\p{Cntrl}", "")
                .trim();
        // Corta o começo, para a extensão continuar.
        return nome.length() > Documento.NOME_TAMANHO_MAXIMO
                ? nome.substring(nome.length() - Documento.NOME_TAMANHO_MAXIMO)
                : nome;
    }

    private static byte[] conteudoDe(MultipartFile arquivo) {
        try {
            return arquivo.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao receber o arquivo", e);
        }
    }
}
