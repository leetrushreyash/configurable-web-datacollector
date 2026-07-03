package com.project.web_scraper.config;

import java.util.List;

public record ScraperConfig(String name, String url, String schedule,
                int timeoutSeconds, long crawlDelayMs, String baseSelector, List<FieldDefinition> fields) {

}
