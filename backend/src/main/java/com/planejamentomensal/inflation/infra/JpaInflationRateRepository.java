package com.planejamentomensal.inflation.infra;

import com.planejamentomensal.inflation.application.InflationRateRepository;
import com.planejamentomensal.inflation.domain.InflationRate;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * JPA implementation of {@link InflationRateRepository}.
 *
 * @since 1.0
 */
public interface JpaInflationRateRepository extends JpaRepository<InflationRate, String>, InflationRateRepository {
}
