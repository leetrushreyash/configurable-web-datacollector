package com.project.web_scraper.model;

import java.util.Map;

public record FetchResult(int statusCode, String body, Map<String, String> headers, String url, long responseTimeMs) {
}
