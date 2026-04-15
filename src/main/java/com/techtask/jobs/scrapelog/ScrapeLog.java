package com.techtask.jobs.scrapelog;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "scrape_logs")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScrapeLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    @Column(name = "jobs_found")
    private Integer jobsFound;

    @Column(name = "jobs_added")
    private Integer jobsAdded;

    @Column(name = "jobs_updated")
    private Integer jobsUpdated;

    @Column(name = "jobs_deactivated")
    private Integer jobsDeactivated;

    @Column(length = 50)
    private String status;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;
}
