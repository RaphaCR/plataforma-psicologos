package com.plataformapsicologos.agenda;

import com.plataformapsicologos.google.ConexaoGoogleService;
import com.plataformapsicologos.sessao.PacienteInativoException;
import com.plataformapsicologos.sessao.Sessao;

import jakarta.validation.Valid;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.TextStyle;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Controller
@RequestMapping("/agenda")
public class AgendaController {

    // Provisório até o login.
    private static final Long PSICOLOGO_ID = 1L;
    private static final Map<DayOfWeek, String> DIAS_DA_SEMANA = diasDaSemana();
    private static final String FORMULARIO = "agenda/formulario";

    private final AgendaService agendaService;
    private final ConexaoGoogleService conexaoGoogleService;

    public AgendaController(AgendaService agendaService, ConexaoGoogleService conexaoGoogleService) {
        this.agendaService = agendaService;
        this.conexaoGoogleService = conexaoGoogleService;
    }

    @GetMapping
    String ver(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dia,
            @RequestParam(name = "visao", defaultValue = "") String nomeDaVisao,
            @RequestParam(name = "de", defaultValue = "") String nomeDaOrigem, Model model) {
        LocalDate escolhido = dia == null ? LocalDate.now() : dia;
        Visao visao = Visao.de(nomeDaVisao);
        // De onde se abriu o dia: é para lá que o "Voltar" leva.
        Visao origem = Visao.de(nomeDaOrigem) == Visao.MES ? Visao.MES : Visao.SEMANA;

        model.addAttribute("dias", agendaService.dias(PSICOLOGO_ID, visao.primeiroDia(escolhido),
                visao.quantidadeDeDias(escolhido)));
        model.addAttribute("visao", visao.name().toLowerCase(Locale.ROOT));
        model.addAttribute("origem", visao == Visao.DIA ? origem.name().toLowerCase(Locale.ROOT) : null);
        model.addAttribute("visoes", Visao.values());
        model.addAttribute("tituloDoPeriodo", visao.titulo(escolhido));
        model.addAttribute("escolhido", escolhido);
        model.addAttribute("anterior", visao.mover(escolhido, -1));
        model.addAttribute("proximo", visao.mover(escolhido, 1));
        model.addAttribute("diasDaSemana", DIAS_DA_SEMANA.values());
        model.addAttribute("agora", LocalDateTime.now());
        model.addAttribute("googleParado", conexaoGoogleService.precisaReconectar(PSICOLOGO_ID));
        return "agenda/lista";
    }

    @GetMapping("/nova")
    String nova(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dia,
            @RequestParam(required = false) Long paciente, Model model) {
        prepararNova(model, paciente);
        model.addAttribute("agendamentoForm", AgendamentoForm.para(dia == null ? LocalDate.now() : dia));
        return FORMULARIO;
    }

    @PostMapping
    String marcar(@RequestParam Long pacienteId, @Valid @ModelAttribute AgendamentoForm agendamentoForm,
            BindingResult erros, Model model, RedirectAttributes redirecionamento) {
        if (!erros.hasErrors()) {
            try {
                List<Sessao> marcadas = agendaService.marcar(PSICOLOGO_ID, pacienteId, agendamentoForm);
                redirecionamento.addFlashAttribute("sucesso", marcadas.size() == 1
                        ? "Atendimento marcado."
                        : marcadas.size() + " atendimentos marcados.");
                return redirecionarPara(marcadas.getFirst());
            } catch (HorarioOcupadoException e) {
                erros.rejectValue("dataHora", "ocupado", e.getMessage());
            } catch (PacienteInativoException e) {
                redirecionamento.addFlashAttribute("falha", e.getMessage());
                return "redirect:/agenda";
            }
        }
        prepararNova(model, pacienteId);
        return FORMULARIO;
    }

    @GetMapping("/{id}/remarcar")
    String abrirRemarcacao(@PathVariable Long id, Model model) {
        Sessao sessao = prepararRemarcacao(model, id);
        model.addAttribute("agendamentoForm", AgendamentoForm.de(sessao));
        return FORMULARIO;
    }

    @PostMapping("/{id}")
    String remarcar(@PathVariable Long id, @Valid @ModelAttribute AgendamentoForm agendamentoForm,
            BindingResult erros, Model model, RedirectAttributes redirecionamento) {
        // Confere o dono antes de olhar os erros.
        prepararRemarcacao(model, id);
        if (erros.hasErrors()) {
            return FORMULARIO;
        }
        try {
            Sessao sessao = agendaService.remarcar(PSICOLOGO_ID, id, agendamentoForm);
            redirecionamento.addFlashAttribute("sucesso", "Atendimento remarcado.");
            return redirecionarPara(sessao);
        } catch (HorarioOcupadoException e) {
            erros.rejectValue("dataHora", "ocupado", e.getMessage());
            return FORMULARIO;
        }
    }

    @PostMapping("/{id}/cancelar")
    String cancelar(@PathVariable Long id, RedirectAttributes redirecionamento) {
        Sessao sessao = agendaService.cancelar(PSICOLOGO_ID, id);
        redirecionamento.addFlashAttribute("sucesso", "Atendimento cancelado.");
        return redirecionarPara(sessao);
    }

    @PostMapping("/{id}/cancelar-proximos")
    String cancelarProximos(@PathVariable Long id, RedirectAttributes redirecionamento) {
        Sessao sessao = agendaService.cancelarProximos(PSICOLOGO_ID, id);
        redirecionamento.addFlashAttribute("sucesso", "Atendimentos cancelados.");
        return redirecionarPara(sessao);
    }

    // Do domingo ao sábado, na ordem do calendário.
    private static Map<DayOfWeek, String> diasDaSemana() {
        Map<DayOfWeek, String> dias = new LinkedHashMap<>();
        for (int i = 0; i < DayOfWeek.values().length; i++) {
            DayOfWeek dia = DayOfWeek.SUNDAY.plus(i);
            dias.put(dia, dia.getDisplayName(TextStyle.SHORT, Locale.forLanguageTag("pt-BR")));
        }
        return Collections.unmodifiableMap(dias);
    }

    private static String redirecionarPara(Sessao sessao) {
        return "redirect:" + enderecoDoDia(sessao);
    }

    private static String enderecoDoDia(Sessao sessao) {
        return "/agenda?dia=" + sessao.getDataHora().toLocalDate();
    }

    private void prepararNova(Model model, Long pacienteId) {
        model.addAttribute("pacientes", agendaService.pacientesAtivos(PSICOLOGO_ID));
        model.addAttribute("pacienteId", pacienteId);
        model.addAttribute("diasDaSemana", DIAS_DA_SEMANA);
        model.addAttribute("titulo", "Marcar atendimento");
        model.addAttribute("acao", "/agenda");
        model.addAttribute("voltar", "/agenda");
    }

    private Sessao prepararRemarcacao(Model model, Long id) {
        Sessao sessao = agendaService.buscarAgendada(PSICOLOGO_ID, id);
        model.addAttribute("paciente", sessao.getPaciente());
        model.addAttribute("titulo", "Remarcar atendimento");
        model.addAttribute("acao", "/agenda/" + id);
        model.addAttribute("voltar", enderecoDoDia(sessao));
        return sessao;
    }
}
