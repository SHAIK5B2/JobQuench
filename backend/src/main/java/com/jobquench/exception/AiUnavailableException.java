package com.jobquench.exception;

/** The AI provider is not configured, rejected the request, or could not be reached. Mapped to HTTP 503. */
public class AiUnavailableException extends RuntimeException {
    public AiUnavailableException(String message) { super(message); }
}
