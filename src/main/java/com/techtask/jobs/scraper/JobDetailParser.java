package com.techtask.jobs.scraper;

import com.techtask.jobs.exception.ScraperException;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Optional;

@Component
@RequiredArgsConstructor
@Slf4j
public class JobDetailParser {

    private final OkHttpClient httpClient;

    @Retry(name = "scraper")
    public Optional<String> fetchDescription(String jobUrl) {
        if (jobUrl == null || jobUrl.isBlank()) return Optional.empty();

        try {
            String html = fetch(jobUrl);
            Document doc = Jsoup.parse(html, jobUrl);
            return Optional.ofNullable(extractDescription(doc));
        } catch (ScraperException e) {
            log.warn("Could not fetch description for {}: {}", jobUrl, e.getMessage());
            return Optional.empty();
        }
    }

    private String extractDescription(Document doc) {
        Element careerPage = doc.selectFirst("[data-testid='careerPage']");
        if (careerPage != null) {
            String text = careerPage.text().trim();
            if (!text.isBlank()) return text;
        }
        return null;
    }

    private String fetch(String url) {
        Request request = new Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36")
                .header("Accept", "text/html,application/xhtml+xml")
                .build();

        try (Response response = httpClient.newCall(request).execute()) {
            if (response.code() == 404) {
                throw new ScraperException("Job detail not found (404): " + url);
            }
            if (!response.isSuccessful() || response.body() == null) {
                throw new ScraperException("HTTP " + response.code() + " fetching: " + url);
            }
            return response.body().string();
        } catch (IOException e) {
            throw new ScraperException("IO error fetching " + url, e);
        }
    }
}
