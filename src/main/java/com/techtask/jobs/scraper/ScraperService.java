package com.techtask.jobs.scraper;

import com.techtask.jobs.job.JobService;
import com.techtask.jobs.scrapelog.ScrapeLog;
import com.techtask.jobs.scrapelog.ScrapeLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class ScraperService {

    private final JobListParser jobListParser;
    private final JobService jobService;
    private final ScrapeLogService scrapeLogService;

    public void run() {
        log.info("Starting scrape run");
        ScrapeLog scrapeLog = scrapeLogService.start();

        int[] found = {0};
        int[] added = {0};
        int[] updated = {0};
        int deactivated = 0;
        String status = "SUCCESS";
        String errorMessage = null;

        Set<String> activeIds = new HashSet<>();

        try {
            jobListParser.fetchJobsInBatches(batch -> {
                JobService.ScrapeStats stats = jobService.upsertJobs(batch);
                found[0] += batch.size();
                added[0] += stats.added();
                updated[0] += stats.updated();
                batch.forEach(j -> activeIds.add(j.externalId()));
                log.info("Batch: {} jobs — {} added, {} updated (total fetched: {})",
                        batch.size(), stats.added(), stats.updated(), found[0]);
            });

            deactivated = jobService.deactivateMissing(activeIds);
            log.info("Deactivated {} stale jobs", deactivated);

        } catch (Exception e) {
            log.error("Scrape run failed", e);
            status = "FAILED";
            errorMessage = e.getMessage();
        }

        scrapeLogService.finish(scrapeLog, found[0], added[0], updated[0], deactivated, status, errorMessage);
        log.info("Scrape complete — status={} found={} added={} updated={} deactivated={}",
                status, found[0], added[0], updated[0], deactivated);
    }
}
