package com.planejamentomensal.inflation.application;

/**
 * The IPCA source could not be reached or gave an answer that could not be read (RN-32).
 *
 * @since 1.0
 */
public class InflationSourceUnavailableException extends RuntimeException {

    /**
     * Creates the exception.
     *
     * @param message what went wrong
     * @param cause   underlying failure
     */
    public InflationSourceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
