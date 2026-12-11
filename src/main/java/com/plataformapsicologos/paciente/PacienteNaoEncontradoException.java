package com.plataformapsicologos.paciente;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

// Vira 404. Serve também para paciente de outro psicólogo: não revela que ele existe.
@ResponseStatus(HttpStatus.NOT_FOUND)
public class PacienteNaoEncontradoException extends RuntimeException {
}
