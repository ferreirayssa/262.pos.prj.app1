package br.edu.pos.academia.planos.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * Coloca o id de correlação no log e na resposta, e informa qual instância atendeu
 * (header X-Instance-Port), o que permite enxergar o round-robin.
 */
@Component
public class RequisicaoFilter extends OncePerRequestFilter {

    public static final String HEADER = "X-Correlation-Id";
    public static final String CHAVE_MDC = "correlationId";
    private static final Logger log = LoggerFactory.getLogger(RequisicaoFilter.class);

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String recebido = req.getHeader(HEADER);
        String id = recebido != null && recebido.matches("[A-Za-z0-9-]{1,64}")
                ? recebido
                : UUID.randomUUID().toString();
        MDC.put(CHAVE_MDC, id);
        res.setHeader(HEADER, id);
        res.setHeader("X-Instance-Port", String.valueOf(req.getLocalPort()));
        try {
            chain.doFilter(req, res);
        } finally {
            if (!req.getRequestURI().startsWith("/actuator")) {
                log.info("{} {} -> {}", req.getMethod(), req.getRequestURI(), res.getStatus());
            }
            MDC.remove(CHAVE_MDC);
        }
    }
}
