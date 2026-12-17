package com.plataformapsicologos.sessao;

import com.plataformapsicologos.documento.ArquivoInvalidoException;
import com.plataformapsicologos.paciente.Paciente;

import jakarta.validation.Valid;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// Aba Sessões: fichários dos pacientes e o registro das sessões.
@Controller
@RequestMapping("/sessoes")
public class FicharioController {

    // Provisório até o login.
    private static final Long PSICOLOGO_ID = 1L;
    private static final String SITUACAO_ATIVOS = "ativos";
    private static final String SITUACAO_INATIVOS = "inativos";
    private static final String FORMULARIO = "sessoes/formulario";

    private final SessaoService sessaoService;

    public FicharioController(SessaoService sessaoService) {
        this.sessaoService = sessaoService;
    }

    private static final String MENSAGEM_ARQUIVO_DE_NOVO =
            "Corrija o erro acima e selecione o arquivo de novo: o navegador não reenvia arquivos.";

    // Endereço da lista com a ficha do paciente aberta (usado no redirect e no "Cancelar").
    public static String enderecoDaFicha(Paciente paciente) {
        String situacao = paciente.isAtivo() ? SITUACAO_ATIVOS : SITUACAO_INATIVOS;
        return "/sessoes?situacao=" + situacao + "&aberto=" + paciente.getId() + "#paciente-" + paciente.getId();
    }

    public static String redirecionarPara(Paciente paciente) {
        return "redirect:" + enderecoDaFicha(paciente);
    }

    @GetMapping
    String listar(@RequestParam(defaultValue = "") String nome,
            @RequestParam(defaultValue = SITUACAO_ATIVOS) String situacao,
            @RequestParam(required = false) Long aberto, Model model) {
        boolean ativos = !SITUACAO_INATIVOS.equals(situacao);
        model.addAttribute("ficharios", sessaoService.ficharios(PSICOLOGO_ID, nome, ativos));
        model.addAttribute("nome", nome);
        model.addAttribute("situacao", ativos ? SITUACAO_ATIVOS : SITUACAO_INATIVOS);
        model.addAttribute("aberto", aberto);
        return "sessoes/lista";
    }

    @GetMapping("/paciente/{pacienteId}/nova")
    String nova(@PathVariable Long pacienteId, Model model, RedirectAttributes redirecionamento) {
        try {
            prepararNova(model, pacienteId);
        } catch (PacienteInativoException e) {
            redirecionamento.addFlashAttribute("falha", e.getMessage());
            return "redirect:/sessoes";
        }
        model.addAttribute("sessaoForm", SessaoForm.agora());
        return FORMULARIO;
    }

    @PostMapping("/paciente/{pacienteId}")
    String concluir(@PathVariable Long pacienteId, @Valid @ModelAttribute SessaoForm sessaoForm,
            BindingResult erros, @RequestParam(required = false) MultipartFile prontuario,
            Model model, RedirectAttributes redirecionamento) {
        try {
            prepararNova(model, pacienteId);
            if (erros.hasErrors()) {
                avisarArquivoDescartado(model, prontuario);
                return FORMULARIO;
            }
            Sessao sessao = sessaoService.concluir(PSICOLOGO_ID, pacienteId, sessaoForm, prontuario);
            redirecionamento.addFlashAttribute("sucesso", "Sessão concluída.");
            return redirecionarPara(sessao.getPaciente());
        } catch (PacienteInativoException e) {
            redirecionamento.addFlashAttribute("falha", e.getMessage());
            return "redirect:/sessoes";
        } catch (ArquivoInvalidoException e) {
            model.addAttribute("erroArquivo", e.getMessage());
            return FORMULARIO;
        }
    }

    @GetMapping("/{id}/editar")
    String editar(@PathVariable Long id, Model model) {
        Sessao sessao = prepararEdicao(model, id);
        model.addAttribute("sessaoForm", SessaoForm.de(sessao));
        return FORMULARIO;
    }

    @PostMapping("/{id}")
    String atualizar(@PathVariable Long id, @Valid @ModelAttribute SessaoForm sessaoForm,
            BindingResult erros, @RequestParam(required = false) MultipartFile prontuario,
            Model model, RedirectAttributes redirecionamento) {
        // Confere o dono antes de olhar os erros.
        prepararEdicao(model, id);
        if (erros.hasErrors()) {
            avisarArquivoDescartado(model, prontuario);
            return FORMULARIO;
        }
        try {
            Sessao sessao = sessaoService.atualizar(PSICOLOGO_ID, id, sessaoForm, prontuario);
            redirecionamento.addFlashAttribute("sucesso", "Salvo com sucesso!");
            return redirecionarPara(sessao.getPaciente());
        } catch (ArquivoInvalidoException e) {
            model.addAttribute("erroArquivo", e.getMessage());
            return FORMULARIO;
        }
    }

    @PostMapping("/{id}/excluir")
    String excluir(@PathVariable Long id, RedirectAttributes redirecionamento) {
        Paciente paciente = sessaoService.excluir(PSICOLOGO_ID, id);
        redirecionamento.addFlashAttribute("sucesso", "Sessão excluída.");
        return redirecionarPara(paciente);
    }

    // Sem o aviso, a sessão seria salva depois sem o prontuário e ficaria "Pendente" sem ninguém notar.
    private static void avisarArquivoDescartado(Model model, MultipartFile prontuario) {
        if (prontuario != null && !prontuario.isEmpty()) {
            model.addAttribute("erroArquivo", MENSAGEM_ARQUIVO_DE_NOVO);
        }
    }

    private void prepararNova(Model model, Long pacienteId) {
        Paciente paciente = sessaoService.pacienteParaNovaSessao(PSICOLOGO_ID, pacienteId);
        model.addAttribute("paciente", paciente);
        model.addAttribute("voltar", enderecoDaFicha(paciente));
        model.addAttribute("acao", "/sessoes/paciente/" + pacienteId);
        model.addAttribute("titulo", "Concluir sessão");
        model.addAttribute("statusPossiveis", StatusSessao.values());
    }

    private Sessao prepararEdicao(Model model, Long id) {
        Sessao sessao = sessaoService.buscar(PSICOLOGO_ID, id);
        model.addAttribute("paciente", sessao.getPaciente());
        model.addAttribute("voltar", enderecoDaFicha(sessao.getPaciente()));
        model.addAttribute("acao", "/sessoes/" + id);
        model.addAttribute("titulo", "Editar sessão");
        model.addAttribute("statusPossiveis", StatusSessao.values());
        return sessao;
    }
}
