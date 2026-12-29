package br.edu.pos.academia.matriculas.config;

import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
public class RestClientConfig {

    /** Builder comum, sem balanceamento: é o que o próprio cliente do Eureka recebe. */
    @Bean
    @Primary
    public RestClient.Builder restClientBuilder() {
        return RestClient.builder();
    }

    /** Builder que troca o nome lógico "planos-service" por uma instância registrada no Eureka. */
    @Bean
    @LoadBalanced
    @Qualifier("balanceado")
    public RestClient.Builder restClientBuilderBalanceado() {
        HttpClient http = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(1))
                .build();
        JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(http);
        // Limite de tempo da chamada: um planos-service lento conta como falha
        fabrica.setReadTimeout(Duration.ofSeconds(3));

        return RestClient.builder()
                .requestFactory(fabrica)
                .requestInterceptor((req, corpo, execucao) -> {
                    String id = MDC.get(RequisicaoFilter.CHAVE_MDC);
                    if (id != null) {
                        req.getHeaders().set(RequisicaoFilter.HEADER, id);
                    }
                    return execucao.execute(req, corpo);
                });
    }
}
