package com.project.web_scraper.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.project.web_scraper.entity.ExtractedResultEntity;

public interface ExtractedResultRepository extends JpaRepository<ExtractedResultEntity, Long> {

    public boolean existsByContentHash(String contentHash);

    public Optional<List<ExtractedResultEntity>> findByName(String name);
}
