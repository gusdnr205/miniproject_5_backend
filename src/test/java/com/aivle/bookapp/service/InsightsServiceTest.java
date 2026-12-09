package com.aivle.bookapp.service;

import com.aivle.bookapp.exception.InsightsException;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.*;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.json.JsonMapper;
import java.net.*;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

class InsightsServiceTest {
    private HttpServer server;
    private InsightsService service;
    private String body;
    private int status;
    private final AtomicInteger hits = new AtomicInteger();
    private String query, header, accept;
    @BeforeEach void setup() throws Exception {
        status = 200; hits.set(0);
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            hits.incrementAndGet(); query = exchange.getRequestURI().getRawQuery();
            header = exchange.getRequestHeaders().getFirst("X-Api-Key");
            accept = exchange.getRequestHeaders().getFirst("Accept");
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes); exchange.close();
        }); server.start();
        URI base = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/");
        service = new InsightsService("yes-test-key", "naru-test-key", JsonMapper.builder().build(),
                HttpClient.newHttpClient(), base.resolve("bestseller"), base,
                Clock.fixed(Instant.parse("2026-12-07T01:00:00Z"), ZoneId.of("Asia/Seoul")));
    }
    @AfterEach void stop() { server.stop(0); }

    @Test void sortsMonthlyWeightsAndCachesWithoutExposingProviderRequest() {
        body = """
                {"response":{"request":{"authKey":"naru-test-key"},"keywords":[
                  {"keyword":{"word":"낮음","weight":"2.5"}},
                  {"keyword":{"word":"높음","weight":"8.2"}}]}}
                """;
        var result = service.keywords("");
        assertEquals("2026-11", result.month());
        assertEquals("*/*", accept);
        assertEquals("높음", result.items().get(0).word());
        assertEquals(1, result.items().get(0).rank());
        assertEquals(8.2, result.items().get(0).weight());
        assertFalse(result.toString().contains("naru-test-key"));
        service.keywords("2026-11"); assertEquals(1, hits.get());
    }
    @Test void rejectsInvalidAndCurrentMonthBeforeCallingProvider() {
        for (String month : new String[]{"2026-12", "2019-12", "bad"}) {
            assertEquals(HttpStatus.BAD_REQUEST, assertThrows(InsightsException.class, () -> service.keywords(month)).status());
        }
        assertEquals(0, hits.get());
    }
    @Test void sanitizesProviderErrorsAndDoesNotCacheFailures() {
        body = "upstream error: naru-test-key"; status = 403;
        var error = assertThrows(InsightsException.class, () -> service.keywords("2026-11"));
        assertEquals(HttpStatus.BAD_GATEWAY, error.status());
        assertFalse(error.getMessage().contains("naru-test-key")); assertNull(error.getCause());
        assertThrows(InsightsException.class, () -> service.keywords("2026-11")); assertEquals(2, hits.get());
    }
    @Test void mapsYes24AndUsesKeyHeaderAndSafeLinks() {
        body = """
                {"success":true,"data":{"items":[{"itemId":12,"sortOrder":2,"title":"책","author":"저자",
                  "cover":"https://image.yes24.com/12","link":"javascript:alert(1)"}]}}
                """;
        var result = service.bestsellers();
        assertEquals("yes-test-key", header); assertFalse(query.contains("yes-test-key"));
        assertEquals("책", result.items().get(0).title()); assertEquals("", result.items().get(0).url());
        service.bestsellers(); assertEquals(1, hits.get());
    }
    @Test void encodesRelatedKeywordAndSupportsEmptyResults() {
        body = "{\"response\":{\"docs\":[]}}";
        assertTrue(service.relatedBooks("기억 & 시간").items().isEmpty());
        assertTrue(query.contains("keyword=" + URLEncoder.encode("기억 & 시간", StandardCharsets.UTF_8)));
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(InsightsException.class, () -> service.relatedBooks(" ")).status());
    }
    @Test void interpretsNaruErrorEnvelopeAndEmptyMonthlyResult() {
        body = "{\"response\":{\"error\":\"unauthorized: naru-test-key\"}}";
        assertEquals(HttpStatus.BAD_GATEWAY, assertThrows(InsightsException.class, () -> service.keywords("2026-11")).status());
        body = "{\"response\":{\"keywords\":[]}}";
        assertTrue(service.keywords("2026-11").items().isEmpty());
    }

    // ===== 정서윤 추가: 빠진 분기 보강 =====
    // ↓ InsightsServiceTest 맨 아래, 마지막 테스트 interpretsNaruErrorEnvelopeAndEmptyMonthlyResult() 다음 · 클래스 닫는 } 앞에 붙이기
    // 기존 파일과 같은 방식(가짜 HTTP 서버 + JUnit assert)을 그대로 씀

    // 키·시계를 바꿔서 서비스를 새로 만들기 (기존 setup의 가짜 서버 주소 재사용)
    private InsightsService serviceWith(String yesKey, String naruKey, Clock clock) {
        URI base = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/");
        return new InsightsService(yesKey, naruKey, JsonMapper.builder().build(),
                HttpClient.newHttpClient(), base.resolve("bestseller"), base, clock);
    }

    // 시간을 앞으로 돌릴 수 있는 시계 (캐시 만료 확인용)
    private static class MovableClock extends Clock {
        private Instant now = Instant.parse("2026-12-07T01:00:00Z");
        void plus(Duration duration) { now = now.plus(duration); }
        @Override public ZoneId getZone() { return ZoneId.of("Asia/Seoul"); }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    }

    @Test @DisplayName("A-1 API 키가 없으면 외부 호출 없이 503")
    void missingKeysReturn503WithoutCallingProvider() {
        InsightsService noKey = serviceWith("", " ", new MovableClock());
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, assertThrows(InsightsException.class, noKey::bestsellers).status());
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, assertThrows(InsightsException.class, () -> noKey.keywords("2026-11")).status());
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, assertThrows(InsightsException.class, () -> noKey.relatedBooks("책")).status());
        assertEquals(0, hits.get());
    }

    @Test @DisplayName("A-2 YES24가 실패 응답(success false·items 배열 아님·JSON 아님)이면 502")
    void rejectsYes24FailureEnvelope() {
        body = "{\"success\":false}";
        assertEquals(HttpStatus.BAD_GATEWAY, assertThrows(InsightsException.class, service::bestsellers).status());
        body = "{\"success\":true,\"data\":{\"items\":{}}}";
        assertEquals(HttpStatus.BAD_GATEWAY, assertThrows(InsightsException.class, service::bestsellers).status());
        body = "not json";
        assertEquals(HttpStatus.BAD_GATEWAY, assertThrows(InsightsException.class, service::bestsellers).status());
    }

    @Test @DisplayName("A-3 성인 도서는 빼고, 순위가 없으면 차례대로 매기고, 이상한 링크는 비운다")
    void skipsAdultBooksAndFillsMissingRank() {
        body = """
                {"success":true,"data":{"items":[
                  {"itemId":1,"title":"성인 도서","adultYn":"Y"},
                  {"itemId":2,"title":"일반 도서","cover":"http://image.yes24.com/2","link":"not a url"}]}}
                """;
        var items = service.bestsellers().items();
        assertEquals(1, items.size());                                  // 성인 도서 제외
        assertEquals("일반 도서", items.get(0).title());
        assertEquals(1, items.get(0).rank());                           // sortOrder 없음 → 1위
        assertEquals("http://image.yes24.com/2", items.get(0).coverUrl()); // http도 허용
        assertEquals("", items.get(0).url());                           // URI로 못 읽는 값 → 빈 문자열
    }

    @Test @DisplayName("A-4 같은 키워드는 큰 가중치로 합치고, 빈 단어·음수는 버리고, 동점은 가나다순")
    void mergesDuplicateKeywordsAndDropsInvalidWeights() {
        body = """
                {"response":{"keywords":[
                  {"keyword":{"word":"책","weight":1}},
                  {"keyword":{"word":"책","weight":3}},
                  {"keyword":{"word":"  ","weight":5}},
                  {"keyword":{"word":"음수","weight":-1}},
                  {"keyword":{"word":"나","weight":2}},
                  {"keyword":{"word":"가","weight":2}}]}}
                """;
        var items = service.keywords("2026-11").items();
        assertEquals(3, items.size());
        assertEquals("책", items.get(0).word()); assertEquals(3.0, items.get(0).weight());
        assertEquals("가", items.get(1).word());                       // 2점 동점 → 가나다순
        assertEquals("나", items.get(2).word()); assertEquals(3, items.get(2).rank());
    }

    @Test @DisplayName("A-5 정보나루 응답에 response가 없거나 keywords가 배열이 아니면 502")
    void rejectsBrokenNaruResponse() {
        body = "{\"other\":1}";
        assertEquals(HttpStatus.BAD_GATEWAY, assertThrows(InsightsException.class, () -> service.keywords("2026-11")).status());
        body = "{\"response\":{\"keywords\":{}}}";
        assertEquals(HttpStatus.BAD_GATEWAY, assertThrows(InsightsException.class, () -> service.keywords("2026-11")).status());
        body = "{\"response\":{\"docs\":{}}}";
        assertEquals(HttpStatus.BAD_GATEWAY, assertThrows(InsightsException.class, () -> service.relatedBooks("책")).status());
    }

    @Test @DisplayName("A-6 관련 도서: 결과를 변환하고, 같은 키워드는 캐시, null·100자 초과는 400")
    void mapsRelatedBooksAndValidatesKeyword() {
        body = """
                {"response":{"docs":[{"doc":{"isbn13":"9788900000001","bookname":"관련 책","authors":"저자",
                  "publisher":"출판사","bookImageURL":"https://image.example.com/a.jpg","bookDtlUrl":"ftp://example.com/a"}}]}}
                """;
        var book = service.relatedBooks("  여행  ").items().get(0);
        assertEquals("관련 책", book.title());
        assertEquals("9788900000001", book.isbn());
        assertEquals(1, book.rank());
        assertEquals("https://image.example.com/a.jpg", book.coverUrl());
        assertEquals("", book.url());                                   // ftp는 허용 안 함
        service.relatedBooks("여행");                                    // 앞뒤 공백 빼면 같은 키워드 → 캐시
        assertEquals(1, hits.get());
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(InsightsException.class, () -> service.relatedBooks(null)).status());
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(InsightsException.class, () -> service.relatedBooks("가".repeat(101))).status());
    }

    @Test @DisplayName("A-7 캐시는 5분이 지나면 만료되어 다시 불러온다")
    void cacheExpiresAfterTtl() {
        MovableClock clock = new MovableClock();
        InsightsService timed = serviceWith("yes-test-key", "naru-test-key", clock);
        body = "{\"success\":true,\"data\":{\"items\":[]}}";
        timed.bestsellers(); timed.bestsellers();
        assertEquals(1, hits.get());                                    // 5분 안 → 캐시
        clock.plus(Duration.ofMinutes(5));
        timed.bestsellers();
        assertEquals(2, hits.get());                                    // 만료 → 다시 호출
    }

    @Test @DisplayName("A-8 캐시는 최대 64개, 넘치면 가장 오래된 것부터 지운다")
    void cacheEvictsOldestOver64() {
        body = "{\"response\":{\"docs\":[]}}";
        for (int i = 0; i <= 64; i++) service.relatedBooks("키워드" + i);   // 65개 → 0번이 밀려남
        assertEquals(65, hits.get());
        service.relatedBooks("키워드64");                                 // 최근 것은 남아 있음
        assertEquals(65, hits.get());
        service.relatedBooks("키워드0");                                  // 지워진 것은 다시 호출
        assertEquals(66, hits.get());
    }

}
