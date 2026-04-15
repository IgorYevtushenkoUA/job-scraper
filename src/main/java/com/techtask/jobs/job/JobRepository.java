package com.techtask.jobs.job;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface JobRepository extends JpaRepository<Job, Long>, JpaSpecificationExecutor<Job> {

    Optional<Job> findByExternalId(String externalId);

    @Modifying
    @Query("UPDATE Job j SET j.isActive = FALSE WHERE j.externalId NOT IN :externalIds AND j.isActive = TRUE")
    int deactivateMissing(@Param("externalIds") Set<String> externalIds);

    List<Job> findByDescriptionIsNullAndIsActiveTrueAndJobUrlIsNotNull(Pageable pageable);

    long countByDescriptionIsNullAndIsActiveTrue();
}
