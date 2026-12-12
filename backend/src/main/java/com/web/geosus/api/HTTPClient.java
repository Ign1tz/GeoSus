package com.web.geosus.api;


import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.BufferingClientHttpRequestFactory;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@Service
public class HTTPClient {

    private static final String FIELDS = "id,thumb_1024_url,computed_geometry,captured_at,compass_angle,is_pano";

    private final RestClient client;

    public HTTPClient(@Value("${mapapi.key}") String apiKey) {
        if (apiKey == null || apiKey.isBlank()) {
            log.warn("No API key");
        }
        this.client = RestClient.builder()
                .baseUrl("https://graph.mapillary.com")
                .defaultHeader("Authorization", "OAuth " + apiKey)
                .build();
    }

    public MapillaryResponse findImages(double lat, double lng, double delta, int limit) {
        String bbox = String.format(Locale.ROOT, "%f,%f,%f,%f",
                lng - delta, lat - delta, lng + delta, lat + delta);
        return client.get()
                .uri(b -> b.path("/images")
                        .queryParam("bbox", bbox)
                        .queryParam("limit", limit)
                        .queryParam("fields", FIELDS)
                        .build())
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .body(MapillaryResponse.class);
    }


    public Optional<MapillaryImage> findRandomImage(double lat, double lng, double delta) {
        MapillaryResponse response = findImages(lat, lng, delta, 20);
        if (response == null || response.data() == null) {
            return Optional.empty();
        }
        List<MapillaryImage> images = response.data().stream()
                .filter(img -> img.thumbUrl() != null)
                .toList();
        if (images.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(images.get(ThreadLocalRandom.current().nextInt(images.size())));
    }

    public record MapillaryResponse(List<MapillaryImage> data) {}

    public record MapillaryImage(
            String id,
            @JsonProperty("thumb_1024_url") String thumbUrl,
            @JsonProperty("computed_geometry") Geometry geometry,
            @JsonProperty("captured_at") Long capturedAt,
            @JsonProperty("compass_angle") Double compassAngle,
            @JsonProperty("is_pano") Boolean isPano) {}

    public record Geometry(String type, List<Double> coordinates) {} // [lng, lat]
}
