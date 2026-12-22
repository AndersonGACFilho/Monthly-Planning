package com.planejamentomensal.inflation.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.planejamentomensal.inflation.application.InflationSourceUnavailableException;
import com.planejamentomensal.inflation.application.MonthlyRate;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class SidraIpcaClientTest {

    private static final String BASE = "https://sidra.test/values";
    private static final String URL = BASE + "/t/1737/n1/all/v/63/p/202609-202612?formato=json";
    private static final String HEADER = """
            {"NC":"Nível Territorial (Código)","V":"Valor","D3C":"Mês (Código)","D3N":"Mês"}""";

    private final RestClient.Builder builder = RestClient.builder().baseUrl(BASE);
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final SidraIpcaClient client = new SidraIpcaClient(builder.build());

    private List<MonthlyRate> fetch() {
        return client.fetch(YearMonth.of(2026, 9), YearMonth.of(2026, 12));
    }

    @Test
    @DisplayName("RN-32: the monthly IPCA change is read from SIDRA, skipping the column names")
    void readsRates() {
        server.expect(requestTo(URL)).andRespond(withSuccess("[" + HEADER + """
                ,{"V":"0.82","D3C":"202609","D3N":"setembro 2026"}
                ,{"V":"-0.14","D3C":"202610","D3N":"outubro 2026"}
                ,{"V":"...","D3C":"202611","D3N":"novembro 2026"}]""", MediaType.APPLICATION_JSON));
        assertThat(fetch()).containsExactly(
                new MonthlyRate(YearMonth.of(2026, 9), new BigDecimal("0.82")),
                new MonthlyRate(YearMonth.of(2026, 10), new BigDecimal("-0.14")));
        server.verify();
    }

    @Test
    @DisplayName("RN-32: a range not yet published gives no rates")
    void nothingPublished() {
        server.expect(requestTo(URL)).andRespond(withSuccess("[" + HEADER + "]", MediaType.APPLICATION_JSON));
        assertThat(fetch()).isEmpty();
    }

    @Test
    @DisplayName("RN-32, RNF-06: a server error or an unreadable answer makes the source unavailable")
    void failures() {
        server.expect(requestTo(URL)).andRespond(withServerError());
        assertThatThrownBy(this::fetch).isInstanceOf(InflationSourceUnavailableException.class);
        server.reset();
        server.expect(requestTo(URL)).andRespond(withSuccess("<html>down</html>", MediaType.TEXT_HTML));
        assertThatThrownBy(this::fetch).isInstanceOf(InflationSourceUnavailableException.class);
    }
}
