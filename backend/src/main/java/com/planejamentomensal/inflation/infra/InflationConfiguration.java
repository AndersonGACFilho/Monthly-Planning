package com.planejamentomensal.inflation.infra;

import com.planejamentomensal.inflation.application.InflationRateSource;
import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Wires the IPCA source with short timeouts, so a slow network never holds the app (RNF-06).
 *
 * @since 1.0
 */
@Configuration
public class InflationConfiguration {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    /**
     * Creates the configuration.
     */
    public InflationConfiguration() {
        // beans only
    }

    /**
     * Creates the IBGE SIDRA client.
     *
     * @param baseUrl SIDRA {@code values} endpoint
     * @return the IPCA source
     */
    @Bean
    public InflationRateSource inflationRateSource(
            @Value("${app.inflation.sidra-url:https://apisidra.ibge.gov.br/values}") String baseUrl) {
        JdkClientHttpRequestFactory requests = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(TIMEOUT).followRedirects(HttpClient.Redirect.NORMAL).build());
        requests.setReadTimeout(TIMEOUT);
        return new SidraIpcaClient(RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requests)
                .defaultHeader("Accept", MediaType.APPLICATION_JSON_VALUE)
                .build());
    }
}
