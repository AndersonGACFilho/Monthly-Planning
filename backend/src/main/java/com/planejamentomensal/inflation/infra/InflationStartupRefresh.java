package com.planejamentomensal.inflation.infra;

import com.planejamentomensal.inflation.application.RefreshInflationUseCase;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Updates the IPCA in the background when the app opens, without delaying the window (RN-32).
 *
 * @since 1.0
 */
@Component
public class InflationStartupRefresh {

    private final RefreshInflationUseCase refresh;
    private final boolean enabled;

    /**
     * Creates the listener.
     *
     * @param refresh use case that fetches the rates
     * @param enabled {@code false} turns the start-up fetch off, as the automated tests do
     */
    public InflationStartupRefresh(RefreshInflationUseCase refresh,
            @Value("${app.inflation.refresh-on-start:true}") boolean enabled) {
        this.refresh = refresh;
        this.enabled = enabled;
    }

    /**
     * Starts the fetch on a virtual thread once the app is ready.
     */
    @EventListener(ApplicationReadyEvent.class)
    public void refreshInBackground() {
        if (enabled) {
            Thread.ofVirtual().name("inflation-refresh").start(refresh::refresh);
        }
    }
}
