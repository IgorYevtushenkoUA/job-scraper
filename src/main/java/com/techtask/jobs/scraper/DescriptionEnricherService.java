package com.techtask.jobs.scraper;

import com.techtask.jobs.job.Job;
import com.techtask.jobs.job.JobRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;

@Service
@RefreshScope
@RequiredArgsConstructor
@Slf4j
public class DescriptionEnricherService {

    private final JobDetailParser jobDetailParser;
    private final JobRepository jobRepository;

    @Value("${scraper.description-batch-size:200}")
    private int batchSize;

    @Value("${scraper.description-concurrency:20}")
    private int concurrency;

    public void run() {
        long pending = jobRepository.countByDescriptionIsNullAndIsActiveTrue();
        if (pending == 0) {
            log.info("Description enricher: nothing to enrich");
            return;
        }
        log.info("Description enricher: {} jobs with missing description, processing batch of {}",
                pending, batchSize);

        List<Job> batch = jobRepository
                .findByDescriptionIsNullAndIsActiveTrueAndJobUrlIsNotNull(PageRequest.of(0, batchSize));

        int enriched = processBatch(batch);
        log.info("Description enricher: {}/{} descriptions fetched successfully", enriched, batch.size());
    }

    private int processBatch(List<Job> jobs) {
        Semaphore semaphore = new Semaphore(concurrency);
        record IndexedFuture(int index, Future<String> future) {
        }

        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<IndexedFuture> futures = new java.util.ArrayList<>();

            for (int i = 0; i < jobs.size(); i++) {
                final String url = jobs.get(i).getJobUrl();
                futures.add(new IndexedFuture(i, executor.submit(() -> {
                    semaphore.acquire();
                    try {
                        return jobDetailParser.fetchDescription(url).orElse(null);
                    } finally {
                        semaphore.release();
                    }
                })));
            }

            int successCount = 0;
            for (IndexedFuture f : futures) {
                try {
                    String description = f.future().get();
                    if (description != null) {
                        saveDescription(jobs.get(f.index()), description);
                        successCount++;
                    }
                } catch (ExecutionException e) {
                    log.debug("Could not fetch description for job {}: {}",
                            jobs.get(f.index()).getExternalId(), e.getCause().getMessage());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    log.warn("Description enrichment interrupted");
                    break;
                }
            }
            return successCount;
        }
    }

    @Transactional
    protected void saveDescription(Job job, String description) {
        job.setDescription(description);
        jobRepository.save(job);
    }
}
