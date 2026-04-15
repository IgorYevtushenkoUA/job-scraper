package com.techtask.jobs.scraper;

import java.time.Instant;
import java.util.List;

public record ScrapedJobDto(
        String externalId,
        String title,
        String companyName,
        String location,
        String description,
        String jobUrl,
        String jobFunction,
        String industry,
        boolean isRemote,
        Instant postedAt,
        List<String> tags
) {
}
