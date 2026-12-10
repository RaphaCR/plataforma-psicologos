package com.plataformapsicologos.paciente;

import com.plataformapsicologos.psicologo.PsicologoRepository;

import jakarta.validation.Valid;

import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/pacientes")
public class PacienteController {

    // Provisório até o login: depois o id vem do usuário autenticado.
    private static final Long PSICOLOGO_ID = 1L;

    private final PacienteRepository pacienteRepository;
    private final PsicologoRepository psicologoRepository;

    public PacienteController(PacienteRepository pacienteRepository, PsicologoRepository psicologoRepository) {
        this.pacienteRepository = pacienteRepository;
        this.psicologoRepository = psicologoRepository;
    }

    // Campo deixado em branco vira null, e não texto vazio.
    // Vale só para o formulário: na busca, nome vazio precisa continuar sendo "".
    @InitBinder("pacienteForm")
    void limparTextos(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
    }

    @GetMapping
    String listar(@RequestParam(defaultValue = "") String nome, Model model) {
        model.addAttribute("pacientes",
                pacienteRepository.findByPsicologoIdAndNomeContainingIgnoreCaseOrderByNome(PSICOLOGO_ID, nome.trim()));
        model.addAttribute("nome", nome);
        return "pacientes/lista";
    }

    @GetMapping("/novo")
    String novo(Model model) {
        model.addAttribute("pacienteForm", new PacienteForm());
        return "pacientes/formulario";
    }

    @PostMapping
    String salvar(@Valid @ModelAttribute PacienteForm pacienteForm, BindingResult erros) {
        if (erros.hasErrors()) {
            return "pacientes/formulario";
        }

        Paciente paciente = new Paciente(psicologoRepository.getReferenceById(PSICOLOGO_ID),
                pacienteForm.getNome(), pacienteForm.getCpf());

        if (pacienteRepository.existsByPsicologoIdAndCpf(PSICOLOGO_ID, paciente.getCpf())) {
            erros.rejectValue("cpf", "cpf.duplicado", "Já existe um paciente com esse CPF");
            return "pacientes/formulario";
        }

        paciente.setEmail(pacienteForm.getEmail());
        paciente.setTelefone(pacienteForm.getTelefone());
        paciente.setDataNascimento(pacienteForm.getDataNascimento());
        pacienteRepository.save(paciente);

        // Redireciona para o F5 não cadastrar de novo.
        return "redirect:/pacientes";
    }
}
