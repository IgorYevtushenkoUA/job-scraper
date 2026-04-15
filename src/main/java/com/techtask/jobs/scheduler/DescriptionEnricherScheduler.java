package com.techtask.jobs.scheduler;

import com.techtask.jobs.scraper.DescriptionEnricherService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicBoolean;

@Component
@RequiredArgsConstructor
@Slf4j
public class DescriptionEnricherScheduler {

    private final DescriptionEnricherService enricherService;
    private final AtomicBoolean isRunning = new AtomicBoolean(false);

    @Scheduled(cron = "${scraper.description-schedule:0 0/30 * * * *}")
    public void run() {
        if (!isRunning.compareAndSet(false, true)) {
            log.warn("Description enrichment skipped — previous run still in progress");
            return;
        }
        try {
            log.info("Description enrichment triggered");
            enricherService.run();
        } finally {
            isRunning.set(false);
        }
    }
}
