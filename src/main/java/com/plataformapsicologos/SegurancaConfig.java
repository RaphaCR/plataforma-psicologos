package com.plataformapsicologos;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SegurancaConfig {

    // Ainda não há login: libera as rotas, mas mantém o CSRF (ligado por padrão).
    // Quando o login entrar, trocar o permitAll e não desligar o CSRF.
    @Bean
    SecurityFilterChain filtros(HttpSecurity http) throws Exception {
        return http
                .authorizeHttpRequests(rotas -> rotas.anyRequest().permitAll())
                .build();
    }

    // Sem usuários: evita que o Spring crie um "user" e mostre a senha no log.
    @Bean
    UserDetailsService semUsuarios() {
        return new InMemoryUserDetailsManager();
    }
}
