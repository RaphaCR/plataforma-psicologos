package com.plataformapsicologos.psicologo;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Provisório até existir login (etapa 5): garante que exista um psicólogo no banco,
 * para que todo paciente já nasça ligado a um psicologo_id.
 */
@Component
public class PsicologoPadraoInicializador implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(PsicologoPadraoInicializador.class);

    private final PsicologoRepository psicologoRepository;
    private final String nome;
    private final String crp;
    private final String email;

    public PsicologoPadraoInicializador(
            PsicologoRepository psicologoRepository,
            @Value("${app.psicologo-padrao.nome}") String nome,
            @Value("${app.psicologo-padrao.crp}") String crp,
            @Value("${app.psicologo-padrao.email}") String email) {
        this.psicologoRepository = psicologoRepository;
        this.nome = nome;
        this.crp = crp;
        this.email = email;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (psicologoRepository.count() > 0) {
            return;
        }
        Psicologo psicologo = psicologoRepository.save(new Psicologo(nome, crp, email));
        log.info("Psicólogo padrão criado com id {}", psicologo.getId());
    }
}
