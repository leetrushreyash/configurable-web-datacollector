package com.project.web_scraper.impl;

import org.springframework.stereotype.Service;

import com.project.web_scraper.core.StorageService;
import com.project.web_scraper.entity.ExtractedResultEntity;
import com.project.web_scraper.model.ExtractedResult;
import com.project.web_scraper.repository.ExtractedResultRepository;

@Service
public class JpaStorageService implements StorageService {

    private final ExtractedResultRepository extractedResultRepository;

    public JpaStorageService(ExtractedResultRepository extractedResultRepository) {
        this.extractedResultRepository = extractedResultRepository;
    }

    @Override
    public boolean exists(String key) {
        return extractedResultRepository.existsByContentHash(key);
    }

    @Override
    public void save(ExtractedResult result) {
        ExtractedResultEntity entity = new ExtractedResultEntity();
        entity.setUrl(result.url());
        entity.setName(result.scraperName()); // mapping scraperName to the entity's 'name' field
        entity.setFields(result.fields());
        entity.setExtractionDate(result.extractionDate());
        entity.setContentHash(result.contentHash());
        extractedResultRepository.save(entity);

    }

}
