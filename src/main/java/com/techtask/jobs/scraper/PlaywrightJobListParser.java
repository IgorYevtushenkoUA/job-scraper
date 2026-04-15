package com.techtask.jobs.scraper;

import com.microsoft.playwright.*;
import com.microsoft.playwright.options.WaitUntilState;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
@RefreshScope
@Slf4j
public class PlaywrightJobListParser {

    private static final String LOAD_MORE_SELECTOR = "button[data-testid='load-more']";
    private static final String JOB_CARD_SELECTOR = "div[data-testid='job-list-item']";
    private static final int MAX_NO_CHANGE_ROUNDS = 3;

    @Value("${scraper.base-url}")
    private String baseUrl;

    @Value("${scraper.max-load-more-clicks:50}")
    private int maxLoadMoreClicks;

    @Value("${scraper.load-more-wait-ms:2500}")
    private int loadMoreWaitMs;

    private static final List<String> JOB_FUNCTIONS = List.of(
            "Engineering", "Software", "Developer", "Sales", "Marketing", "Design",
            "Product", "Data", "Finance", "Operations", "HR", "Legal",
            "Customer Success", "Research", "Management", "Support", "Analytics"
    );

    private static final List<String> INDUSTRIES = List.of(
            "Fintech", "HealthTech", "EdTech", "AI", "Artificial Intelligence",
            "SaaS", "Cybersecurity", "E-commerce", "CleanTech", "Blockchain",
            "Crypto", "Healthcare", "Education", "Real Estate", "Media", "Gaming"
    );

    public List<ScrapedJobDto> fetchJobs() {
        log.info("Starting Playwright fallback fetch from {}/jobs", baseUrl);
        String html = fetchFullPageHtml();
        List<ScrapedJobDto> jobs = parseCards(html);
        log.info("Playwright fallback: fetched {} jobs", jobs.size());
        return jobs;
    }

    private String fetchFullPageHtml() {
        try (Playwright playwright = Playwright.create()) {
            BrowserType.LaunchOptions opts = new BrowserType.LaunchOptions()
                    .setHeadless(true)
                    .setArgs(List.of("--no-sandbox", "--disable-dev-shm-usage", "--disable-gpu"));

            try (Browser browser = playwright.chromium().launch(opts)) {
                Page page = browser.newPage();
                page.setExtraHTTPHeaders(Map.of(
                        "User-Agent", "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36"
                ));

                page.setDefaultNavigationTimeout(60_000);
                page.navigate(baseUrl + "/jobs",
                        new Page.NavigateOptions().setWaitUntil(WaitUntilState.DOMCONTENTLOADED));

                page.waitForSelector(JOB_CARD_SELECTOR,
                        new Page.WaitForSelectorOptions().setTimeout(60_000));

                int previousCount = 0;
                int noChangeRounds = 0;
                int round = 0;

                while (round < maxLoadMoreClicks) {
                    Locator btn = page.locator(LOAD_MORE_SELECTOR);
                    if (btn.count() > 0 && btn.isVisible()) {
                        btn.click();
                        log.debug("Clicked 'Load More' button");
                    }

                    page.evaluate("window.scrollTo(0, document.body.scrollHeight)");
                    page.waitForTimeout(loadMoreWaitMs);

                    int currentCount = page.locator(JOB_CARD_SELECTOR).count();

                    if (currentCount > previousCount) {
                        log.debug("Round #{}: {} → {} cards", round, previousCount, currentCount);
                        previousCount = currentCount;
                        noChangeRounds = 0;
                    } else {
                        noChangeRounds++;
                        log.debug("Round #{}: no new cards ({} consecutive)", round, noChangeRounds);
                        if (noChangeRounds >= MAX_NO_CHANGE_ROUNDS) {
                            log.info("No new cards for {} rounds — pagination complete", MAX_NO_CHANGE_ROUNDS);
                            break;
                        }
                    }
                    round++;
                }

                log.info("Playwright pagination done: {} rounds, {} total cards",
                        round, page.locator(JOB_CARD_SELECTOR).count());
                return page.content();
            }
        }
    }

    private List<ScrapedJobDto> parseCards(String html) {
        Document doc = Jsoup.parse(html, baseUrl);
        Elements cards = doc.select(JOB_CARD_SELECTOR);
        List<ScrapedJobDto> jobs = new ArrayList<>(cards.size());

        for (Element card : cards) {
            try {
                ScrapedJobDto dto = parseCard(card);
                if (dto != null) jobs.add(dto);
            } catch (Exception e) {
                log.warn("Skipping malformed job card: {}", e.getMessage());
            }
        }
        return jobs;
    }

    private ScrapedJobDto parseCard(Element card) {
        Element titleLink = card.selectFirst("a[data-testid='job-title-link']");
        String href = titleLink != null ? titleLink.attr("href") : "";
        String externalId = extractSlug(href);

        if (!isValidTechstarsSlug(externalId)) {
            log.debug("Skipping non-Techstars job (invalid slug): {}", externalId);
            return null;
        }

        String jobUrl = resolveUrl(href);
        String title = textOf(card, "div[itemprop='title']");

        Element orgEl = card.selectFirst("div[itemprop='hiringOrganization']");
        String companyName = orgEl != null
                ? attrOf(orgEl, "meta[itemprop='name']", "content")
                : null;

        String location = attrOf(card, "meta[itemprop='addressLocality']", "content");
        String description = attrOf(card, "meta[itemprop='description']", "content");
        Instant postedAt = parseDate(attrOf(card, "meta[itemprop='datePosted']", "content"));

        List<String> tags = card.select("div[data-testid='tag'] > div")
                .stream()
                .map(Element::text)
                .filter(t -> !t.isBlank())
                .distinct()
                .toList();

        boolean isRemote = tags.stream().anyMatch(t -> t.equalsIgnoreCase("Remote"))
                || (location != null && location.toLowerCase().contains("remote"));

        return new ScrapedJobDto(
                externalId, title, companyName, location,
                description, jobUrl,
                inferJobFunction(tags), inferIndustry(tags),
                isRemote, postedAt, tags
        );
    }

    private String extractSlug(String href) {
        if (href == null || href.isBlank()) return href;
        String clean = href.contains("#") ? href.substring(0, href.indexOf('#')) : href;
        int slash = clean.lastIndexOf('/');
        return slash >= 0 ? clean.substring(slash + 1) : clean;
    }

    private String resolveUrl(String href) {
        if (href == null || href.isBlank()) return null;
        String clean = href.contains("#") ? href.substring(0, href.indexOf('#')) : href;
        return baseUrl + clean;
    }

    private String textOf(Element parent, String selector) {
        Element el = parent.selectFirst(selector);
        return el != null ? el.text().trim() : null;
    }

    private String attrOf(Element parent, String selector, String attr) {
        Element el = parent.selectFirst(selector);
        return (el != null) ? el.attr(attr).trim() : null;
    }

    private Instant parseDate(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return LocalDate.parse(value).atStartOfDay(ZoneOffset.UTC).toInstant();
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private boolean isValidTechstarsSlug(String slug) {
        return slug != null && !slug.isBlank() && Character.isDigit(slug.charAt(0));
    }

    private String inferJobFunction(List<String> tags) {
        return tags.stream()
                .filter(t -> JOB_FUNCTIONS.stream()
                        .anyMatch(f -> t.toLowerCase().contains(f.toLowerCase())))
                .findFirst().orElse(null);
    }

    private String inferIndustry(List<String> tags) {
        return tags.stream()
                .filter(t -> INDUSTRIES.stream()
                        .anyMatch(i -> t.toLowerCase().contains(i.toLowerCase())))
                .findFirst().orElse(null);
    }
}
