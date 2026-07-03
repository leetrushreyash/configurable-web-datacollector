package com.project.web_scraper.config;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "scraper")
public record ScraperProperties(String userAgent,
        List<ScraperConfig> jobs) {
}
