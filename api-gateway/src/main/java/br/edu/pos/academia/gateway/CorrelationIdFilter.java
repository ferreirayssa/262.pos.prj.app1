package br.edu.pos.academia.gateway;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Da a cada requisicao um identificador unico, repassado aos servicos no header
 * X-Correlation-Id. Assim a mesma chamada pode ser seguida nos logs de todos eles.
 */
@Component
public class CorrelationIdFilter implements GlobalFilter, Ordered {

    static final String HEADER = "X-Correlation-Id";
    private static final Logger log = LoggerFactory.getLogger(CorrelationIdFilter.class);

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String recebido = exchange.getRequest().getHeaders().getFirst(HEADER);
        // Um id vindo de fora so e aceito se for simples: evita sujar os logs com texto arbitrario
        String id = recebido != null && recebido.matches("[A-Za-z0-9-]{1,64}")
                ? recebido
                : UUID.randomUUID().toString();

        log.info("[{}] {} {}", id, exchange.getRequest().getMethod(), exchange.getRequest().getPath());
        ServerWebExchange comId = exchange.mutate()
                .request(r -> r.headers(h -> h.set(HEADER, id)))
                .build();
        return chain.filter(comId);
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
