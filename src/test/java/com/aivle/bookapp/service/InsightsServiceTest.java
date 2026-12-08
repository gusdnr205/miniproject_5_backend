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
}
