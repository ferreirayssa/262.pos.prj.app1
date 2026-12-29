package br.edu.pos.academia.planos.service;

import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/** Identifica qual instância está respondendo, por exemplo "planos-service:8091". */
@Component
public class InstanciaAtual {

    private final Environment environment;

    public InstanciaAtual(Environment environment) {
        this.environment = environment;
    }

    public String nome() {
        return "planos-service:" + environment.getProperty("local.server.port", "?");
    }
}
