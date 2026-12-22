package com.planejamentomensal.inflation.infra;

import com.planejamentomensal.inflation.application.RefreshInflationUseCase;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

/**
 * Updates the IPCA in the background when the app opens, without delaying the window (RN-32).
 *
 * <p>The fetch is stopped and awaited when the app closes, before the WAL checkpoint and the connection pool, so it
 * never writes to a database that is being closed (POR-11).</p>
 *
 * @since 1.0
 */
@Component
public class InflationStartupRefresh implements SmartLifecycle {

    /** How long closing the app waits for an interrupted fetch to end. */
    static final Duration STOP_WAIT = Duration.ofSeconds(5);

    private static final Logger LOG = LoggerFactory.getLogger(InflationStartupRefresh.class);

    private final RefreshInflationUseCase refresh;
    private final boolean enabled;
    private volatile Thread worker;

    /**
     * Creates the background refresh.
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
     * Starts the fetch on a virtual thread once every other component has started.
     */
    @Override
    public void start() {
        if (enabled) {
            worker = Thread.ofVirtual().name("inflation-refresh").start(this::refreshQuietly);
        }
    }

    /**
     * Interrupts a fetch still in progress and waits for it, so the database closes with nothing writing to it.
     */
    @Override
    public void stop() {
        Thread running = worker;
        worker = null;
        if (running == null) {
            return;
        }
        running.interrupt();
        try {
            if (!running.join(STOP_WAIT)) {
                LOG.warn("IPCA refresh still running after {}s while closing", STOP_WAIT.toSeconds());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public boolean isRunning() {
        return worker != null;
    }

    private void refreshQuietly() {
        try {
            refresh.refresh();
        } catch (RuntimeException e) {
            LOG.warn("IPCA refresh stopped: {}", e.getMessage());
        }
    }
}
