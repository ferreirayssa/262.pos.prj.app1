package br.edu.pos.academia.matriculas.client;

import br.edu.pos.academia.matriculas.dto.PlanoDTO;
import br.edu.pos.academia.matriculas.exception.ConflitoException;
import br.edu.pos.academia.matriculas.exception.RecursoNaoEncontradoException;
import br.edu.pos.academia.matriculas.exception.ServicoIndisponivelException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.springboot.bulkhead.autoconfigure.BulkheadAutoConfiguration;
import io.github.resilience4j.springboot.circuitbreaker.autoconfigure.CircuitBreakerAutoConfiguration;
import io.github.resilience4j.springboot.retry.autoconfigure.RetryAutoConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.aop.AopAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.ExpectedCount.times;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/** Usa a configuração real do Resilience4j (application.properties) contra um planos-service simulado. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE,
        classes = PlanosClientTest.Config.class,
        properties = "resilience4j.retry.instances.planosService.wait-duration=10ms")
class PlanosClientTest {

    private static final String JSON = """
            {"id":%d,"nome":"Black","valorMensal":189.90,"duracaoMeses":12,"limiteCheckinsSemana":14,
             "ativo":true,"modalidades":[],"instanciaOrigem":"planos-service:8081"}""";

    @Configuration
    @Import(PlanosClient.class)
    @ImportAutoConfiguration({AopAutoConfiguration.class, CircuitBreakerAutoConfiguration.class,
            RetryAutoConfiguration.class, BulkheadAutoConfiguration.class})
    static class Config {
        private final RestClient.Builder builder = RestClient.builder();
        private final MockRestServiceServer servidor = MockRestServiceServer.bindTo(builder).build();

        @Bean
        @Qualifier("balanceado")
        RestClient.Builder balanceado() {
            return builder;
        }

        @Bean
        MockRestServiceServer servidor() {
            return servidor;
        }
    }

    @Autowired PlanosClient client;
    @Autowired MockRestServiceServer servidor;
    @Autowired CircuitBreakerRegistry circuitos;

    @BeforeEach
    void limpar() {
        servidor.reset();
        circuito().reset();
    }

    private CircuitBreaker circuito() {
        return circuitos.circuitBreaker("planosService");
    }

    @Test
    void retrySuperaUmaFalhaPassageira() {
        servidor.expect(once(), requestTo("http://planos-service/planos/1")).andRespond(withServerError());
        servidor.expect(once(), requestTo("http://planos-service/planos/1"))
                .andRespond(withSuccess(JSON.formatted(1), MediaType.APPLICATION_JSON));

        assertThat(client.buscarPlano(1L).instanciaOrigem()).isEqualTo("planos-service:8081");
        servidor.verify();
    }

    @Test
    void usaOCacheDepoisDeEsgotarAsTentativas() {
        servidor.expect(once(), requestTo("http://planos-service/planos/2"))
                .andRespond(withSuccess(JSON.formatted(2), MediaType.APPLICATION_JSON));
        servidor.expect(times(3), requestTo("http://planos-service/planos/2")).andRespond(withServerError());

        client.buscarPlano(2L);
        PlanoDTO degradado = client.buscarPlano(2L);

        assertThat(degradado.veioDoCache()).isTrue();
        assertThat(degradado.nome()).isEqualTo("Black");
        servidor.verify();
    }

    @Test
    void circuitoAbreEParaDeChamar() {
        // 5 falhas bastam (minimum-number-of-calls): da 6a em diante a chamada nem chega à rede
        servidor.expect(times(5), requestTo("http://planos-service/planos/3")).andRespond(withServerError());

        for (int i = 0; i < 4; i++) {
            assertThatThrownBy(() -> client.buscarPlano(3L)).isInstanceOf(ServicoIndisponivelException.class);
        }
        assertThat(circuito().getState()).isEqualTo(CircuitBreaker.State.OPEN);
        servidor.verify();
    }

    @Test
    void erro4xxNaoERepetidoNemContaComoFalha() {
        servidor.expect(once(), requestTo("http://planos-service/planos/404"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));
        servidor.expect(once(), requestTo("http://planos-service/interno/modalidades/2/reservas/r1"))
                .andRespond(withStatus(HttpStatus.CONFLICT).contentType(MediaType.APPLICATION_PROBLEM_JSON)
                        .body("{\"status\":409,\"detail\":\"Sem vagas\"}"));

        assertThatThrownBy(() -> client.buscarPlano(404L)).isInstanceOf(RecursoNaoEncontradoException.class);
        assertThatThrownBy(() -> client.reservarVaga(2L, "r1"))
                .isInstanceOf(ConflitoException.class).hasMessage("Sem vagas");
        assertThat(circuito().getMetrics().getNumberOfFailedCalls()).isZero();
        servidor.verify();
    }
}
