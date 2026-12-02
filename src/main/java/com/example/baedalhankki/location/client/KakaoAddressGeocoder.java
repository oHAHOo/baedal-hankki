package com.example.baedalhankki.location.client;

import com.example.baedalhankki.global.exception.ApiException;
import com.example.baedalhankki.global.exception.ErrorCode;
import com.example.baedalhankki.location.entity.GeoPoint;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import java.net.http.HttpClient;
import java.time.Duration;

@Component
public class KakaoAddressGeocoder implements AddressGeocoder {
    private final String apiKey;
    private final RestClient client;

    @Autowired
    public KakaoAddressGeocoder(@Value("${app.location.kakao-rest-api-key:}") String apiKey,
            RestClient.Builder builder) {
        this(apiKey, builder, "https://dapi.kakao.com");
    }

    KakaoAddressGeocoder(String apiKey, RestClient.Builder builder, String baseUrl) {
        this.apiKey = apiKey;
        var factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build());
        factory.setReadTimeout(Duration.ofSeconds(5));
        this.client = builder.baseUrl(baseUrl).requestFactory(factory)
                .defaultHeader("Authorization", "KakaoAK " + apiKey).build();
    }

    @Override
    public GeocodedAddress geocode(String address) {
        if (apiKey.isBlank()) {
            throw new ApiException(ErrorCode.ADDRESS_LOOKUP_UNAVAILABLE);
        }
        try {
            JsonNode response = client.get().uri(builder -> builder.path("/v2/local/search/address.json")
                    .queryParam("query", "{address}").queryParam("analyze_type", "exact")
                    .queryParam("size", 2).build(address)).retrieve().body(JsonNode.class);
            if (response == null || !response.path("documents").isArray()
                    || !response.path("meta").path("total_count").isInt()) {
                throw new ApiException(ErrorCode.ADDRESS_LOOKUP_UNAVAILABLE);
            }
            int count = response.path("meta").path("total_count").intValue();
            if (count == 0) {
                throw new ApiException(ErrorCode.ADDRESS_NOT_FOUND);
            }
            if (count != 1 || response.path("documents").size() != 1) {
                throw new ApiException(ErrorCode.ADDRESS_AMBIGUOUS);
            }
            JsonNode document = response.path("documents").get(0);
            String canonical = document.path("road_address").path("address_name").asText();
            if (canonical.isBlank()) {
                canonical = document.path("address_name").asText();
            }
            if (canonical.isBlank() || canonical.length() > 255) {
                throw new ApiException(ErrorCode.ADDRESS_LOOKUP_UNAVAILABLE);
            }
            double latitude = Double.parseDouble(document.path("y").asText());
            double longitude = Double.parseDouble(document.path("x").asText());
            if (!Double.isFinite(latitude) || !Double.isFinite(longitude)
                    || latitude < -90 || latitude > 90 || longitude < -180 || longitude > 180) {
                throw new ApiException(ErrorCode.ADDRESS_LOOKUP_UNAVAILABLE);
            }
            return new GeocodedAddress(canonical, new GeoPoint(latitude, longitude));
        } catch (RestClientException | NumberFormatException exception) {
            // 외부 요청 URL이나 주소·키를 로그 및 오류 응답에 노출하지 않는다.
            throw new ApiException(ErrorCode.ADDRESS_LOOKUP_UNAVAILABLE);
        }
    }
}
