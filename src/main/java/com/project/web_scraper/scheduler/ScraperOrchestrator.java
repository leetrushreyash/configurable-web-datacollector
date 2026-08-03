package com.project.web_scraper.scheduler;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
import org.springframework.stereotype.Component;

import com.project.web_scraper.config.ScraperConfig;
import com.project.web_scraper.config.ScraperProperties;
import com.project.web_scraper.core.DataNormalizer;
import com.project.web_scraper.core.HtmlParser;
import com.project.web_scraper.core.HttpFetcher;
import com.project.web_scraper.core.StorageService;
import com.project.web_scraper.exception.MaxRetriesExceededException;
import com.project.web_scraper.impl.ConfigDrivenExtractionRule;
import com.project.web_scraper.model.ExtractedField;
import com.project.web_scraper.model.ExtractedResult;
import com.project.web_scraper.model.FetchResult;
import com.project.web_scraper.model.ParsedDocument;

@Component
public class ScraperOrchestrator implements SchedulingConfigurer {

    private static final Logger log = LoggerFactory.getLogger(ScraperOrchestrator.class);

    private final ScraperProperties scraperProperties;
    private final HttpFetcher httpFetcher;
    private final HtmlParser htmlParser;
    private final DataNormalizer dataNormalizer;
    private final StorageService storageService;

    public ScraperOrchestrator(ScraperProperties scraperProperties, @Qualifier("retryHandler") HttpFetcher httpFetcher,
            HtmlParser htmlParser,
            DataNormalizer dataNormalizer, @Qualifier("jpaStorageService") StorageService storageService) {
        this.scraperProperties = scraperProperties;
        this.httpFetcher = httpFetcher;
        this.htmlParser = htmlParser;
        this.dataNormalizer = dataNormalizer;
        this.storageService = storageService;
    }

    @Override
    public void configureTasks(ScheduledTaskRegistrar taskRegistrar) {
        for (ScraperConfig config : scraperProperties.jobs()) {
            taskRegistrar.addCronTask(
                    () -> runJob(config),
                    config.schedule());
        }
    }

    private void runJob(ScraperConfig config) {
        log.info("Starting scrape job: {}", config.name());
        try {
            Thread.sleep(config.crawlDelayMs());
            // fetch
            FetchResult fetchResult = httpFetcher.fetch(config.url(), config.timeoutSeconds());
            if (fetchResult.statusCode() != 200) {
                log.warn("Non-200 status [{}] for {}", fetchResult.statusCode(), config.url());
                return;
            }

            // parse
            ParsedDocument document = htmlParser.parse(fetchResult.body());

            // Extract
            int saved = 0, duplicated = 0;
            List<List<ExtractedField>> allRawFields = new ConfigDrivenExtractionRule(config.fields(),
                    config.baseSelector()).extract(document);

            for (List<ExtractedField> rawFields : allRawFields) {
                // Normalize and build map<string , string>
                Map<String, String> normalizedFields = new LinkedHashMap<>();

                for (ExtractedField field : rawFields) {
                    normalizedFields.put(field.field(), dataNormalizer.normalize(field.value()));
                }

                String contentHash = com.project.web_scraper.core.HashUtil.generateSha256(normalizedFields.toString());

                if (storageService.exists(contentHash)) {
                    duplicated++;
                    continue;
                }

                // Build and save result
                ExtractedResult result = new ExtractedResult(
                        config.url(), config.name(), normalizedFields, contentHash, LocalDateTime.now());

                storageService.save(result);
                saved++;
            }

            log.info("Finished {}. Saved: {}, Duplicates: {}", config.name(), saved, duplicated);

        } catch (MaxRetriesExceededException e) {
            log.error("All retries failed for job [{}]: {}", config.name(), e.getMessage());
        }

        catch (Exception e) {
            log.error("Unexpected error in job [{}]", config.name(), e);
        }
    }

}
