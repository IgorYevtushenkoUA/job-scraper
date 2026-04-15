package com.techtask.jobs.job;

import com.fasterxml.jackson.annotation.JsonTypeInfo;

import java.io.Serializable;
import java.time.Instant;
import java.util.List;

@JsonTypeInfo(use = JsonTypeInfo.Id.CLASS) // to resolve problem with redis
public record JobDto(
        Long id,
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
) implements Serializable {
}
