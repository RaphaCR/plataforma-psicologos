package com.plataformapsicologos.agenda;

import com.plataformapsicologos.google.FilaGoogle;
import com.plataformapsicologos.paciente.Paciente;
import com.plataformapsicologos.paciente.PacienteService;
import com.plataformapsicologos.psicologo.PsicologoRepository;
import com.plataformapsicologos.sessao.Sessao;
import com.plataformapsicologos.sessao.SessaoNaoEncontradaException;
import com.plataformapsicologos.sessao.SessaoRepository;
import com.plataformapsicologos.sessao.SessaoService;
import com.plataformapsicologos.sessao.StatusSessao;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

// Marcar, remarcar e cancelar. O agendamento é a própria Sessao com status AGENDADA.
@Service
@Transactional(readOnly = true)
public class AgendaService {

    public record Dia(LocalDate data, List<Sessao> sessoes) {

        private static final DateTimeFormatter ROTULO =
                DateTimeFormatter.ofPattern("EEE dd/MM", Locale.forLanguageTag("pt-BR"));

        public String rotulo() {
            return data.format(ROTULO);
        }

        public boolean noMesDe(LocalDate outro) {
            return YearMonth.from(data).equals(YearMonth.from(outro));
        }

        public boolean isHoje() {
            return data.equals(LocalDate.now());
        }
    }

    private final SessaoRepository sessaoRepository;
    private final SessaoService sessaoService;
    private final PacienteService pacienteService;
    private final PsicologoRepository psicologoRepository;
    private final FilaGoogle filaGoogle;

    public AgendaService(SessaoRepository sessaoRepository, SessaoService sessaoService,
            PacienteService pacienteService, PsicologoRepository psicologoRepository,
            FilaGoogle filaGoogle) {
        this.sessaoRepository = sessaoRepository;
        this.sessaoService = sessaoService;
        this.pacienteService = pacienteService;
        this.psicologoRepository = psicologoRepository;
        this.filaGoogle = filaGoogle;
    }

    // Um item por dia, inclusive os vazios.
    public List<Dia> dias(Long psicologoId, LocalDate primeiro, int quantidade) {
        Map<LocalDate, List<Sessao>> porDia = sessaoRepository
                .noPeriodo(psicologoId, primeiro.atStartOfDay(), primeiro.plusDays(quantidade).atStartOfDay())
                .stream()
                .collect(Collectors.groupingBy(sessao -> sessao.getDataHora().toLocalDate()));
        return IntStream.range(0, quantidade)
                .mapToObj(primeiro::plusDays)
                .map(data -> new Dia(data, porDia.getOrDefault(data, List.of())))
                .toList();
    }

    public List<Paciente> pacientesAtivos(Long psicologoId) {
        return pacienteService.listar(psicologoId, "", true);
    }

    // Sessão já concluída não se remarca nem se cancela pela agenda.
    public Sessao buscarAgendada(Long psicologoId, Long id) {
        Sessao sessao = sessaoService.buscar(psicologoId, id);
        if (sessao.getStatus() != StatusSessao.AGENDADA) {
            throw new SessaoNaoEncontradaException();
        }
        return sessao;
    }

    // Um atendimento avulso ou a série inteira. Se um horário estiver ocupado, nenhum é marcado.
    @Transactional
    public List<Sessao> marcar(Long psicologoId, Long pacienteId, AgendamentoForm form) {
        Paciente paciente = sessaoService.pacienteParaNovaSessao(psicologoId, pacienteId);
        List<LocalDateTime> horarios = form.horarios();
        exigirHorariosLivres(psicologoId, horarios, form.getDuracaoMinutos(), null);
        UUID serie = horarios.size() > 1 ? UUID.randomUUID() : null;
        List<Sessao> marcadas = sessaoRepository.saveAll(horarios.stream()
                .map(inicio -> new Sessao(paciente, inicio, form.getDuracaoMinutos(), StatusSessao.AGENDADA, serie))
                .toList());
        filaGoogle.anotar(psicologoId, marcadas);
        return marcadas;
    }

    @Transactional
    public Sessao remarcar(Long psicologoId, Long id, AgendamentoForm form) {
        Sessao sessao = buscarAgendada(psicologoId, id);
        // Checa ANTES de mudar a sessão (mesmo motivo do CPF em PacienteService.atualizar).
        LocalDateTime inicio = form.getDataHora();
        exigirHorariosLivres(psicologoId, List.of(inicio), form.getDuracaoMinutos(), id);
        sessao.atualizar(inicio, form.getDuracaoMinutos(), StatusSessao.AGENDADA);
        filaGoogle.anotar(psicologoId, List.of(sessao));
        return sessao;
    }

    // Cancelar apaga: o atendimento não aconteceu, então não há histórico a guardar.
    @Transactional
    public Sessao cancelar(Long psicologoId, Long id) {
        Sessao sessao = buscarAgendada(psicologoId, id);
        sessaoRepository.delete(sessao);
        filaGoogle.anotar(psicologoId, List.of(sessao));
        return sessao;
    }

    // Este e os próximos da mesma série. Os anteriores e os já concluídos ficam.
    @Transactional
    public Sessao cancelarProximos(Long psicologoId, Long id) {
        Sessao sessao = buscarAgendada(psicologoId, id);
        if (sessao.getSerie() == null) {
            throw new SessaoNaoEncontradaException();
        }
        List<Sessao> proximas = sessaoRepository
                .findBySerieAndPacientePsicologoIdAndStatusAndDataHoraGreaterThanEqual(
                        sessao.getSerie(), psicologoId, StatusSessao.AGENDADA, sessao.getDataHora());
        sessaoRepository.deleteAll(proximas);
        filaGoogle.anotar(psicologoId, proximas);
        return sessao;
    }

    // Os horários chegam em ordem crescente.
    private void exigirHorariosLivres(Long psicologoId, List<LocalDateTime> inicios, int duracao, Long idIgnorado) {
        // Um clique duplo manda dois pedidos juntos: a trava faz o segundo esperar o primeiro gravar.
        psicologoRepository.travar(psicologoId);
        // Volta a duração máxima para achar quem começou antes e ainda não terminou.
        LocalDateTime desde = inicios.getFirst().minusMinutes(Sessao.DURACAO_MAXIMA_MINUTOS);
        LocalDateTime ate = inicios.getLast().plusMinutes(duracao);
        List<Sessao> conflitos = sessaoRepository.noPeriodo(psicologoId, desde, ate).stream()
                .filter(existente -> existente.getStatus().isOcupaHorario())
                .filter(existente -> idIgnorado == null || !idIgnorado.equals(existente.getId()))
                .filter(existente -> inicios.stream()
                        .anyMatch(inicio -> existente.sobrepoe(inicio, inicio.plusMinutes(duracao))))
                .toList();
        if (!conflitos.isEmpty()) {
            throw new HorarioOcupadoException(conflitos);
        }
    }
}
