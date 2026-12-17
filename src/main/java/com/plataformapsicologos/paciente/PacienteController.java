package com.plataformapsicologos.paciente;

import jakarta.validation.Valid;

import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// Só traduz HTTP: recebe a requisição, chama o PacienteService e escolhe a página.
// As regras (CPF repetido, dono do paciente) ficam no service.
@Controller
@RequestMapping("/pacientes")
public class PacienteController {

    // Provisório até o login: depois o id vem do usuário autenticado.
    private static final Long PSICOLOGO_ID = 1L;

    // Valores do filtro da lista (parâmetro "situacao" da URL).
    private static final String SITUACAO_ATIVOS = "ativos";
    private static final String SITUACAO_INATIVOS = "inativos";

    private static final String FORMULARIO = "pacientes/formulario";
    private static final String VOLTAR_PARA_LISTA = "redirect:/pacientes";

    private final PacienteService pacienteService;

    public PacienteController(PacienteService pacienteService) {
        this.pacienteService = pacienteService;
    }

    // Campo deixado em branco vira null, e não texto vazio.
    // Vale só para o formulário: na busca, nome vazio precisa continuar sendo "".
    @InitBinder("pacienteForm")
    void limparTextos(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
    }

    @GetMapping
    String listar(@RequestParam(defaultValue = "") String nome,
            @RequestParam(defaultValue = SITUACAO_ATIVOS) String situacao, Model model) {
        // Qualquer valor diferente de "inativos" mostra os ativos: o padrão é o caso do
        // dia a dia.
        boolean ativos = !SITUACAO_INATIVOS.equals(situacao);
        model.addAttribute("pacientes", pacienteService.listar(PSICOLOGO_ID, nome, ativos));
        model.addAttribute("nome", nome);
        model.addAttribute("situacao", ativos ? SITUACAO_ATIVOS : SITUACAO_INATIVOS);
        return "pacientes/lista";
    }

    @GetMapping("/novo")
    String novo(Model model) {
        model.addAttribute("pacienteForm", new PacienteForm());
        return FORMULARIO;
    }

    @PostMapping
    String salvar(@Valid @ModelAttribute PacienteForm pacienteForm, BindingResult erros,
            RedirectAttributes redirecionamento) {
        if (erros.hasErrors()) {
            return FORMULARIO;
        }

        try {
            pacienteService.cadastrar(PSICOLOGO_ID, pacienteForm);
        } catch (CpfDuplicadoException e) {
            erros.rejectValue("cpf", "cpf.duplicado", e.getMessage());
            return FORMULARIO;
        }

        redirecionamento.addFlashAttribute("sucesso", "Salvo com sucesso!");
        // Redireciona para o F5 não cadastrar de novo.
        return VOLTAR_PARA_LISTA;
    }

    @GetMapping("/{id}/editar")
    String editar(@PathVariable Long id, Model model) {
        model.addAttribute("pacienteForm", PacienteForm.de(pacienteService.buscar(PSICOLOGO_ID, id)));
        model.addAttribute("pacienteId", id);
        return FORMULARIO;
    }

    @PostMapping("/{id}")
    String atualizar(@PathVariable Long id, @Valid @ModelAttribute PacienteForm pacienteForm,
            BindingResult erros, Model model, RedirectAttributes redirecionamento) {
        // Confere o dono antes de olhar os erros: paciente alheio dá 404 mesmo com o form inválido.
        pacienteService.buscar(PSICOLOGO_ID, id);
        model.addAttribute("pacienteId", id);
        if (erros.hasErrors()) {
            return FORMULARIO;
        }

        try {
            pacienteService.atualizar(PSICOLOGO_ID, id, pacienteForm);
        } catch (CpfDuplicadoException e) {
            erros.rejectValue("cpf", "cpf.duplicado", e.getMessage());
            return FORMULARIO;
        }

        redirecionamento.addFlashAttribute("sucesso", "Salvo com sucesso!");
        return VOLTAR_PARA_LISTA;
    }

    // Muda dados, então é POST (protegido por CSRF). O service busca pelo dono, então
    // não dá para apagar paciente alheio.
    @PostMapping("/{id}/excluir")
    String excluir(@PathVariable Long id, RedirectAttributes redirecionamento) {
        try {
            pacienteService.excluir(PSICOLOGO_ID, id);
            redirecionamento.addFlashAttribute("sucesso", "Paciente excluído.");
        } catch (PacienteComHistoricoException e) {
            redirecionamento.addFlashAttribute("falha", e.getMessage());
        }
        return VOLTAR_PARA_LISTA;
    }
}
