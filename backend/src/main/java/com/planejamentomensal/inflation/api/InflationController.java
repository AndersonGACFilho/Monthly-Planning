package com.planejamentomensal.inflation.api;

import com.planejamentomensal.inflation.application.RefreshInflationUseCase;
import com.planejamentomensal.shared.api.RootLinkContributor;
import org.springframework.context.annotation.Bean;
import org.springframework.hateoas.Link;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * IPCA used to correct the budget estimates (RN-32).
 *
 * @since 1.0
 */
@RestController
@RequestMapping("/api/inflation")
public class InflationController {

    private final RefreshInflationUseCase refresh;

    /**
     * Creates the controller.
     *
     * @param refresh use case that fetches and reports the rates
     */
    public InflationController(RefreshInflationUseCase refresh) {
        this.refresh = refresh;
    }

    /**
     * Tells the last month with a stored IPCA rate and when it was fetched.
     *
     * @return the status
     */
    @GetMapping
    public InflationModel inflation() {
        return InflationModel.of(refresh.status());
    }

    /**
     * Fetches the IPCA published since the last stored month; without internet, the stored rates stay and
     * {@code lastFetchFailed} is {@code true}.
     *
     * @return the status after the attempt
     */
    @PostMapping("/refresh")
    public InflationModel refreshInflation() {
        return InflationModel.of(refresh.refresh());
    }

    /**
     * Adds {@code inflation} to the API entry point.
     *
     * @return the root link contributor
     */
    @Bean
    static RootLinkContributor inflationRootLink() {
        return () -> Link.of("/api/inflation", "inflation");
    }
}
