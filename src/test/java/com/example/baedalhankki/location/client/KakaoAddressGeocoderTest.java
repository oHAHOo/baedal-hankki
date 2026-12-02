package com.example.baedalhankki.location.client;

import com.example.baedalhankki.global.exception.ApiException;
import com.example.baedalhankki.global.exception.ErrorCode;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class KakaoAddressGeocoderTest {
    private HttpServer server;
    private KakaoAddressGeocoder geocoder;
    private final AtomicReference<String> query = new AtomicReference<>();
    private final AtomicReference<String> authorization = new AtomicReference<>();
    private String response;
    private int status;

    @BeforeEach
    void setUp() throws Exception {
        status = 200;
        response = """
                {"meta":{"total_count":1},"documents":[{
                  "address_name":"지번 테스트 주소","x":"127.001","y":"37.501",
                  "road_address":{"address_name":"도로명 테스트 주소"},"newField":true}]}
                """;
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v2/local/search/address.json", exchange -> {
            query.set(exchange.getRequestURI().getRawQuery());
            authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            byte[] body = response.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        geocoder = new KakaoAddressGeocoder("fixture-rest-key", RestClient.builder(),
                "http://127.0.0.1:" + server.getAddress().getPort());
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    @Test
    void 인증_헤더와_주소_인코딩과_경위도_축을_확인한다() {
        String input = "테스트 도로 1 & 한끼#";
        var result = geocoder.geocode(input);
        assertEquals("KakaoAK fixture-rest-key", authorization.get());
        String encoded = java.util.Arrays.stream(query.get().split("&"))
                .filter(part -> part.startsWith("query=")).findFirst().orElseThrow().substring(6);
        assertEquals(input, URLDecoder.decode(encoded, StandardCharsets.UTF_8));
        assertEquals("도로명 테스트 주소", result.address());
        assertEquals(37.501, result.point().latitude());
        assertEquals(127.001, result.point().longitude());
    }

    @Test
    void 검색_결과가_없거나_여러_주소이면_임의로_선택하지_않는다() {
        response = "{\"meta\":{\"total_count\":0},\"documents\":[]}";
        assertError(ErrorCode.ADDRESS_NOT_FOUND);
        response = "{\"meta\":{\"total_count\":2},\"documents\":[{},{}]}";
        assertError(ErrorCode.ADDRESS_AMBIGUOUS);
    }

    @Test
    void 결측_좌표나_범위_밖_좌표를_사용하지_않는다() {
        for (String latitude : new String[]{"", "NaN", "Infinity", "91", "-91"}) {
            response = "{\"meta\":{\"total_count\":1},\"documents\":[{\"address_name\":\"주소\",\"x\":\"127\",\"y\":\""
                    + latitude + "\"}]}";
            assertError(ErrorCode.ADDRESS_LOOKUP_UNAVAILABLE);
        }
    }

    @Test
    void 주소_서비스_장애를_공통_오류로_변환한다() {
        status = 403;
        response = "{\"message\":\"private provider error\"}";
        var error = assertThrows(ApiException.class, () -> geocoder.geocode("테스트 주소"));
        assertEquals(ErrorCode.ADDRESS_LOOKUP_UNAVAILABLE, error.getErrorCode());
        assertFalse(error.getMessage().contains("private"));
        status = 500;
        assertError(ErrorCode.ADDRESS_LOOKUP_UNAVAILABLE);
    }

    @Test
    void 키가_없으면_외부_호출_없이_설정_오류를_반환한다() {
        var unconfigured = new KakaoAddressGeocoder("", RestClient.builder(), "http://127.0.0.1:1");
        assertEquals(ErrorCode.ADDRESS_LOOKUP_UNAVAILABLE,
                assertThrows(ApiException.class, () -> unconfigured.geocode("테스트 주소")).getErrorCode());
    }

    private void assertError(ErrorCode code) {
        assertEquals(code, assertThrows(ApiException.class, () -> geocoder.geocode("테스트 주소")).getErrorCode());
    }
}
