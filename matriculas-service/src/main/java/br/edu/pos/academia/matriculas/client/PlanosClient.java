package br.edu.pos.academia.matriculas.client;

import br.edu.pos.academia.matriculas.dto.PlanoDTO;
import br.edu.pos.academia.matriculas.exception.ConflitoException;
import br.edu.pos.academia.matriculas.exception.RecursoNaoEncontradoException;
import br.edu.pos.academia.matriculas.exception.RegraNegocioException;
import br.edu.pos.academia.matriculas.exception.ServicoIndisponivelException;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Única porta de saída para o planos-service.
 *
 * Ordem dos aspectos: Retry( CircuitBreaker( Bulkhead( chamada ) ) ). O fallback fica no
 * Retry, o mais externo. Se ficasse no CircuitBreaker, a falha viraria uma resposta
 * "normal" antes de chegar ao Retry e nenhuma nova tentativa seria feita.
 *
 * Todas as chamadas são idempotentes, portanto podem ser repetidas sem efeito colateral.
 */
@Component
public class PlanosClient {

    private static final String PLANOS = "planosService";
    private static final Logger log = LoggerFactory.getLogger(PlanosClient.class);

    private final RestClient rest;
    /** Última versão conhecida de cada plano, usada só para consulta em modo degradado. */
    private final Map<Long, PlanoDTO> ultimosPlanos = new ConcurrentHashMap<>();

    public PlanosClient(@Qualifier("balanceado") RestClient.Builder builder) {
        this.rest = builder.baseUrl("http://planos-service").build();
    }

    // ------------------------------------------------------------ consultar plano

    @Retry(name = PLANOS, fallbackMethod = "planoFallback")
    @CircuitBreaker(name = PLANOS)
    @Bulkhead(name = PLANOS)
    public PlanoDTO buscarPlano(Long id) {
        log.info("Consultando o plano {} no planos-service", id);
        PlanoDTO plano = rest.get().uri("/planos/{id}", id).retrieve().body(PlanoDTO.class);
        ultimosPlanos.put(id, plano);
        return plano;
    }

    /** O planos-service respondeu, mas recusou (4xx): não é falha de infraestrutura. */
    PlanoDTO planoFallback(Long id, HttpClientErrorException ex) {
        if (ex.getStatusCode() == HttpStatus.NOT_FOUND) {
            ultimosPlanos.remove(id);
            throw new RecursoNaoEncontradoException("Plano", id);
        }
        throw ex;
    }

    PlanoDTO planoFallback(Long id, Throwable causa) {
        PlanoDTO conhecido = ultimosPlanos.get(id);
        log.warn("FALLBACK buscarPlano({}): {} | cache local: {}", id, causa.toString(),
                conhecido != null ? "sim" : "não");
        if (conhecido == null) {
            throw new ServicoIndisponivelException(
                    "O catálogo de planos está fora do ar e este plano ainda não havia sido consultado.");
        }
        return conhecido.comoCache();
    }

    // ------------------------------------------------------------ reservar vaga

    @Retry(name = PLANOS, fallbackMethod = "reservaFallback")
    @CircuitBreaker(name = PLANOS)
    @Bulkhead(name = PLANOS)
    public void reservarVaga(Long modalidadeId, String codigo) {
        log.info("Reservando vaga na modalidade {} (reserva {})", modalidadeId, codigo);
        rest.put().uri("/interno/modalidades/{id}/reservas/{codigo}", modalidadeId, codigo)
                .retrieve().toBodilessEntity();
    }

    void reservaFallback(Long modalidadeId, String codigo, HttpClientErrorException ex) {
        String motivo = motivo(ex);
        if (ex.getStatusCode() == HttpStatus.CONFLICT) {
            throw new ConflitoException(motivo);
        }
        throw new RegraNegocioException(motivo);
    }

    void reservaFallback(Long modalidadeId, String codigo, Throwable causa) {
        log.warn("FALLBACK reservarVaga({}, {}): {}", modalidadeId, codigo, causa.toString());
        throw new ServicoIndisponivelException(
                "Não foi possível confirmar a vaga agora. A matrícula não foi feita; tente novamente em instantes.");
    }

    // ------------------------------------------------------------ liberar vaga

    /** @return true se a vaga foi liberada; false se é preciso tentar mais tarde. */
    @Retry(name = PLANOS, fallbackMethod = "liberacaoFallback")
    @CircuitBreaker(name = PLANOS)
    @Bulkhead(name = PLANOS)
    public boolean liberarVaga(String codigo) {
        rest.delete().uri("/interno/reservas/{codigo}", codigo).retrieve().toBodilessEntity();
        return true;
    }

    boolean liberacaoFallback(String codigo, Throwable causa) {
        log.warn("FALLBACK liberarVaga({}): {} | fica pendente", codigo, causa.toString());
        return false;
    }

    private static String motivo(HttpClientErrorException ex) {
        try {
            ProblemDetail p = ex.getResponseBodyAs(ProblemDetail.class);
            if (p != null && p.getDetail() != null) {
                return p.getDetail();
            }
        } catch (RuntimeException ignorada) {
            // corpo fora do formato esperado: usa a mensagem genérica
        }
        return "O planos-service recusou a reserva da vaga.";
    }
}
