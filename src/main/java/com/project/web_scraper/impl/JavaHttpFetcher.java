package com.project.web_scraper.impl;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import com.project.web_scraper.config.ScraperProperties;
import com.project.web_scraper.core.HttpFetcher;
import com.project.web_scraper.model.FetchResult;

@Service("javaHttpFetcher")
public class JavaHttpFetcher implements HttpFetcher {
    private final HttpClient httpClient;

    private final String userAgent;

    public JavaHttpFetcher(HttpClient httpClient, ScraperProperties scraperProperties) {
        this.httpClient = httpClient;
        this.userAgent = scraperProperties.userAgent();
    }

    @Override
    public FetchResult fetch(String url, int timeoutSecond) throws Exception {

        long startTime = System.currentTimeMillis();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(timeoutSecond))
                .header("User-Agent", userAgent)
                .header("Accept-Encoding", "gzip, deflate")
                .GET()
                .build();

        HttpResponse<java.io.InputStream> response = httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());
        long endTime = System.currentTimeMillis();
        int statusCode = response.statusCode();
        
        // Handle GZIP decompression if the server compressed the response
        String encoding = response.headers().firstValue("Content-Encoding").orElse("");
        java.io.InputStream inputStream = response.body();
        if ("gzip".equalsIgnoreCase(encoding)) {
            inputStream = new java.util.zip.GZIPInputStream(inputStream);
        }
        
        String body = new String(inputStream.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        @SuppressWarnings("null")
        Map<String, String> headers = response.headers().map()
                .entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey,
                        e -> String.join(", ", e.getValue())));

        return new FetchResult(statusCode, body, headers, url, endTime - startTime);
    }

}
