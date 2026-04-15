package com.techtask.jobs.scraper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.function.Consumer;

@Component
@RefreshScope
@RequiredArgsConstructor
@Slf4j
public class JobListParser {

    private final GetroApiJobListParser apiParser;
    private final PlaywrightJobListParser playwrightParser;

    @Value("${scraper.source:api}")
    private String source;

    public void fetchJobsInBatches(Consumer<List<ScrapedJobDto>> batchHandler) {
        switch (source.toLowerCase()) {
            case "playwright" -> {
                log.info("Fetcher: Playwright (scraper.source=playwright)");
                batchHandler.accept(playwrightParser.fetchJobs());
            }
            case "auto" -> {
                log.info("Fetcher: auto — trying API, will fall back to Playwright on failure");
                fetchInBatchesWithFallback(batchHandler);
            }
            default -> {
                if (!"api".equalsIgnoreCase(source)) {
                    log.warn("Unknown scraper.source='{}', defaulting to 'api'", source);
                }
                log.info("Fetcher: getro.com API (scraper.source=api)");
                apiParser.fetchJobsInBatches(batchHandler);
            }
        }
    }

    private void fetchInBatchesWithFallback(Consumer<List<ScrapedJobDto>> batchHandler) {
        try {
            int fetched = apiParser.fetchJobsInBatches(batchHandler);
            if (fetched == 0) {
                log.warn("getro.com API returned 0 jobs — falling back to Playwright");
                batchHandler.accept(playwrightParser.fetchJobs());
            }
        } catch (Exception e) {
            log.warn("getro.com API failed: {} — falling back to Playwright", e.getMessage());
            batchHandler.accept(playwrightParser.fetchJobs());
        }
    }
}
