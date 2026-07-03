package com.project.web_scraper.model;

import java.time.LocalDateTime;
import java.util.Map;

public record ExtractedResult(String url, String scraperName, Map<String, String> fields,
                String contentHash, LocalDateTime extractionDate) {
}
