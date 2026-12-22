package com.planejamentomensal.inflation.api;

import static com.planejamentomensal.shared.api.ApiTestSupport.authorized;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.planejamentomensal.inflation.application.InflationRateSource;
import com.planejamentomensal.inflation.application.MonthlyRate;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class InflationControllerIT {

    @Autowired
    private MockMvc mockMvc;

    @TestBean
    private InflationRateSource inflationRateSource;

    static InflationRateSource inflationRateSource() {
        return (from, to) -> List.of(new MonthlyRate(YearMonth.of(2026, 10), new BigDecimal("0.14")),
                new MonthlyRate(YearMonth.of(2026, 11), new BigDecimal("0.36")));
    }

    @Test
    @DisplayName("RN-32: the IPCA status starts empty and a refresh stores the published months")
    void refresh() throws Exception {
        mockMvc.perform(authorized(get("/api/inflation")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.latestMonth").doesNotExist())
                .andExpect(jsonPath("$.lastFetchFailed").value(false));
        mockMvc.perform(authorized(post("/api/inflation/refresh")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.latestMonth").value("2026-11"))
                .andExpect(jsonPath("$.fetchedAt").exists());
        mockMvc.perform(authorized(get("/api/inflation")))
                .andExpect(jsonPath("$.latestMonth").value("2026-11"));
    }
}
