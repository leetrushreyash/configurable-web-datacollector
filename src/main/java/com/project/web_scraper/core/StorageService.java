package com.project.web_scraper.core;

import com.project.web_scraper.model.ExtractedResult;

public interface StorageService {
    boolean exists(String key);

    void save(ExtractedResult extractedResult);
}
