package com.web.geosus.game.service;

import com.web.geosus.api.ApiLocations;
import com.web.geosus.api.HTTPClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;

import static com.web.geosus.api.ApiLocations.LOCATIONS;

@Slf4j
@Service
@RequiredArgsConstructor
public class ApiService {

    public record Location(String name, double lat, double lng) { }

    private static final double DELTA = 0.005;

    public record MatchImages(String crewmateImageUrl, String imposterImageUrl) { }

    private final HTTPClient httpClient;
    private final Random random = new SecureRandom();

    public Location randomLocation() {
        return LOCATIONS.get(random.nextInt(LOCATIONS.size()));
    }

    public MatchImages pickMatchImages() {
        List<Location> candidates = new ArrayList<>(LOCATIONS);
        Collections.shuffle(candidates, random);

        List<String> found = new ArrayList<>(2);
        for (Location location : candidates) {
            randomImageUrl(location).ifPresent(found::add);
            if (found.size() == 2) {
                return new MatchImages(found.get(0), found.get(1));
            }
        }
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "No Mapillary images available.");
    }

    private Optional<String> randomImageUrl(Location location) {
        try {
            return httpClient.findRandomImage(location.lat(), location.lng(), DELTA)
                    .map(HTTPClient.MapillaryImage::thumbUrl);
        } catch (RestClientException e) {
            log.warn("Mapillary request for {} failed: {}", location.name(), e.getMessage());
            return Optional.empty();
        }
    }
}
