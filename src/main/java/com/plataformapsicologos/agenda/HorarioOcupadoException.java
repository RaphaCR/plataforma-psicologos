package com.plataformapsicologos.agenda;

import com.plataformapsicologos.sessao.Sessao;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

public class HorarioOcupadoException extends RuntimeException {

    private static final int MAXIMO_NA_MENSAGEM = 5;
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    public HorarioOcupadoException(List<Sessao> existentes) {
        super(mensagem(existentes));
    }

    private static String mensagem(List<Sessao> existentes) {
        String horarios = existentes.stream().limit(MAXIMO_NA_MENSAGEM)
                .map(sessao -> sessao.getDataHora().format(DATA) + " das " + sessao.getDataHora().format(HORA)
                        + " às " + sessao.getFim().format(HORA))
                .collect(Collectors.joining("; "));
        int restantes = existentes.size() - MAXIMO_NA_MENSAGEM;
        return "Nada foi marcado. Horário ocupado: " + horarios + (restantes > 0 ? " e mais " + restantes : "") + ".";
    }
}
