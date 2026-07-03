package com.project.web_scraper.impl;

import java.io.IOException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import com.project.web_scraper.core.HttpFetcher;
import com.project.web_scraper.exception.MaxRetriesExceededException;
import com.project.web_scraper.model.FetchResult;

@Service("retryHandler")
public class RetryHandler implements HttpFetcher {

    private final HttpFetcher delegate; // final, testable
    private final int maxRetries; // final
    private final long initialDelayMs; // final

    public RetryHandler(
            @Qualifier("javaHttpFetcher") HttpFetcher delegate,
            @Value("${retry.maxRetries}") int maxRetries,
            @Value("${retry.initialDelayMs}") long initialDelayMs) {
        this.delegate = delegate;
        this.maxRetries = maxRetries;
        this.initialDelayMs = initialDelayMs;
    }

    @Override
    public FetchResult fetch(String url, int timeoutSecond) throws Exception {
        int attempt = 0;
        Exception lastException = null;
        while (true) {
            try {
                FetchResult result = delegate.fetch(url, timeoutSecond);
                if (isTransient(result.statusCode())) {
                    if (attempt >= maxRetries) {
                        throw new MaxRetriesExceededException(url, attempt, lastException);
                    }
                    Thread.sleep(calculateDelay(attempt));
                    attempt++;
                } else
                    return result;
            } catch (IOException e) {
                lastException = e;
                if (attempt >= maxRetries)
                    throw new MaxRetriesExceededException(url, attempt, lastException);
                Thread.sleep(calculateDelay(attempt));
                attempt++;
            }
        }
    }

    private boolean isTransient(int statusCode) {
        return (statusCode == 429 || (statusCode >= 500 && statusCode < 600));
    }

    private long calculateDelay(int attempt) {
        return (initialDelayMs) * (1L << attempt);
    }

}
