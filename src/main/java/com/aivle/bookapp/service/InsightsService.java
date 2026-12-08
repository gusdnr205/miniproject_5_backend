package com.aivle.bookapp.service;

import com.aivle.bookapp.exception.InsightsException;
import com.aivle.bookapp.dto.InsightsBook;
import com.aivle.bookapp.dto.InsightsBookResponse;
import com.aivle.bookapp.dto.InsightsKeyword;
import com.aivle.bookapp.dto.InsightsKeywordResponse;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.time.format.DateTimeParseException;
import java.util.*;

@Service
public class InsightsService {
    private record Cached(Object value, Instant expires) {}
    private final String yes24Key, naruKey;
    private final URI yes24Base, naruBase;
    private final HttpClient client;
    private final JsonMapper mapper;
    private final Clock clock;
    private final Map<String, Cached> cache = new LinkedHashMap<>();

    @Autowired
    public InsightsService(@Value("${external-api.yes24.api-key:}") String yes24Key,
                           @Value("${external-api.data4library.api-key:}") String naruKey,
                           JsonMapper mapper) {
        this(yes24Key, naruKey, mapper,
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build(),
                URI.create("https://apis.yes24.com/v1/category/bestseller"),
                URI.create("https://data4library.kr/api/"), Clock.system(ZoneId.of("Asia/Seoul")));
    }

    InsightsService(String yes24Key, String naruKey, JsonMapper mapper, HttpClient client,
                    URI yes24Base, URI naruBase, Clock clock) {
        this.yes24Key = yes24Key; this.naruKey = naruKey; this.mapper = mapper;
        this.client = client; this.yes24Base = yes24Base; this.naruBase = naruBase; this.clock = clock;
    }

    public synchronized InsightsBookResponse bestsellers() {
        InsightsBookResponse cached = cached("yes24", InsightsBookResponse.class);
        if (cached != null) return cached;
        requireKey(yes24Key, "YES24");
        JsonNode root = get(URI.create(yes24Base + "?categoryId=001&pageSize=10&detail=N"), yes24Key, "YES24");
        if (!root.path("success").asBoolean(false) || !root.path("data").path("items").isArray()) {
            throw upstream("YES24");
        }
        List<InsightsBook> items = new ArrayList<>();
        for (JsonNode row : root.path("data").path("items")) {
            if ("Y".equals(text(row, "adultYn"))) continue;
            items.add(new InsightsBook(text(row, "itemId"), row.path("sortOrder").asInt(items.size()+1),
                    text(row, "title"), text(row, "author"), text(row, "publisher"), text(row, "isbn13"),
                    safeUrl(text(row, "cover")), safeUrl(text(row, "link"))));
        }
        InsightsBookResponse value = new InsightsBookResponse("YES24", "https://www.yes24.com/", clock.instant(), List.copyOf(items));
        put("yes24", value, Duration.ofMinutes(5));
        return value;
    }

    public synchronized InsightsKeywordResponse keywords(String input) {
        YearMonth latest = YearMonth.now(clock).minusMonths(1);
        YearMonth month;
        try { month = input == null || input.isBlank() ? latest : YearMonth.parse(input); }
        catch (DateTimeParseException e) { throw badRequest("기준월은 YYYY-MM 형식으로 선택해 주세요."); }
        if (month.isAfter(latest) || month.isBefore(YearMonth.of(2020, 1))) {
            throw badRequest("기준월은 2020년 1월부터 직전월까지 조회할 수 있습니다.");
        }
        String cacheKey = "keywords:" + month;
        InsightsKeywordResponse cached = cached(cacheKey, InsightsKeywordResponse.class);
        if (cached != null) return cached;
        requireKey(naruKey, "정보나루");
        JsonNode response = naru("monthlyKeywords", "month=" + month);
        JsonNode rows = response.path("keywords");
        if (!rows.isArray()) throw upstream("정보나루");
        Map<String, Double> weights = new HashMap<>();
        for (JsonNode row : rows) {
            JsonNode item = row.path("keyword");
            String word = text(item, "word").trim();
            double weight = item.path("weight").asDouble(0);
            if (!word.isEmpty() && Double.isFinite(weight) && weight >= 0) weights.merge(word, weight, Math::max);
        }
        List<Map.Entry<String, Double>> sorted = new ArrayList<>(weights.entrySet());
        sorted.sort(Map.Entry.<String, Double>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()));
        List<InsightsKeyword> items = new ArrayList<>();
        for (var entry : sorted) items.add(new InsightsKeyword(items.size()+1, entry.getKey(), entry.getValue()));
        InsightsKeywordResponse value = new InsightsKeywordResponse(month.toString(), "도서관 정보나루",
                "https://data4library.kr/thema/monthlyKeywords", clock.instant(), List.copyOf(items));
        put(cacheKey, value, Duration.ofMinutes(10));
        return value;
    }

    public synchronized InsightsBookResponse relatedBooks(String input) {
        String keyword = input == null ? "" : input.trim();
        if (keyword.isEmpty() || keyword.length() > 100) throw badRequest("검색 키워드는 1~100자로 입력해 주세요.");
        String cacheKey = "books:" + keyword;
        InsightsBookResponse cached = cached(cacheKey, InsightsBookResponse.class);
        if (cached != null) return cached;
        requireKey(naruKey, "정보나루");
        JsonNode response = naru("srchBooks", "keyword=" + encode(keyword) + "&pageSize=6&sort=loan&order=desc");
        JsonNode rows = response.path("docs");
        if (!rows.isArray()) throw upstream("정보나루");
        List<InsightsBook> items = new ArrayList<>();
        for (JsonNode row : rows) {
            JsonNode item = row.path("doc");
            items.add(new InsightsBook(text(item, "isbn13"), items.size()+1, text(item, "bookname"),
                    text(item, "authors"), text(item, "publisher"), text(item, "isbn13"),
                    safeUrl(text(item, "bookImageURL")), safeUrl(text(item, "bookDtlUrl"))));
        }
        InsightsBookResponse value = new InsightsBookResponse("도서관 정보나루", "https://data4library.kr/", clock.instant(), List.copyOf(items));
        put(cacheKey, value, Duration.ofMinutes(10));
        return value;
    }

    private JsonNode naru(String endpoint, String params) {
        JsonNode root = get(URI.create(naruBase + endpoint + "?authKey=" + encode(naruKey) + "&format=json&" + params), null, "정보나루");
        JsonNode response = root.path("response");
        if (response.isMissingNode() || response.has("error")) throw upstream("정보나루");
        return response;
    }

    private JsonNode get(URI uri, String headerKey, String source) {
        try {
            HttpRequest.Builder request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(12))
                    // Naru returns HTTP 406 for Accept: application/json despite format=json.
                    .header("Accept", "*/*").GET();
            if (headerKey != null) request.header("X-Api-Key", headerKey);
            HttpResponse<String> response = client.send(request.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200) throw upstream(source);
            return mapper.readTree(response.body());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt(); throw upstream(source);
        } catch (Exception e) {
            // Do not log exceptions: request URIs for information Naru contain authKey.
            throw upstream(source);
        }
    }

    private <T> T cached(String key, Class<T> type) {
        Cached entry = cache.get(key);
        if (entry == null || !entry.expires().isAfter(clock.instant())) { cache.remove(key); return null; }
        return type.cast(entry.value());
    }
    private void put(String key, Object value, Duration ttl) {
        cache.entrySet().removeIf(entry -> !entry.getValue().expires().isAfter(clock.instant()));
        if (cache.size() >= 64) cache.remove(cache.keySet().iterator().next());
        cache.put(key, new Cached(value, clock.instant().plus(ttl)));
    }
    private static String text(JsonNode node, String field) { return node.path(field).asText(""); }
    private static String encode(String text) { return URLEncoder.encode(text, StandardCharsets.UTF_8); }
    private static String safeUrl(String value) {
        try { URI uri = URI.create(value); return uri.getHost() != null && ("https".equals(uri.getScheme()) || "http".equals(uri.getScheme())) ? value : ""; }
        catch (IllegalArgumentException e) { return ""; }
    }
    private static void requireKey(String key, String source) {
        if (key == null || key.isBlank()) throw new InsightsException(HttpStatus.SERVICE_UNAVAILABLE, source + " API 키가 설정되지 않았습니다.");
    }
    private static InsightsException upstream(String source) {
        return new InsightsException(HttpStatus.BAD_GATEWAY, source + " 데이터를 불러오지 못했습니다. 잠시 후 다시 시도해 주세요.");
    }
    private static InsightsException badRequest(String message) { return new InsightsException(HttpStatus.BAD_REQUEST, message); }
}
