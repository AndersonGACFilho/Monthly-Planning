package com.planejamentomensal.inflation.infra;

import com.planejamentomensal.inflation.application.InflationRateSource;
import com.planejamentomensal.inflation.application.InflationSourceUnavailableException;
import com.planejamentomensal.inflation.application.MonthlyRate;
import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Reads the monthly IPCA change from IBGE's SIDRA API: table 1737, variable 63, Brazil (RN-32).
 *
 * <p>The answer is a JSON array whose first row names the columns; each other row has the month in {@code D3C}
 * ({@code yyyyMM}) and the change in percent in {@code V}. Months not yet published are absent.</p>
 *
 * @since 1.0
 */
public class SidraIpcaClient implements InflationRateSource {

    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("yyyyMM");
    private static final String PATH = "/t/1737/n1/all/v/63/p/{from}-{to}?formato=json";

    private final RestClient client;
    private final JsonMapper mapper = JsonMapper.builder().build();

    /**
     * Creates the client.
     *
     * @param client HTTP client whose base URL is the SIDRA {@code values} endpoint
     */
    public SidraIpcaClient(RestClient client) {
        this.client = client;
    }

    @Override
    public List<MonthlyRate> fetch(YearMonth from, YearMonth to) {
        try {
            String body = client.get().uri(PATH, from.format(MONTH), to.format(MONTH)).retrieve().body(String.class);
            return parse(body == null ? "[]" : body);
        } catch (RestClientException | JacksonException | DateTimeException e) {
            throw new InflationSourceUnavailableException("IBGE SIDRA: " + e.getMessage(), e);
        }
    }

    private List<MonthlyRate> parse(String body) {
        List<MonthlyRate> rates = new ArrayList<>();
        for (JsonNode row : mapper.readTree(body).values()) {
            String month = row.path("D3C").asString();
            String value = row.path("V").asString();
            if (month.matches("\\d{6}") && value.matches("-?\\d+(\\.\\d+)?")) {
                rates.add(new MonthlyRate(YearMonth.parse(month, MONTH), new BigDecimal(value)));
            }
        }
        return rates;
    }
}
