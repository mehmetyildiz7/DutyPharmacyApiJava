package com.mehmetyildiz.dutypharmacy.scraper;

import com.mehmetyildiz.dutypharmacy.config.CollectorConfigurationProperties;
import com.mehmetyildiz.dutypharmacy.entity.DutyPharmacy;
import com.mehmetyildiz.dutypharmacy.entity.Province;
import com.mehmetyildiz.dutypharmacy.util.TurkishTextNormalizer;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class ProvinceScraper {

    private static final Logger log = LoggerFactory.getLogger(ProvinceScraper.class);
    private static final ZoneId TURKEY_ZONE = ZoneId.of("Europe/Istanbul");
    private static final String BROWSER_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/137.0.0.0 Safari/537.36";
    private static final Pattern LATITUDE_PATTERN = Pattern.compile("var\\s+lat\\s*=\\s*([-0-9.]+)");
    private static final Pattern LONGITUDE_PATTERN = Pattern.compile("var\\s+lng\\s*=\\s*([-0-9.]+)");

    private final CollectorConfigurationProperties properties;
    private final HttpClient httpClient;

    public ProvinceScraper(CollectorConfigurationProperties properties) {
        this.properties = properties;
        this.httpClient = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NORMAL)
                .connectTimeout(properties.getRequestTimeout())
                .build();
    }

    public List<DutyPharmacy> scrapeDutyPharmacies(Province province, ScraperSession session) {
        URI provinceUri = URI.create("http://" + province.getSubdomain() + properties.getBaseUrlSuffix() + "/");
        Document homePage = fetchDocument(provinceUri, session);
        List<ProvinceListItem> dutyPharmacyItems = extractActiveDutyPharmacyItems(homePage);
        List<DutyPharmacy> dutyPharmacies = new ArrayList<>();
        sleepIfEnabled();

        for (ProvinceListItem item : dutyPharmacyItems) {
            try {
                dutyPharmacies.add(scrapeDutyPharmacy(province, provinceUri, item, session));
            } catch (Exception exception) {
                log.warn(
                        "Failed to scrape duty pharmacy detail for province {} (href={})",
                        province.getName(),
                        item.href(),
                        exception);
            }

            sleepIfEnabled();
        }

        return dutyPharmacies;
    }

    private DutyPharmacy scrapeDutyPharmacy(Province province,
                                            URI provinceUri,
                                            ProvinceListItem item,
                                            ScraperSession session) {
        URI detailUri = provinceUri.resolve(item.href());
        Document detailPage = fetchDocument(detailUri, session);
        Element rightSection = required(detailPage.selectFirst("div.right-sec"), "Could not locate right section");
        String pharmacyName = truncate(normalizeText(required(rightSection.selectFirst("h1"), "Could not locate h1").text()), 50);
        Element infoBlock = findInfoBlock(rightSection);
        Coordinates coordinates = extractCoordinates(rightSection, detailPage.html());
        String phone = truncate(extractPhone(infoBlock), 20);
        String address = truncate(extractAddress(infoBlock), 500);
        String districtName = truncate(
                item.districtName().isBlank() ? extractDistrictFallback(infoBlock) : item.districtName(),
                50);

        DutyPharmacy dutyPharmacy = new DutyPharmacy();
        dutyPharmacy.setProvinceId(province.getId());
        dutyPharmacy.setName(pharmacyName);
        dutyPharmacy.setDistrictName(districtName);
        dutyPharmacy.setPhone(phone);
        dutyPharmacy.setAddress(address);
        dutyPharmacy.setLatitude(coordinates.latitude());
        dutyPharmacy.setLongitude(coordinates.longitude());
        dutyPharmacy.setCreationDate(LocalDateTime.now(TURKEY_ZONE));
        return dutyPharmacy;
    }

    private List<ProvinceListItem> extractActiveDutyPharmacyItems(Document document) {
        Element activePane = resolveActivePane(document);
        if (activePane == null) {
            return List.of();
        }

        List<ProvinceListItem> items = new ArrayList<>();
        for (Element listItem : activePane.select("ul.media-list > li.media")) {
            Element link = listItem.selectFirst("div.media-body > a[href]");
            if (link == null) {
                continue;
            }

            String href = link.attr("href").trim();
            Element heading = link.selectFirst("h4");
            String districtName = "";
            if (heading != null) {
                Element firstSpan = heading.selectFirst("span");
                if (firstSpan != null) {
                    districtName = normalizeText(firstSpan.text());
                }
            }

            if (!href.isBlank()) {
                items.add(new ProvinceListItem(href, districtName));
            }
        }

        return items;
    }

    private Element resolveActivePane(Document document) {
        Element activePane = document.selectFirst("div.pane-wrapper > div.active");
        if (activePane != null) {
            return activePane;
        }

        Element activeTab = document.selectFirst("ul.nav-tabs li.active[data-date]");
        if (activeTab != null) {
            String activeDate = activeTab.attr("data-date");
            Element matchedPane = document.selectFirst("div.pane-wrapper > div[data-date=\"" + activeDate + "\"]");
            if (matchedPane != null) {
                return matchedPane;
            }
        }

        return document.selectFirst("div.pane-wrapper > div");
    }

    private Element findInfoBlock(Element rightSection) {
        for (Element div : rightSection.select("div")) {
            if (normalizeText(div.text()).contains("Telefon")) {
                return div;
            }
        }

        throw new IllegalStateException("Could not locate phone/address block");
    }

    private Coordinates extractCoordinates(Element rightSection, String html) {
        Element navigationButton = rightSection.selectFirst("#navigationRoadBtn[lat][lng]");
        if (navigationButton != null) {
            return new Coordinates(
                    Double.parseDouble(navigationButton.attr("lat")),
                    Double.parseDouble(navigationButton.attr("lng")));
        }

        Matcher latitudeMatcher = LATITUDE_PATTERN.matcher(html);
        Matcher longitudeMatcher = LONGITUDE_PATTERN.matcher(html);
        if (latitudeMatcher.find() && longitudeMatcher.find()) {
            return new Coordinates(
                    Double.parseDouble(latitudeMatcher.group(1)),
                    Double.parseDouble(longitudeMatcher.group(1)));
        }

        throw new IllegalStateException("Could not extract coordinates");
    }

    private String extractPhone(Element infoBlock) {
        Element phoneLink = infoBlock.selectFirst("a[href^=tel:]");
        if (phoneLink != null) {
            return normalizeText(phoneLink.text());
        }

        String html = normalizeBreaks(infoBlock.html());
        for (String segment : html.split("<br>")) {
            String text = normalizeText(Jsoup.parse(segment).text());
            if (text.startsWith("Telefon")) {
                return normalizeText(text.replaceFirst("^Telefon\\s*:\\s*", ""));
            }
        }

        return "";
    }

    private String extractAddress(Element infoBlock) {
        String html = normalizeBreaks(infoBlock.html());
        boolean addressStarted = false;
        List<String> addressLines = new ArrayList<>();

        for (String segment : html.split("<br>")) {
            String text = normalizeText(Jsoup.parse(segment).text());
            if (text.isBlank()) {
                continue;
            }

            if (!addressStarted) {
                if (text.contains("Adres")) {
                    addressStarted = true;
                    String remainder = normalizeText(text.replaceFirst("^.*?Adres\\s*:\\s*", ""));
                    if (!remainder.isBlank()) {
                        addressLines.add(remainder);
                    }
                }
                continue;
            }

            if (text.contains("nöbetçidir")
                    || text.contains("En yakın nöbet tarihi")
                    || text.contains("Diğer nöbetçi eczaneler")) {
                break;
            }

            addressLines.add(text);
        }

        return normalizeText(String.join(" ", addressLines));
    }

    private String extractDistrictFallback(Element infoBlock) {
        Element bold = infoBlock.selectFirst("b");
        if (bold == null) {
            return "";
        }

        return normalizeText(bold.text());
    }

    private Document fetchDocument(URI targetUri, ScraperSession session) {
        String html = fetchContent(targetUri, session);
        return Jsoup.parse(html, targetUri.toString());
    }

    private String fetchContent(URI targetUri, ScraperSession session) {
        int attempts = 0;

        while (true) {
            attempts++;
            URI requestUri = session.toRequestUri(targetUri);
            HttpRequest request = HttpRequest.newBuilder(requestUri)
                    .GET()
                    .timeout(properties.getRequestTimeout())
                    .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/avif,image/webp,*/*;q=0.8")
                    .header("Accept-Language", "tr-TR,tr;q=0.9,en-US;q=0.8,en;q=0.7")
                    .header("User-Agent", BROWSER_USER_AGENT)
                    .build();

            try {
                HttpResponse<String> response = sendWithTimeout(request, targetUri);
                int statusCode = response.statusCode();

                if (statusCode >= 200 && statusCode < 300) {
                    return response.body();
                }

                if ((statusCode == 401 || statusCode == 403) && properties.isScraperApiEnabled()) {
                    session.rotateTokenOrThrow();
                    continue;
                }

                if (statusCode == 404 && attempts < 4) {
                    sleep(resolveTransientBackoff(attempts));
                    continue;
                }

                if (statusCode == 429) {
                    if (properties.isScraperApiEnabled() && session.canRotateToken()) {
                        session.rotateTokenOrThrow();
                    }

                    if (attempts <= properties.getRateLimitMaxRetries()) {
                        Duration delay = resolveRateLimitBackoff(response, attempts);
                        log.warn(
                                "Rate limited while fetching {} (attempt {}/{}); retrying in {}",
                                targetUri,
                                attempts,
                                properties.getRateLimitMaxRetries(),
                                delay);
                        sleep(delay);
                        continue;
                    }

                    throw new IllegalStateException(
                            "Request failed with status 429 for " + targetUri + " after " + attempts + " attempts");
                }

                if (statusCode == 500 && attempts < 3) {
                    sleep(resolveTransientBackoff(attempts));
                    continue;
                }

                throw new IllegalStateException("Request failed with status " + statusCode + " for " + targetUri);
            } catch (RuntimeException runtimeException) {
                throw runtimeException;
            } catch (Exception exception) {
                throw new IllegalStateException("Request failed for " + targetUri, exception);
            }
        }
    }

    private HttpResponse<String> sendWithTimeout(HttpRequest request, URI targetUri) {
        CompletableFuture<HttpResponse<String>> future = httpClient.sendAsync(
                request,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        try {
            return future.get(properties.getRequestTimeout().toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException exception) {
            future.cancel(true);
            throw new IllegalStateException(
                    "Request timed out after " + properties.getRequestTimeout() + " for " + targetUri,
                    exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Request interrupted for " + targetUri, exception);
        } catch (ExecutionException exception) {
            Throwable cause = exception.getCause();
            if (cause instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }

            throw new IllegalStateException("Request failed for " + targetUri, cause);
        }
    }

    private Duration resolveRateLimitBackoff(HttpResponse<String> response, int attempts) {
        Duration retryAfter = extractRetryAfter(response);
        if (retryAfter != null) {
            return retryAfter;
        }

        long baseMillis = Math.max(1000L, properties.getRateLimitBackoff().toMillis());
        int exponent = Math.min(Math.max(attempts - 1, 0), 4);
        long multiplier = 1L << exponent;
        long cappedDelay = Math.min(baseMillis * multiplier, Duration.ofMinutes(5).toMillis());
        long jitterBound = Math.max(250L, cappedDelay / 4);
        long jitter = ThreadLocalRandom.current().nextLong(0L, jitterBound + 1L);
        return Duration.ofMillis(Math.min(Duration.ofMinutes(5).toMillis(), cappedDelay + jitter));
    }

    private Duration resolveTransientBackoff(int attempts) {
        long baseMillis = Math.max(1000L, properties.getRateLimitBackoff().toMillis() / 2);
        int exponent = Math.min(Math.max(attempts - 1, 0), 2);
        long multiplier = 1L << exponent;
        long cappedDelay = Math.min(baseMillis * multiplier, Duration.ofSeconds(15).toMillis());
        long jitter = ThreadLocalRandom.current().nextLong(0L, Math.max(200L, cappedDelay / 5) + 1L);
        return Duration.ofMillis(Math.min(Duration.ofSeconds(15).toMillis(), cappedDelay + jitter));
    }

    private Duration extractRetryAfter(HttpResponse<String> response) {
        Optional<String> retryAfterHeader = response.headers().firstValue("Retry-After");
        if (retryAfterHeader.isEmpty()) {
            return null;
        }

        String rawValue = retryAfterHeader.get().trim();
        if (rawValue.isEmpty()) {
            return null;
        }

        try {
            long seconds = Long.parseLong(rawValue);
            if (seconds > 0) {
                return Duration.ofSeconds(seconds);
            }
        } catch (NumberFormatException ignored) {
            // Fall through to HTTP-date parsing.
        }

        try {
            Instant retryAfterInstant = DateTimeFormatter.RFC_1123_DATE_TIME.parse(rawValue, Instant::from);
            Duration duration = Duration.between(Instant.now(), retryAfterInstant);
            if (!duration.isNegative() && !duration.isZero()) {
                return duration;
            }
        } catch (DateTimeParseException ignored) {
            // Fall back to the configured backoff.
        }

        return null;
    }

    private void sleep(Duration duration) {
        sleep(duration.toMillis());
    }

    private void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Scraper interrupted while waiting to retry", exception);
        }
    }

    private void sleepIfEnabled() {
        if (!properties.isSleepEnabled()) {
            return;
        }

        try {
            Thread.sleep(properties.getSleepInterval().toMillis());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }

    private static Element required(Element element, String message) {
        if (element == null) {
            throw new IllegalStateException(message);
        }

        return element;
    }

    private static String normalizeBreaks(String html) {
        return html.replace("<br />", "<br>")
                .replace("<br/>", "<br>")
                .replace("<br />", "<br>");
    }

    private static String normalizeText(String text) {
        return TurkishTextNormalizer.normalize(text);
    }

    private static String truncate(String value, int maxLength) {
        String normalized = Objects.requireNonNullElse(value, "");
        if (normalized.length() <= maxLength) {
            return normalized;
        }

        return normalized.substring(0, maxLength);
    }

    private record ProvinceListItem(String href, String districtName) {
    }

    private record Coordinates(double latitude, double longitude) {
    }
}
