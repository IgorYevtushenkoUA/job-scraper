package com.techtask.jobs.job;

import com.techtask.jobs.exception.JobNotFoundException;
import com.techtask.jobs.scraper.ScrapedJobDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Set;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class JobService {

    private final JobRepository jobRepository;
    private final JobMapper jobMapper;

    @Cacheable(value = "jobs", key = "#filter.toString() + '-' + #pageable.toString()")
    public PagedResponse<JobDto> findJobs(JobFilter filter, Pageable pageable) {
        Specification<Job> spec = JobSpecification.build(filter);
        Page<Job> page = jobRepository.findAll(spec, pageable);
        Page<JobDto> dtoPage = page.map(jobMapper::toDto);
        return PagedResponse.from(dtoPage);
    }

    public JobDto findById(Long id) {
        Job job = jobRepository.findById(id)
                .orElseThrow(() -> new JobNotFoundException(id));
        return jobMapper.toDto(job);
    }

    @Transactional
    @CacheEvict(value = "jobs", allEntries = true)
    public ScrapeStats upsertJobs(List<ScrapedJobDto> scraped) {
        int added = 0;
        int updated = 0;

        for (ScrapedJobDto dto : scraped) {
            boolean isNew = !jobRepository.findByExternalId(dto.externalId()).isPresent();

            Job job = jobRepository.findByExternalId(dto.externalId())
                    .orElseGet(() -> {
                        Job newJob = new Job();
                        newJob.setExternalId(dto.externalId());
                        newJob.setScrapedAt(Instant.now());
                        return newJob;
                    });

            job.setTitle(dto.title());
            job.setCompanyName(dto.companyName());
            job.setLocation(dto.location());
            job.setDescription(dto.description());
            job.setJobUrl(dto.jobUrl());
            job.setJobFunction(dto.jobFunction());
            job.setIndustry(dto.industry());
            job.setRemote(dto.isRemote());
            job.setPostedAt(dto.postedAt());
            job.setUpdatedAt(Instant.now());
            job.setActive(true);

            job.getTags().clear();
            if (dto.tags() != null) {
                dto.tags().forEach(tagStr -> job.getTags().add(new JobTag(job, tagStr)));
            }

            jobRepository.save(job);

            if (isNew) {
                added++;
            } else {
                updated++;
            }
        }

        log.info("Upserted {} jobs: {} added, {} updated", scraped.size(), added, updated);
        return new ScrapeStats(scraped.size(), added, updated);
    }

    @Transactional
    @CacheEvict(value = "jobs", allEntries = true)
    public int deactivateMissing(Set<String> activeExternalIds) {
        if (activeExternalIds.isEmpty()) {
            return 0;
        }
        int count = jobRepository.deactivateMissing(activeExternalIds);
        log.info("Deactivated {} jobs no longer on site", count);
        return count;
    }

    public record ScrapeStats(int total, int added, int updated) {
    }
}
