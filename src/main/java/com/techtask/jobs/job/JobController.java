package com.techtask.jobs.job;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/jobs")
@RequiredArgsConstructor
@Tag(name = "Jobs", description = "Job listing endpoints")
public class JobController {

    private final JobService jobService;

    @GetMapping
    @Operation(summary = "List jobs with optional filtering and pagination")
    public ResponseEntity<PagedResponse<JobDto>> listJobs(
            @Parameter(description = "Search in job title (case-insensitive)")
            @RequestParam(required = false) String title,

            @Parameter(description = "Filter by company name")
            @RequestParam(required = false) String company,

            @Parameter(description = "Filter by location")
            @RequestParam(required = false) String location,

            @Parameter(description = "Filter by tag")
            @RequestParam(required = false) String tag,

            @Parameter(description = "Filter by job function (e.g. Engineering, Sales)")
            @RequestParam(required = false) String jobFunction,

            @Parameter(description = "Filter by industry (e.g. Fintech, AI)")
            @RequestParam(required = false) String industry,

            @Parameter(description = "Filter remote-only jobs")
            @RequestParam(required = false) Boolean isRemote,

            @PageableDefault(size = 20, sort = "postedAt", direction = Sort.Direction.DESC)
            Pageable pageable
    ) {
        JobFilter filter = new JobFilter(title, company, location, tag, jobFunction, industry, isRemote);
        return ResponseEntity.ok(jobService.findJobs(filter, pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a single job by ID")
    public ResponseEntity<JobDto> getJob(
            @Parameter(description = "Job ID") @PathVariable Long id
    ) {
        return ResponseEntity.ok(jobService.findById(id));
    }
}
