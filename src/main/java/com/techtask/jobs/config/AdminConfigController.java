package com.techtask.jobs.config;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.cloud.context.environment.EnvironmentManager;
import org.springframework.cloud.context.refresh.ContextRefresher;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/v1/admin/config")
@RequiredArgsConstructor
@Tag(name = "Admin Config", description = "Runtime configuration without restart")
public class AdminConfigController {

    private static final Set<String> ALLOWED_KEYS = Set.of(
            "scraper.source",
            "scraper.hits-per-page",
            "scraper.description-batch-size",
            "scraper.description-concurrency",
            "scraper.max-load-more-clicks",
            "scraper.load-more-wait-ms",
            "scraper.fetch-descriptions"
    );

    private final ContextRefresher contextRefresher;
    private final EnvironmentManager environmentManager;
    private final ConfigurableEnvironment environment;

    @GetMapping
    @Operation(summary = "Show current scraper config values")
    public Map<String, String> getCurrent() {
        Map<String, String> config = new LinkedHashMap<>();
        for (String key : ALLOWED_KEYS) {
            config.put(key, environment.getProperty(key, "(not set)"));
        }
        return config;
    }

    @PostMapping
    public ConfigUpdateResponse update(@RequestBody Map<String, String> updates) {
        Map<String, String> rejected = new LinkedHashMap<>();
        Map<String, String> accepted = new LinkedHashMap<>();

        updates.forEach((key, value) -> {
            if (ALLOWED_KEYS.contains(key)) {
                accepted.put(key, value);
            } else {
                rejected.put(key, "not in allowed list (restart required)");
            }
        });

        if (!accepted.isEmpty()) {
            accepted.forEach(environmentManager::setProperty);
            contextRefresher.refresh();
        }

        return new ConfigUpdateResponse(accepted.keySet(), rejected);
    }

    public record ConfigUpdateResponse(
            Set<String> applied,
            Map<String, String> rejected
    ) {
    }
}
