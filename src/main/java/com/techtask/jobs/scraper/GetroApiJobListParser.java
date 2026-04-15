package com.techtask.jobs.scraper;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.techtask.jobs.exception.ScraperException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import okhttp3.MediaType;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

@Component
@RefreshScope
@RequiredArgsConstructor
@Slf4j
public class GetroApiJobListParser {

    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    private final OkHttpClient httpClient;
    private final ObjectMapper objectMapper;

    @Value("${scraper.base-url}")
    private String baseUrl;

    @Value("${scraper.api-url}")
    private String apiUrl;

    @Value("${scraper.hits-per-page:20}")
    private int hitsPerPage;

    private static final List<String> JOB_FUNCTIONS = List.of(
            "Engineering", "Software", "Developer", "Sales", "Marketing", "Design",
            "Product", "Data", "Finance", "Operations", "HR", "Legal",
            "Customer Success", "Research", "Management", "Support", "Analytics"
    );

    public int fetchJobsInBatches(Consumer<List<ScrapedJobDto>> batchHandler) {
        log.info("Starting paginated fetch from getro.com API: {}", apiUrl);

        int page = 0;
        int totalCount = Integer.MAX_VALUE;
        int fetched = 0;

        while ((long) page * hitsPerPage < totalCount) {
            PageResult result = fetchPage(page);

            if (result == null) {
                log.warn("Page {} returned null — stopping pagination", page);
                break;
            }

            if (page == 0) {
                totalCount = result.totalCount();
                int totalPages = (int) Math.ceil((double) totalCount / hitsPerPage);
                log.info("Total jobs available: {} (~{} pages)", totalCount, totalPages);
            }

            if (result.jobs().isEmpty()) {
                log.info("Empty page {} — pagination complete", page);
                break;
            }

            batchHandler.accept(result.jobs());
            fetched += result.jobs().size();
            log.debug("Page {}: processed {} jobs, running total: {}", page, result.jobs().size(), fetched);
            page++;
        }

        log.info("Fetch complete: {} jobs across {} pages", fetched, page);
        return fetched;
    }

    public List<ScrapedJobDto> fetchJobs() {
        List<ScrapedJobDto> all = new ArrayList<>();
        fetchJobsInBatches(all::addAll);
        return all;
    }

    private PageResult fetchPage(int page) {
        String requestBody = String.format(
                "{\"hitsPerPage\":%d,\"page\":%d,\"filters\":{},\"query\":\"\"}",
                hitsPerPage, page
        );

        Request request = new Request.Builder()
                .url(apiUrl)
                .addHeader("Accept", "application/json")
                .post(RequestBody.create(requestBody, JSON))
                .build();

        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                log.warn("HTTP {} for page {} — skipping", response.code(), page);
                return null;
            }

            String body = response.body().string();
            JsonNode root = objectMapper.readTree(body);
            JsonNode results = root.path("results");
            int totalCount = results.path("count").asInt(0);
            JsonNode jobsNode = results.path("jobs");

            List<ScrapedJobDto> jobs = new ArrayList<>();
            for (JsonNode jobNode : jobsNode) {
                try {
                    ScrapedJobDto dto = mapJob(jobNode);
                    if (dto != null) jobs.add(dto);
                } catch (Exception e) {
                    log.warn("Skipping malformed job entry: {}", e.getMessage());
                }
            }
            return new PageResult(jobs, totalCount);

        } catch (IOException e) {
            throw new ScraperException("IO error fetching page " + page + " from getro API", e);
        }
    }

    private ScrapedJobDto mapJob(JsonNode node) {
        long id = node.path("id").asLong(0);
        if (id == 0) return null;

        String externalId = String.valueOf(id);
        String slug = node.path("slug").asText("");
        String title = node.path("title").asText(null);
        String workMode = node.path("work_mode").asText("");
        long createdAt = node.path("created_at").asLong(0);

        JsonNode org = node.path("organization");
        String companyName = org.path("name").asText(null);
        String orgSlug = org.path("slug").asText(null);

        List<String> locations = readStringList(node.path("locations"));
        List<String> skills = readStringList(node.path("skills"));
        List<String> industryTags = readStringList(org.path("industry_tags"));

        String location = locations.isEmpty() ? null : String.join(", ", locations);
        boolean isRemote = "remote".equalsIgnoreCase(workMode)
                || locations.stream().anyMatch(l -> l.equalsIgnoreCase("Remote"));

        String jobUrl = (orgSlug != null && !orgSlug.isBlank() && !slug.isBlank())
                ? baseUrl + "/companies/" + orgSlug + "/jobs/" + slug
                : null;

        Instant postedAt = createdAt > 0 ? Instant.ofEpochSecond(createdAt) : null;
        String industry = industryTags.isEmpty() ? null : industryTags.get(0);
        String jobFunction = inferJobFunction(skills);

        List<String> tags = skills;

        return new ScrapedJobDto(
                externalId, title, companyName, location,
                null,
                jobUrl, jobFunction, industry, isRemote, postedAt, tags
        );
    }

    private List<String> readStringList(JsonNode node) {
        List<String> result = new ArrayList<>();
        if (node.isArray()) {
            for (JsonNode item : node) {
                String val = item.asText(null);
                if (val != null && !val.isBlank()) result.add(val);
            }
        }
        return result;
    }

    private String inferJobFunction(List<String> skills) {
        return skills.stream()
                .filter(s -> JOB_FUNCTIONS.stream()
                        .anyMatch(f -> s.toLowerCase().contains(f.toLowerCase())))
                .findFirst()
                .orElse(null);
    }

    private record PageResult(List<ScrapedJobDto> jobs, int totalCount) {
    }
}
