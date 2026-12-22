package com.plataformapsicologos.agenda;

import com.plataformapsicologos.google.FilaGoogle;
import com.plataformapsicologos.paciente.Paciente;
import com.plataformapsicologos.paciente.PacienteService;
import com.plataformapsicologos.psicologo.Psicologo;
import com.plataformapsicologos.psicologo.PsicologoRepository;
import com.plataformapsicologos.sessao.PacienteInativoException;
import com.plataformapsicologos.sessao.Sessao;
import com.plataformapsicologos.sessao.SessaoNaoEncontradaException;
import com.plataformapsicologos.sessao.SessaoRepository;
import com.plataformapsicologos.sessao.SessaoService;
import com.plataformapsicologos.sessao.StatusSessao;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AgendaServiceTest {

    private static final Long PSICOLOGO = 1L;
    private static final Long OUTRO_PSICOLOGO = 2L;
    private static final Long PACIENTE = 10L;
    private static final Long SESSAO = 20L;
    private static final LocalDateTime DEZ_HORAS = LocalDateTime.of(2999, 1, 7, 10, 0);

    private final SessaoRepository sessaoRepository = mock(SessaoRepository.class);
    private final SessaoService sessaoService = mock(SessaoService.class);
    private final PsicologoRepository psicologoRepository = mock(PsicologoRepository.class);
    private final FilaGoogle filaGoogle = mock(FilaGoogle.class);
    private final AgendaService service = new AgendaService(sessaoRepository, sessaoService,
            mock(PacienteService.class), psicologoRepository, filaGoogle);

    private final Paciente paciente = new Paciente(mock(Psicologo.class), "Ana Ficticia", "52998224725");

    @Test
    void marcaEmHorarioLivreComATrava() {
        when(sessaoService.pacienteParaNovaSessao(PSICOLOGO, PACIENTE)).thenReturn(paciente);
        when(sessaoRepository.saveAll(any())).thenAnswer(chamada -> chamada.getArgument(0));

        List<Sessao> marcadas = service.marcar(PSICOLOGO, PACIENTE, form(DEZ_HORAS));

        assertEquals(1, marcadas.size());
        Sessao marcada = marcadas.getFirst();
        assertNull(marcada.getSerie());

        assertEquals(StatusSessao.AGENDADA, marcada.getStatus());
        assertEquals(DEZ_HORAS, marcada.getDataHora());
        verify(psicologoRepository).travar(PSICOLOGO);
        verify(filaGoogle).anotar(PSICOLOGO, marcadas);
    }

    @Test
    void naoMarcaEmHorarioOcupado() {
        when(sessaoService.pacienteParaNovaSessao(PSICOLOGO, PACIENTE)).thenReturn(paciente);
        jaExiste(SESSAO, StatusSessao.AGENDADA);

        assertThrows(HorarioOcupadoException.class, () -> service.marcar(PSICOLOGO, PACIENTE, form(DEZ_HORAS)));
        verify(sessaoRepository, never()).saveAll(any());
    }

    @ParameterizedTest
    @EnumSource(names = { "FALTOU", "REAGENDADA" })
    void faltaEReagendadaLiberamOHorario(StatusSessao status) {
        when(sessaoService.pacienteParaNovaSessao(PSICOLOGO, PACIENTE)).thenReturn(paciente);
        jaExiste(SESSAO, status);

        service.marcar(PSICOLOGO, PACIENTE, form(DEZ_HORAS));

        verify(sessaoRepository).saveAll(any());
    }

    @Test
    void repeticaoMarcaTodasNaMesmaSerie() {
        when(sessaoService.pacienteParaNovaSessao(PSICOLOGO, PACIENTE)).thenReturn(paciente);
        when(sessaoRepository.saveAll(any())).thenAnswer(chamada -> chamada.getArgument(0));

        List<Sessao> marcadas = service.marcar(PSICOLOGO, PACIENTE, semanal(3));

        assertEquals(3, marcadas.size());
        assertEquals(DEZ_HORAS.plusWeeks(2), marcadas.getLast().getDataHora());
        assertNotNull(marcadas.getFirst().getSerie());
        assertEquals(1, marcadas.stream().map(Sessao::getSerie).distinct().count());
    }

    @Test
    void umConflitoNoMeioImpedeASerieInteira() {
        when(sessaoService.pacienteParaNovaSessao(PSICOLOGO, PACIENTE)).thenReturn(paciente);
        Sessao existente = new Sessao(paciente, DEZ_HORAS.plusWeeks(1).plusMinutes(20), 50, StatusSessao.AGENDADA);
        when(sessaoRepository.noPeriodo(any(), any(), any())).thenReturn(List.of(existente));

        assertThrows(HorarioOcupadoException.class, () -> service.marcar(PSICOLOGO, PACIENTE, semanal(3)));
        verify(sessaoRepository, never()).saveAll(any());
    }

    @Test
    void cancelarProximosSoApagaAgendadasDaSerieAPartirDaEscolhida() {
        UUID serie = UUID.randomUUID();
        Sessao escolhida = new Sessao(paciente, DEZ_HORAS, 50, StatusSessao.AGENDADA, serie);
        List<Sessao> proximas = List.of(escolhida);
        when(sessaoService.buscar(PSICOLOGO, SESSAO)).thenReturn(escolhida);
        when(sessaoRepository.findBySerieAndPacientePsicologoIdAndStatusAndDataHoraGreaterThanEqual(
                serie, PSICOLOGO, StatusSessao.AGENDADA, DEZ_HORAS)).thenReturn(proximas);

        service.cancelarProximos(PSICOLOGO, SESSAO);

        verify(sessaoRepository).deleteAll(proximas);
        verify(filaGoogle).anotar(PSICOLOGO, proximas);
    }

    @Test
    void avulsaNaoTemProximos() {
        when(sessaoService.buscar(PSICOLOGO, SESSAO))
                .thenReturn(new Sessao(paciente, DEZ_HORAS, 50, StatusSessao.AGENDADA));

        assertThrows(SessaoNaoEncontradaException.class, () -> service.cancelarProximos(PSICOLOGO, SESSAO));
        verify(sessaoRepository, never()).deleteAll(any());
    }

    @Test
    void naoMarcaParaPacienteInativo() {
        when(sessaoService.pacienteParaNovaSessao(PSICOLOGO, PACIENTE)).thenThrow(new PacienteInativoException());

        assertThrows(PacienteInativoException.class, () -> service.marcar(PSICOLOGO, PACIENTE, form(DEZ_HORAS)));
        verify(sessaoRepository, never()).saveAll(any());
    }

    @Test
    void remarcarNaoConflitaConsigoMesma() {
        Sessao sessao = new Sessao(paciente, DEZ_HORAS, 50, StatusSessao.AGENDADA);
        when(sessaoService.buscar(PSICOLOGO, SESSAO)).thenReturn(sessao);
        jaExiste(SESSAO, StatusSessao.AGENDADA);

        service.remarcar(PSICOLOGO, SESSAO, form(DEZ_HORAS.plusMinutes(10)));

        assertEquals(DEZ_HORAS.plusMinutes(10), sessao.getDataHora());
    }

    @Test
    void remarcarParaHorarioOcupadoNaoMudaASessao() {
        Sessao sessao = new Sessao(paciente, DEZ_HORAS, 50, StatusSessao.AGENDADA);
        when(sessaoService.buscar(PSICOLOGO, SESSAO)).thenReturn(sessao);
        jaExiste(99L, StatusSessao.AGENDADA);

        assertThrows(HorarioOcupadoException.class,
                () -> service.remarcar(PSICOLOGO, SESSAO, form(DEZ_HORAS.plusHours(2))));
        assertEquals(DEZ_HORAS, sessao.getDataHora());
    }

    @Test
    void naoCancelaSessaoJaConcluida() {
        when(sessaoService.buscar(PSICOLOGO, SESSAO))
                .thenReturn(new Sessao(paciente, DEZ_HORAS, 50, StatusSessao.REALIZADA));

        assertThrows(SessaoNaoEncontradaException.class, () -> service.cancelar(PSICOLOGO, SESSAO));
        verify(sessaoRepository, never()).delete(any());
    }

    @Test
    void naoCancelaSessaoDeOutroPsicologo() {
        when(sessaoService.buscar(OUTRO_PSICOLOGO, SESSAO)).thenThrow(new SessaoNaoEncontradaException());

        assertThrows(SessaoNaoEncontradaException.class, () -> service.cancelar(OUTRO_PSICOLOGO, SESSAO));
        verify(sessaoRepository, never()).delete(any());
    }

    @Test
    void semanaTrazTambemOsDiasVazios() {
        LocalDate segunda = LocalDate.of(2999, 1, 7);
        Sessao sessao = new Sessao(paciente, segunda.plusDays(2).atTime(10, 0), 50, StatusSessao.AGENDADA);
        when(sessaoRepository.noPeriodo(PSICOLOGO, segunda.atStartOfDay(), segunda.plusDays(7).atStartOfDay()))
                .thenReturn(List.of(sessao));

        List<AgendaService.Dia> dias = service.dias(PSICOLOGO, segunda, 7);

        assertEquals(7, dias.size());
        assertEquals(List.of(), dias.get(0).sessoes());
        assertEquals(List.of(sessao), dias.get(2).sessoes());
    }

    // sobrepoe() fixo em true: aqui se testa o service; a regra tem teste próprio.
    private void jaExiste(Long id, StatusSessao status) {
        Sessao existente = mock(Sessao.class);
        when(existente.getId()).thenReturn(id);
        when(existente.getStatus()).thenReturn(status);
        when(existente.getDataHora()).thenReturn(DEZ_HORAS);
        when(existente.getFim()).thenReturn(DEZ_HORAS.plusMinutes(50));
        when(existente.sobrepoe(any(), any())).thenReturn(true);
        when(sessaoRepository.noPeriodo(any(), any(), any())).thenReturn(List.of(existente));
    }

    private static AgendamentoForm semanal(int semanas) {
        AgendamentoForm form = form(DEZ_HORAS);
        form.setDiasDaSemana(EnumSet.of(DayOfWeek.from(DEZ_HORAS)));
        form.setRepetirAte(DEZ_HORAS.toLocalDate().plusWeeks(semanas - 1));
        return form;
    }

    private static AgendamentoForm form(LocalDateTime dataHora) {
        AgendamentoForm form = new AgendamentoForm();
        form.setDataHora(dataHora);
        return form;
    }
}
