package com.project.web_scraper.impl;

import java.util.ArrayList;
import java.util.List;

import com.project.web_scraper.config.FieldDefinition;
import com.project.web_scraper.core.ExtractionRule;
import com.project.web_scraper.model.ExtractedField;
import com.project.web_scraper.model.ParsedDocument;

public class ConfigDrivenExtractionRule implements ExtractionRule {

    private final List<FieldDefinition> fieldDefinitions;
    private final String baseSelector;

    public ConfigDrivenExtractionRule(List<FieldDefinition> fieldDefinitions, String baseSelector) {
        this.fieldDefinitions = fieldDefinitions;
        this.baseSelector = baseSelector;
    }

    @Override
    public List<List<ExtractedField>> extract(ParsedDocument parsedDocument) throws Exception {

        List<List<ExtractedField>> allResults = new ArrayList<>();

        List<ParsedDocument> items = parsedDocument.selectElements(baseSelector);

        for (ParsedDocument item : items) {

            List<ExtractedField> extractedFields = new ArrayList<>();

            for (FieldDefinition fields : fieldDefinitions) {

                List<String> values = item.select(fields.selector());

                String value = values.isEmpty() ? "" : values.get(0);

                extractedFields.add(new ExtractedField(fields.name(), value));
            }
            allResults.add(extractedFields);
        }

        return allResults;
    }

}
