package com.plataformapsicologos.google;

import com.plataformapsicologos.google.GoogleException.Motivo;
import com.plataformapsicologos.paciente.Paciente;
import com.plataformapsicologos.psicologo.Psicologo;
import com.plataformapsicologos.sessao.Sessao;
import com.plataformapsicologos.sessao.SessaoRepository;
import com.plataformapsicologos.sessao.StatusSessao;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SincronizadorGoogleTest {

    private static final Long PSICOLOGO = 1L;
    private static final LocalDateTime DEZ_HORAS = LocalDateTime.of(2027, 1, 4, 10, 0);

    private final ConexaoGoogleRepository conexaoRepository = mock(ConexaoGoogleRepository.class);
    private final PendenciaGoogleRepository pendenciaRepository = mock(PendenciaGoogleRepository.class);
    private final SessaoRepository sessaoRepository = mock(SessaoRepository.class);
    private final FilaGoogle fila = mock(FilaGoogle.class);
    private final GoogleCliente google = mock(GoogleCliente.class);
    private final SincronizadorGoogle sincronizador = new SincronizadorGoogle(conexaoRepository,
            pendenciaRepository, sessaoRepository, fila, google);

    private final ConexaoGoogle conexao = new ConexaoGoogle(PSICOLOGO, "refresh");
    private final Paciente paciente = new Paciente(mock(Psicologo.class), "Ana Ficticia da Silva", "52998224725");

    @BeforeEach
    void umaPendenciaDaSessao7() {
        conexao.setAgendaId("agenda");
        when(google.isConfigurado()).thenReturn(true);
        when(google.novoAccessToken("refresh")).thenReturn("acesso");
        when(conexaoRepository.findByPrecisaReconectarFalse()).thenReturn(List.of(conexao));
        when(pendenciaRepository.findTop50ByPsicologoIdAndProximaTentativaLessThanEqualOrderById(eq(PSICOLOGO), any()))
                .thenReturn(List.of(new PendenciaGoogle(PSICOLOGO, 7L, DEZ_HORAS)));
    }

    @Test
    void enviaSoOPrimeiroNomeEOHorario() {
        sessao(StatusSessao.AGENDADA);

        sincronizador.sincronizar();

        verify(google).gravarEvento("acesso", "agenda",
                new GoogleCliente.Evento("sessao7", "Atendimento: Ana", DEZ_HORAS, DEZ_HORAS.plusMinutes(50)));
        verify(pendenciaRepository).concluir(any(), eq(0));
    }

    @Test
    void sessaoCanceladaOuComFaltaSaiDoGoogle() {
        sincronizador.sincronizar();
        sessao(StatusSessao.FALTOU);
        sincronizador.sincronizar();

        verify(google, org.mockito.Mockito.times(2)).apagarEvento("acesso", "agenda", "sessao7");
        verify(google, never()).gravarEvento(any(), any(), any());
    }

    @Test
    void criaAAgendaNaPrimeiraVez() {
        conexao.setAgendaId(null);
        when(google.criarAgenda("acesso")).thenReturn("nova");
        sessao(StatusSessao.AGENDADA);

        sincronizador.sincronizar();

        verify(conexaoRepository).definirAgenda(any(), eq("nova"));
        verify(google).gravarEvento(eq("acesso"), eq("nova"), any());
    }

    @Test
    void googleForaDoArMantemAPendencia() {
        sessao(StatusSessao.AGENDADA);
        falharAoGravar(Motivo.TEMPORARIO);

        sincronizador.sincronizar();

        verify(pendenciaRepository).adiar(any(), eq(0), any());
        verify(pendenciaRepository, never()).concluir(any(), anyInt());
    }

    @Test
    void acessoRemovidoPedeReconexao() {
        when(google.novoAccessToken("refresh")).thenThrow(new GoogleException(Motivo.SEM_AUTORIZACAO, "x"));

        sincronizador.sincronizar();

        verify(conexaoRepository).marcarParaReconectar(any());
        verify(pendenciaRepository, never()).concluir(any(), anyInt());
    }

    @Test
    void agendaApagadaNoGoogleERecriada() {
        sessao(StatusSessao.AGENDADA);
        falharAoGravar(Motivo.AGENDA_APAGADA);

        sincronizador.sincronizar();

        verify(conexaoRepository).definirAgenda(any(), eq(null));
        verify(fila).anotarFuturas(PSICOLOGO);
    }

    @Test
    void semCredenciaisNaoFazNada() {
        when(google.isConfigurado()).thenReturn(false);

        sincronizador.sincronizar();

        verifyNoInteractions(conexaoRepository, pendenciaRepository);
    }

    private void sessao(StatusSessao status) {
        when(sessaoRepository.comPaciente(7L, PSICOLOGO))
                .thenReturn(Optional.of(new Sessao(paciente, DEZ_HORAS, 50, status)));
    }

    private void falharAoGravar(Motivo motivo) {
        doThrow(new GoogleException(motivo, "x")).when(google).gravarEvento(any(), any(), any());
    }
}
