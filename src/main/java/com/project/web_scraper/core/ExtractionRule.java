package com.project.web_scraper.core;

import java.util.List;

import com.project.web_scraper.model.ExtractedField;
import com.project.web_scraper.model.ParsedDocument;

public interface ExtractionRule {
    List<List<ExtractedField>> extract(ParsedDocument parsedDocument) throws Exception;
}
