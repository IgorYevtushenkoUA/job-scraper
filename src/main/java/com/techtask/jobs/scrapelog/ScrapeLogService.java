package com.techtask.jobs.scrapelog;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
@Slf4j
public class ScrapeLogService {

    private final ScrapeLogRepository repository;

    @Transactional
    public ScrapeLog start() {
        ScrapeLog log = ScrapeLog.builder()
                .startedAt(Instant.now())
                .status("RUNNING")
                .jobsFound(0)
                .jobsAdded(0)
                .jobsUpdated(0)
                .jobsDeactivated(0)
                .build();
        return repository.save(log);
    }

    @Transactional
    public void finish(ScrapeLog scrapeLog, int found, int added, int updated, int deactivated,
                       String status, String errorMessage) {
        scrapeLog.setFinishedAt(Instant.now());
        scrapeLog.setJobsFound(found);
        scrapeLog.setJobsAdded(added);
        scrapeLog.setJobsUpdated(updated);
        scrapeLog.setJobsDeactivated(deactivated);
        scrapeLog.setStatus(status);
        scrapeLog.setErrorMessage(errorMessage);
        repository.save(scrapeLog);
        log.info("Scrape log saved: status={}, found={}, added={}, updated={}, deactivated={}",
                status, found, added, updated, deactivated);
    }
}
