package com.techtask.jobs.scheduler;

import com.techtask.jobs.scraper.ScraperService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicBoolean;

@Component
@RequiredArgsConstructor
@Slf4j
public class ScraperScheduler {

    private final ScraperService scraperService;
    private final AtomicBoolean isRunning = new AtomicBoolean(false);

    @Scheduled(cron = "${scraper.schedule:0 0 * * * *}")
    public void runScraper() {
        if (!isRunning.compareAndSet(false, true)) {
            log.warn("Scrape run skipped — previous run is still in progress");
            return;
        }
        try {
            log.info("Scheduled scrape run triggered");
            scraperService.run();
        } finally {
            isRunning.set(false);
        }
    }
}
