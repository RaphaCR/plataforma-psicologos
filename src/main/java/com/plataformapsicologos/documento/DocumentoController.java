package com.plataformapsicologos.documento;

import com.plataformapsicologos.paciente.PacienteService;
import com.plataformapsicologos.sessao.FicharioController;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.nio.charset.StandardCharsets;

@Controller
@RequestMapping("/documentos")
public class DocumentoController {

    // Provisório até o login.
    private static final Long PSICOLOGO_ID = 1L;

    private final DocumentoService documentoService;
    private final PacienteService pacienteService;

    public DocumentoController(DocumentoService documentoService, PacienteService pacienteService) {
        this.documentoService = documentoService;
        this.pacienteService = pacienteService;
    }

    @PostMapping("/paciente/{pacienteId}")
    String importar(@PathVariable Long pacienteId, @RequestParam MultipartFile arquivo, RedirectAttributes redirecionamento) {
        try {
            documentoService.importar(PSICOLOGO_ID, pacienteId, arquivo);
            redirecionamento.addFlashAttribute("sucesso", "Documento importado.");
        } catch (ArquivoInvalidoException e) {
            redirecionamento.addFlashAttribute("falha", e.getMessage());
        }
        return voltarParaFicha(pacienteId);
    }

    // Sempre como anexo: o navegador baixa em vez de abrir dentro do site.
    @GetMapping("/{id}")
    ResponseEntity<byte[]> baixar(@PathVariable Long id) {
        DocumentoService.Download download = documentoService.baixar(PSICOLOGO_ID, id);
        ContentDisposition anexo = ContentDisposition.attachment()
                .filename(download.nome(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, anexo.toString())
                .contentType(MediaType.parseMediaType(download.tipoMime()))
                .body(download.conteudo());
    }

    @PostMapping("/{id}/remover")
    String remover(@PathVariable Long id, RedirectAttributes redirecionamento) {
        Long pacienteId = documentoService.moverParaLixeira(PSICOLOGO_ID, id);
        redirecionamento.addFlashAttribute("sucesso", "Arquivo movido para a lixeira.");
        return voltarParaFicha(pacienteId);
    }

    @PostMapping("/{id}/restaurar")
    String restaurar(@PathVariable Long id, RedirectAttributes redirecionamento) {
        Long pacienteId = documentoService.restaurar(PSICOLOGO_ID, id);
        redirecionamento.addFlashAttribute("sucesso", "Arquivo restaurado.");
        return voltarParaFicha(pacienteId);
    }

    @PostMapping("/{id}/apagar")
    String apagar(@PathVariable Long id, RedirectAttributes redirecionamento) {
        Long pacienteId = documentoService.apagarDeVez(PSICOLOGO_ID, id);
        redirecionamento.addFlashAttribute("sucesso", "Arquivo apagado de vez.");
        return voltarParaFicha(pacienteId);
    }

    private String voltarParaFicha(Long pacienteId) {
        return FicharioController.redirecionarPara(pacienteService.buscar(PSICOLOGO_ID, pacienteId));
    }
}
