package com.mehmetyildiz.dutypharmacy.scraper;

import com.mehmetyildiz.dutypharmacy.config.CollectorConfigurationProperties;
import com.mehmetyildiz.dutypharmacy.entity.DutyPharmacy;
import com.mehmetyildiz.dutypharmacy.entity.Province;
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
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class ProvinceScraper {

    private static final Logger log = LoggerFactory.getLogger(ProvinceScraper.class);
    private static final ZoneId TURKEY_ZONE = ZoneId.of("Europe/Istanbul");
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
            if (div.text().contains("Telefon")) {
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
                    .header("Accept", "text/html,application/xhtml+xml")
                    .header("User-Agent", "Mozilla/5.0 (compatible; DutyPharmacyCollectorJava/1.0)")
                    .build();

            try {
                HttpResponse<String> response =
                        httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                int statusCode = response.statusCode();

                if (statusCode >= 200 && statusCode < 300) {
                    return response.body();
                }

                if ((statusCode == 401 || statusCode == 403) && properties.isScraperApiEnabled()) {
                    session.rotateTokenOrThrow();
                    continue;
                }

                if (statusCode == 500 && attempts < 3) {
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
        return text == null ? "" : text.replace('\u00A0', ' ').replaceAll("\\s+", " ").trim();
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
