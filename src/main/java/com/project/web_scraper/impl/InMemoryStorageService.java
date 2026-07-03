package com.project.web_scraper.impl;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

import com.project.web_scraper.core.StorageService;
import com.project.web_scraper.model.ExtractedResult;

@Service
public class InMemoryStorageService implements StorageService {
    // concurrent map because orchestrator will call multiple jobs on different
    // website to be scarped
    // since the class is service spring will use this single object everytime so we
    // are practicing concurrencny
    // thats why we need a thread safe datastructure
    private final Map<String, ExtractedResult> store = new ConcurrentHashMap<>();

    public boolean exists(String key) {
        return store.containsKey(key);
    }

    public void save(ExtractedResult extractedResult) {
        store.put(extractedResult.url(), extractedResult);
    }

}
