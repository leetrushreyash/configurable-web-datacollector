package com.project.web_scraper.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.project.web_scraper.entity.ExtractedResultEntity;
import com.project.web_scraper.repository.ExtractedResultRepository;

@RestController
@RequestMapping("/api/results")
public class ResultController {
    private final ExtractedResultRepository repository;

    public ResultController(ExtractedResultRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<ExtractedResultEntity> getAllResults() {
        return repository.findAll();

    }

    @GetMapping("/{scraperName}")
    public List<ExtractedResultEntity> getResultsByScraper(@PathVariable String scraperName) {
        return repository.findByName(scraperName).orElseThrow(
                () -> new RuntimeException());
    }
}
