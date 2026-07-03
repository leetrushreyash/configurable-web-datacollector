package com.project.web_scraper.exception;

public class MaxRetriesExceededException extends RuntimeException {
    private final String url;
    private final int attempts;

    public MaxRetriesExceededException(String url, int attempts, Throwable cause) {
        super("Failed to fetch [" + url + "] after " + attempts + " attempts", cause);
        this.url = url;
        this.attempts = attempts;
    }

    public String getUrl() {
        return url;
    }

    public int getAttempts() {
        return attempts;
    }
}
