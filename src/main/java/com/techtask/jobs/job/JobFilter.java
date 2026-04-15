package com.techtask.jobs.job;

public record JobFilter(
        String title,
        String company,
        String location,
        String tag,
        String jobFunction,
        String industry,
        Boolean isRemote
) {
}
