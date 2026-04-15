package com.techtask.jobs.job;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface JobMapper {

    @Mapping(target = "tags", expression = "java(job.getTags().stream().map(com.techtask.jobs.job.JobTag::getTag).toList())")
    JobDto toDto(Job job);
}
